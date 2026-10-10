package com.example.guardian

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

/**
 * System-Wide Floating Reminder & Search Blocker Popup Overlay.
 * Appears prominently over any app or browser when inappropriate searches or words are detected.
 * Alerts the user with Islamic verses, confirms page closure & text erasure, and offers instant istighfar.
 */
object FloatingReminderOverlay {

    private var activeOverlayView: View? = null
    private var windowManager: WindowManager? = null
    private val handler = Handler(Looper.getMainLooper())
    private var dismissRunnable: Runnable? = null

    private val REMINDERS = listOf(
        "«مَا يَلْفِظُ مِن قَوْلٍ إِلَّا لَدَيْهِ رَقِيبٌ عَتِيدٌ» [ق: 18]",
        "«وَقُولُوا لِلنَّاسِ حُسْنًا» [البقرة: 83]",
        "«إِنَّ السَّمْعَ وَالْبَصَرَ وَالْفُؤَادَ كُلُّ أُولَٰئِكَ كَانَ عَنْهُ مَسْئُولًا» [الإسراء: 36]",
        "قال ﷺ: «المسلم من سلم المسلمون من لسانه ويده» [متفق عليه]",
        "«وَقُل لِّعِبَادِي يَقُولُوا الَّتِي هِيَ أَحْسَنُ» [الإسراء: 53]"
    )

    private const val SEARCH_GUARD_VERSE =
        "«قُل لِّلْمُؤْمِنِينَ يَغُضُّوا۟ مِنْ أَبْصَٰرِهِمْ وَيَحْفَظُوا۟ فُرُوجَهُمْ ۚ ذَٰلِكَ أَزْكَىٰ لَهُمْ ۗ إِنَّ اللَّهَ خَبِيرٌ بِمَا يَصْنَعُونَ» [النور: 30]"

    fun show(
        context: Context,
        detectedWord: String?,
        category: ViolationCategory = ViolationCategory.NONE,
        isSearchBlocked: Boolean = false
    ) {
        // Overlay permission check
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(context)) {
            return
        }

        handler.post {
            try {
                dismiss() // Remove existing if already visible

                windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager

                val layoutType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                } else {
                    @Suppress("DEPRECATION")
                    WindowManager.LayoutParams.TYPE_PHONE
                }

                val isPopup = isSearchBlocked || category == ViolationCategory.ADULT_SEARCH || category == ViolationCategory.BLASPHEMY

                val displayMetrics = context.resources.displayMetrics
                val targetWidth = if (isPopup) {
                    (displayMetrics.widthPixels * 0.92f).toInt()
                } else {
                    WindowManager.LayoutParams.MATCH_PARENT
                }

                val params = WindowManager.LayoutParams(
                    targetWidth,
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    layoutType,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                            WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
                    PixelFormat.TRANSLUCENT
                ).apply {
                    if (isPopup) {
                        gravity = Gravity.CENTER
                        y = 0
                    } else {
                        gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                        y = 100
                    }
                }

                val container = buildOverlayView(context, detectedWord, category, isSearchBlocked)
                activeOverlayView = container
                windowManager?.addView(container, params)

                // Trigger gentle vibration
                triggerVibration(context)

                // Auto-dismiss after 6.5 seconds
                dismissRunnable = Runnable { dismiss() }
                handler.postDelayed(dismissRunnable!!, 6500L)

            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun buildOverlayView(
        context: Context,
        detectedWord: String?,
        category: ViolationCategory,
        isSearchBlocked: Boolean
    ): View {
        val isSevereOrSearch = isSearchBlocked ||
                category == ViolationCategory.ADULT_SEARCH ||
                category == ViolationCategory.GAMBLING ||
                category == ViolationCategory.DATING ||
                category == ViolationCategory.PROXY_VPN ||
                category == ViolationCategory.BLASPHEMY ||
                category == ViolationCategory.DRUGS_GAMBLING

        val (titleString, verseString, detailString) = when (category) {
            ViolationCategory.GAMBLING, ViolationCategory.DRUGS_GAMBLING -> Triple(
                "⚠️ تم حظر موقع مراهنات وقمار وإغلاق الصفحة",
                "«إِنَّمَا يُرِيدُ الشَّيْطَانُ أَن يُوقِعَ بَيْنَكُمُ الْعَدَاوَةَ وَالْبَغْضَاءَ فِي الْخَمْرِ وَالْمَيْسِرِ وَيَصُدَّكُمْ عَن ذِكْرِ اللَّهِ وَعَنِ الصَّلَاةِ ۖ فَهَلْ أَنتُم مُّنتَهُونَ» [المائدة: 91]",
                "تم إغلاق صالة القمار أو موقع المراهنات وحجبه صيانةً لمالك ودينك رعاك الله."
            )
            ViolationCategory.PROXY_VPN -> Triple(
                "⚠️ تم حظر محاولة تجاوز الحجب وإغلاق الصفحة",
                "«يَسْتَخْفُونَ مِنَ النَّاسِ وَلَا يَسْتَخْفُونَ مِنَ اللَّهِ وَهُوَ مَعَهُمْ» [النساء: 108]",
                "تم منع وسيلة كسر الحجب أو البروكسي حمايةً لك من الالتفاف وصيانةً لأمانك."
            )
            ViolationCategory.DATING -> Triple(
                "⚠️ تم حظر موقع وتطبيق مواعدة وإغلاق الصفحة",
                "«وَلَا تَقْرَبُوا الزِّنَىٰ ۖ إِنَّهُ كَانَ فَاحِشَةً وَسَاءَ سَبِيلًا» [الإسراء: 32]",
                "تم إغلاق تطبيق أو موقع التعارف غير اللائق ومسح الرابط صيانةً لعفتك وطهارتك."
            )
            ViolationCategory.BLASPHEMY -> Triple(
                "⚠️ تم رصد ازدراء للمقدسات ومسح النص فوراً",
                "«وَلَئِن سَأَلْتَهُمْ لَيَقُولُنَّ إِنَّمَا كُنَّا نَخُوضُ وَنَلْعَبُ ۚ قُلْ أَبِاللَّهِ وَآيَاتِهِ وَرَسُولِهِ كُنتُمْ تَسْتَهْزِئُونَ» [التوبة: 65]",
                "تم مسح ما كُتب صيانةً لعقيدتك وحرمة دينك، واستغفر الله العظيم وتب إليه."
            )
            ViolationCategory.ADULT_SEARCH -> Triple(
                "⚠️ تم حظر هذا البحث وإغلاق الصفحة",
                SEARCH_GUARD_VERSE,
                "تم مسح عبارة البحث وإغلاق الصفحة صيانةً لدينك وبصرك وقلبك رعاك الله."
            )
            else -> if (isSearchBlocked) {
                Triple(
                    "⚠️ تم حظر هذا البحث وإغلاق الصفحة",
                    SEARCH_GUARD_VERSE,
                    "تم مسح ما كتبت وإغلاق الصفحة صيانةً لدينك وبصرك رعاك الله."
                )
            } else {
                Triple(
                    "🛡️ رفيق المسلم: حارس الطهارة والكلم الطيب",
                    REMINDERS.random(),
                    "تم مسح الكلمة غير اللائقة تلقائياً. حافِظ على طهارة لسانك رعاك الله."
                )
            }
        }

        val rootLayout = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(40, 32, 40, 32)

            // Deep Emerald Islamic background with radiant Gold border
            background = GradientDrawable().apply {
                setColor(0xFC11241C.toInt()) // Deep Dark Islamic Emerald
                cornerRadius = 42f
                setStroke(4, if (isSevereOrSearch) 0xFFE5A93C.toInt() else 0xFFD4AF37.toInt())
            }
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }

        // Header Title
        val titleText = TextView(context).apply {
            text = titleString
            textSize = 15.5f
            setTextColor(0xFFFFD54F.toInt()) // Warm Golden Yellow
            setTypeface(null, Typeface.BOLD)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 10)
        }
        rootLayout.addView(titleText)

