package com.example.data.local

import android.content.Context
import android.webkit.CookieManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

data class QpcV2DownloadProgress(
    val part: QpcV2PackagePart,
    val receivedBytes: Long,
    val totalBytes: Long
)

class QpcV2SignInRequiredException : Exception("سجّل الدخول إلى صفحة موارد المصحف داخل التطبيق ثم أعد التنزيل.")

/** Downloads the matching page layout, glyph script, and page fonts as one installable Mushaf package. */
object QpcV2PackageDownloader {
    const val PACKAGE_SIZE_BYTES = 137_505_583L
    const val PACKAGE_SIZE_LABEL = "١٣٧٬٥٠٥٬٥٨٣ بايت (نحو ١٣١٫١ MiB)"

    private data class Resource(
        val part: QpcV2PackagePart,
        val url: String,
        val expectedBytes: Long,
        val sha256: String
    )

    private val resources = listOf(
        Resource(
            QpcV2PackagePart.LAYOUT,
            "https://qul.tarteel.ai/resources/mushaf-layout/4387c06b5e573be43a7627377b780c09/download",
            99_483L,
            "697CBC7F16DB1F56B6D95C4D11A9EEA074AD4759BABD2D75ABCAD5738E2FDF96"
        ),
        Resource(
            QpcV2PackagePart.SCRIPT,
            "https://qul.tarteel.ai/resources/quran-script/4c6dc72503da59158b2c5a934447df72/download",
            1_197_952L,
            "A766A033CAD47B36F00F493F5F0541D5F07E1336857EAA6FEBA92465AF3F68BB"
        ),
        Resource(
            QpcV2PackagePart.FONTS,
            "https://qul.tarteel.ai/resources/font/9ce1ed551f3d5c694c0cfd9332c944ae/download",
            136_208_148L,
            "9EAD3836904F22324B5805C079C2911E13F384F2CA820254A36B8A22C28DE555"
        )
    )

    private val client = OkHttpClient.Builder()
        .followRedirects(false)
        .followSslRedirects(false)
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    suspend fun downloadAndInstall(
        context: Context,
        onProgress: (QpcV2DownloadProgress) -> Unit
    ): QpcV2InstallStatus = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val initialStatus = QpcV2PackageInstaller.status(appContext)
        val pending = resources.filterNot { isInstalled(initialStatus, it.part) }
        val totalBytes = pending.sumOf(Resource::expectedBytes)
        if (pending.isEmpty()) return@withContext initialStatus

        var bytesFromCompletedParts = 0L
        for (resource in pending) {
            val archive = File(appContext.cacheDir, "${resource.part.name.lowercase()}-${System.nanoTime()}.download")
            try {
                downloadResource(appContext, resource, archive) { received ->
                    onProgress(
                        QpcV2DownloadProgress(
                            part = resource.part,
                            receivedBytes = bytesFromCompletedParts + received,
                            totalBytes = totalBytes
                        )
                    )
                }
                QpcV2PackageInstaller.installDownloadedArchive(appContext, archive, resource.part)
                bytesFromCompletedParts += resource.expectedBytes
                onProgress(QpcV2DownloadProgress(resource.part, bytesFromCompletedParts, totalBytes))
            } finally {
                archive.delete()
            }
        }
        QpcV2PackageInstaller.status(appContext)
    }

    private fun downloadResource(
        context: Context,
        resource: Resource,
        destination: File,
        onProgress: (Long) -> Unit
    ) {
        var url = HttpUrl.get(resource.url)
        repeat(MAX_REDIRECTS + 1) { redirectCount ->
            val requestBuilder = Request.Builder()
                .url(url)
                .header("User-Agent", "RafiqAndroid/1.0")
                .get()

            if (url.host == QUL_HOST) {
                val cookie = CookieManager.getInstance().getCookie(url.toString())
                if (cookie.isNullOrBlank()) throw QpcV2SignInRequiredException()
                requestBuilder.header("Cookie", cookie)
            }

            client.newCall(requestBuilder.build()).execute().use { response ->
                if (response.isRedirect) {
                    val location = response.header("Location")
                        ?: error("تعذّر متابعة رابط تنزيل ${resource.part.title}.")
                    val nextUrl = url.resolve(location)
                        ?: error("رابط التنزيل غير صالح.")
                    if (nextUrl.host == QUL_HOST && nextUrl.encodedPath.contains("sign_in")) {
                        throw QpcV2SignInRequiredException()
                    }
                    url = nextUrl
                    return@use
                }
                if (response.code == 401 || response.code == 403) throw QpcV2SignInRequiredException()
                check(response.isSuccessful) { "تعذّر تنزيل ${resource.part.title} (HTTP ${response.code})." }

                val body = response.body ?: error("الملف الذي وصل من المصدر فارغ.")
                val digest = MessageDigest.getInstance("SHA-256")
                var received = 0L
                destination.outputStream().buffered().use { output ->
                    body.byteStream().use { input ->
                        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                        while (true) {
                            val count = input.read(buffer)
                            if (count < 0) break
                            received += count
                            require(received <= resource.expectedBytes) {
                                "حجم ${resource.part.title} أكبر من الحجم المتوقع."
                            }
                            digest.update(buffer, 0, count)
                            output.write(buffer, 0, count)
                            onProgress(received)
                        }
                    }
                }
                require(received == resource.expectedBytes) {
                    "اكتمل تنزيل ${resource.part.title} بحجم غير مطابق؛ أعد المحاولة."
                }
                val actualHash = digest.digest().joinToString("") { "%02X".format(it.toInt() and 0xff) }
                require(actualHash.equals(resource.sha256, ignoreCase = true)) {
                    "تعذّر التحقق من سلامة ${resource.part.title}."
                }
                return
            }
        }
        error("تجاوز رابط التنزيل عدد التحويلات المسموح.")
    }

    private fun isInstalled(status: QpcV2InstallStatus, part: QpcV2PackagePart): Boolean = when (part) {
        QpcV2PackagePart.LAYOUT -> status.hasLayout
        QpcV2PackagePart.SCRIPT -> status.hasScript
        QpcV2PackagePart.FONTS -> status.pageFontCount == 604
    }

    private const val QUL_HOST = "qul.tarteel.ai"
    private const val MAX_REDIRECTS = 5
}
