package com.example.data.api

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path

@JsonClass(generateAdapter = true)
data class QuranApiResponse<T>(
    @Json(name = "code") val code: Int?,
    @Json(name = "status") val status: String?,
    @Json(name = "data") val data: T?
)

@JsonClass(generateAdapter = true)
data class SurahCloudDto(
    @Json(name = "number") val number: Int,
    @Json(name = "name") val name: String?,
    @Json(name = "englishName") val englishName: String?,
    @Json(name = "revelationType") val revelationType: String?,
    @Json(name = "numberOfAyahs") val numberOfAyahs: Int,
    @Json(name = "ayahs") val ayahs: List<AyahCloudDto>?
)

@JsonClass(generateAdapter = true)
data class AyahCloudDto(
    @Json(name = "number") val number: Int,
    @Json(name = "text") val text: String,
    @Json(name = "numberInSurah") val numberInSurah: Int,
    @Json(name = "juz") val juz: Int?,
    @Json(name = "page") val page: Int? = null
)

@JsonClass(generateAdapter = true)
data class SurahInPageDto(
    @Json(name = "number") val number: Int,
    @Json(name = "name") val name: String?,
    @Json(name = "englishName") val englishName: String?,
    @Json(name = "revelationType") val revelationType: String?,
    @Json(name = "numberOfAyahs") val numberOfAyahs: Int?
)

@JsonClass(generateAdapter = true)
data class AyahInPageDto(
    @Json(name = "number") val number: Int,
    @Json(name = "text") val text: String,
    @Json(name = "numberInSurah") val numberInSurah: Int,
    @Json(name = "juz") val juz: Int?,
    @Json(name = "page") val page: Int?,
    @Json(name = "surah") val surah: SurahInPageDto?
)

@JsonClass(generateAdapter = true)
data class PageCloudDto(
    @Json(name = "number") val number: Int,
    @Json(name = "ayahs") val ayahs: List<AyahInPageDto>?
)

interface QuranApiService {
    @GET("v1/surah/{surahNumber}/quran-uthmani")
    suspend fun getSurahUthmani(
        @Path("surahNumber") surahNumber: Int
    ): Response<QuranApiResponse<SurahCloudDto>>

    @GET("v1/page/{pageNumber}/quran-uthmani")
    suspend fun getPageUthmani(
        @Path("pageNumber") pageNumber: Int
    ): Response<QuranApiResponse<PageCloudDto>>
}