        // Status Badges Row (if search or severe block)
        if (isSevereOrSearch) {
            val badgeLayout = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
                setPadding(0, 0, 0, 12)
            }

            val badge1 = createBadge(context, "🚫 أُغلقت الصفحة وحُجب الرابط", 0xFFD32F2F.toInt())
            val badge2 = createBadge(context, "🧹 مُسح النص تماماً", 0xFF2E7D32.toInt())
            badgeLayout.addView(badge1)
            badgeLayout.addView(badge2)
            rootLayout.addView(badgeLayout)
        }

        // Islamic Ayah Reminder
        val quoteText = TextView(context).apply {
            text = verseString
            textSize = 13.5f
            setTextColor(Color.WHITE)
            setTypeface(null, Typeface.BOLD)
            gravity = Gravity.CENTER
            setPadding(0, 4, 0, 10)
            setLineSpacing(6f, 1.15f)
        }
        rootLayout.addView(quoteText)

        // Subtitle explanation
        val detailText = TextView(context).apply {
            text = detailString
            textSize = 12f
            setTextColor(0xFFCFD8DC.toInt())
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 18)
        }
        rootLayout.addView(detailText)

        // Action Button: "أَسْتَغْفِرُ اللَّهَ الْعَظِيمَ وَأَتُوبُ إِلَيْهِ"
        val dismissButton = Button(context).apply {
            text = "أَسْتَغْفِرُ اللَّهَ الْعَظِيمَ وَأَتُوبُ إِلَيْهِ  ✓"
            textSize = 13f
            setTextColor(0xFF0F1E19.toInt()) // Dark text on gold
            setTypeface(null, Typeface.BOLD)
            background = GradientDrawable().apply {
                setColor(0xFFD4AF37.toInt()) // Islamic Gold button
                cornerRadius = 26f
            }
            setPadding(40, 12, 40, 12)
            setOnClickListener {
                dismiss()
            }
        }
        rootLayout.addView(dismissButton)

        return rootLayout
    }

    private fun createBadge(context: Context, textContent: String, bgColor: Int): TextView {
        return TextView(context).apply {
            text = textContent
            textSize = 11f
            setTextColor(Color.WHITE)
            setTypeface(null, Typeface.BOLD)
            background = GradientDrawable().apply {
                setColor(bgColor)
                cornerRadius = 14f
            }
            setPadding(18, 6, 18, 6)
            val marginParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(8, 0, 8, 0)
            }
            layoutParams = marginParams
        }
    }

    fun dismiss() {
        handler.removeCallbacksAndMessages(null)
        dismissRunnable = null
        try {
            activeOverlayView?.let {
                windowManager?.removeViewImmediate(it)
            }
        } catch (_: Exception) {
        } finally {
            activeOverlayView = null
        }
    }

    private fun triggerVibration(context: Context) {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? android.os.VibratorManager
                vibratorManager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            } ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(
                    VibrationEffect.createWaveform(
                        longArrayOf(0, 140, 90, 180),
                        -1
                    )
                )
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(280)
            }
        } catch (_: Exception) {
        }
    }
}
