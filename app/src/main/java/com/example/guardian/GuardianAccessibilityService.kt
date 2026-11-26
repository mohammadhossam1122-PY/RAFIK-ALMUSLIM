package com.example.guardian

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

/**
 * Enterprise-grade Background Accessibility Service.
 * Real-time monitoring and moderation of text typed across messaging apps, browsers, and search bars.
 * Immediately erases inappropriate text, closes the violating search page/tab, and displays a prominent Islamic popup.
 */
class GuardianAccessibilityService : AccessibilityService() {

    private var lastAlertTime = 0L
    private val ALERT_THROTTLE_MS = 2500L // Prevent alert spamming for multiple keystrokes of the same word
    private val mainHandler = Handler(Looper.getMainLooper())

    override fun onServiceConnected() {
        super.onServiceConnected()
        ContentFilterEngine.init(this)

        serviceInfo = (serviceInfo ?: AccessibilityServiceInfo()).apply {
            eventTypes = AccessibilityEvent.TYPE_VIEW_TEXT_CHANGED or
                    AccessibilityEvent.TYPE_VIEW_FOCUSED or
                    AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED or
                    AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
            feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC
            notificationTimeout = 60
            flags = AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS or
                    AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return

        // Check if Guardian feature is enabled by user/parent
        if (!ContentFilterEngine.isGuardianEnabled(this)) return

        // Skip events coming from the Rafiq app itself to avoid duplicate handling
        val pkg = event.packageName?.toString() ?: ""
        if (pkg == packageName) return

        val eventType = event.eventType
        if (eventType != AccessibilityEvent.TYPE_VIEW_TEXT_CHANGED &&
            eventType != AccessibilityEvent.TYPE_VIEW_FOCUSED &&
            eventType != AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED &&
            eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
        ) {
            return
        }

        // 1. Extract text from event payload
        val sb = StringBuilder()
        event.text?.forEach { sb.append(it).append(" ") }

        // 2. Also inspect the source node directly if available
        val sourceNode = try {
            event.source
        } catch (_: Exception) {
            null
        }

        val isEditable = sourceNode?.isEditable == true

        // For passive window content changes where nothing is being edited, ignore background redraws
        if (eventType == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED && !isEditable && !isLikelySearchContext(pkg, sb.toString())) {
            return
        }

        if (isEditable) {
            sourceNode?.text?.let {
                if (it.isNotBlank()) sb.append(" ").append(it)
            }
        }

        val capturedText = sb.toString().trim()
        if (capturedText.isBlank()) return

        // 3. Moderate text through ContentFilterEngine
        val filterResult = ContentFilterEngine.checkText(capturedText)
        if (filterResult.isViolating) {
            val now = System.currentTimeMillis()
            if (now - lastAlertTime < ALERT_THROTTLE_MS) {
                return
            }
            lastAlertTime = now

            val isWhitelistedApp = ContentFilterEngine.isWhitelistedPackage(pkg)
            val isWhitelistedDomain = ContentFilterEngine.isWhitelistedDomain(capturedText)

            val isSevereCategory = (
                    filterResult.category == ViolationCategory.ADULT_SEARCH ||
                    filterResult.category == ViolationCategory.GAMBLING ||
                    filterResult.category == ViolationCategory.DATING ||
                    filterResult.category == ViolationCategory.PROXY_VPN ||
                    filterResult.category == ViolationCategory.BLASPHEMY ||
                    filterResult.category == ViolationCategory.DRUGS_GAMBLING
            )

            // Page closure is strictly reserved for navigating to blocked domains or explicit adult search engine queries.
            // It MUST NEVER close pages when a user is simply typing in an input field (notes, comments, chat, forms).
            val isSearchOrSevere = !isWhitelistedApp && !isWhitelistedDomain && isSevereCategory &&
                    isLikelySearchContext(pkg, capturedText)

            // 4. Handle text deletion / sanitization
            if (ContentFilterEngine.isAutoEraseEnabled(this)) {
                // Remove only the matched word/phrase and preserve all other typed text.
                val rawText = sourceNode?.text?.toString() ?: capturedText
                val cleanedText = ContentFilterEngine.sanitizeMatchedContent(rawText, filterResult)
                if (cleanedText != rawText) {
                    setNodeText(sourceNode, cleanedText)
                    try {
                        val focusedNode = rootInActiveWindow?.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
                        if (focusedNode != null && focusedNode != sourceNode) {
                            setNodeText(focusedNode, cleanedText)
                        }
                    } catch (_: Exception) {
                    }
                }
            }

            // 5. Close the page / search results if enabled (ONLY for severe domain navigation and adult searches)
            if (ContentFilterEngine.isClosePageEnabled(this) && isSearchOrSevere) {
                // Immediate back navigation to dismiss search results or tab
                performGlobalAction(GLOBAL_ACTION_BACK)
                // Delayed follow-up back navigation to ensure closing dropdowns/search pages
                mainHandler.postDelayed({
                    try {
                        performGlobalAction(GLOBAL_ACTION_BACK)
                    } catch (_: Exception) {
                    }
                }, 350L)
            }

            // 6. Log incident securely
            GuardianIncidentLogger.logIncident(
                context = this,
                appPackage = pkg,
                matchedWord = filterResult.matchedWord ?: "محتوى غير لائق",
                category = filterResult.category.titleAr
            )

            // 7. Display floating Islamic reminder popup overlay or fallback to instant notification
            if (GuardianManager.canDrawOverlays(this)) {
                FloatingReminderOverlay.show(
                    context = this,
                    detectedWord = filterResult.matchedWord,
                    category = filterResult.category,
                    isSearchBlocked = isSearchOrSevere
                )
            } else {
                // If draw over other apps is not granted, immediately inform user via High-Priority Notification
                val title = if (isSearchOrSevere) "🛡️ تم حظر محتوى غير لائق" else "🛡️ رفيق المسلم: تنبيه الحارس الذكي"
                val body = if (isSearchOrSevere) {
                    "«قُل لِّلْمُؤْمِنِينَ يَغُضُّوا۟ مِنْ أَبْصَٰرِهِمْ» تم حظر البحث ومسحه صيانةً لبصرك ودينك."
                } else {
                    "«مَا يَلْفِظُ مِن قَوْلٍ إِلَّا لَدَيْهِ رَقِيبٌ عَتِيدٌ» تم رصد وتصفية لفظ غير لائق."
                }
                com.example.notifications.SmartNotificationManager.sendGuardianNotification(this, title, body)
            }
        }
    }

    private fun setNodeText(node: AccessibilityNodeInfo?, newText: String) {
        if (node == null) return
        try {
            if (node.isEditable) {
                val oldText = node.text?.toString().orEmpty()
                val oldSelectionStart = node.textSelectionStart
                val oldSelectionEnd = node.textSelectionEnd
                val arguments = Bundle().apply {
                    putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, newText)
                }
                val updated = node.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, arguments)

                if (updated && oldSelectionStart >= 0 && oldSelectionEnd >= 0) {
                    var commonPrefix = 0
                    val prefixLimit = minOf(oldText.length, newText.length)
                    while (commonPrefix < prefixLimit && oldText[commonPrefix] == newText[commonPrefix]) {
                        commonPrefix++
                    }

                    var commonSuffix = 0
                    while (commonSuffix < oldText.length - commonPrefix &&
                        commonSuffix < newText.length - commonPrefix &&
                        oldText[oldText.lastIndex - commonSuffix] == newText[newText.lastIndex - commonSuffix]
                    ) {
                        commonSuffix++
                    }

                    val oldChangedEnd = oldText.length - commonSuffix
                    val newChangedEnd = newText.length - commonSuffix
                    fun adjusted(position: Int): Int = when {
                        position <= commonPrefix -> position
                        position >= oldChangedEnd -> position + (newChangedEnd - oldChangedEnd)
                        else -> newChangedEnd
                    }.coerceIn(0, newText.length)

                    val selectionArguments = Bundle().apply {
                        putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_START_INT, adjusted(oldSelectionStart))
                        putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_END_INT, adjusted(oldSelectionEnd))
                    }
                    node.performAction(AccessibilityNodeInfo.ACTION_SET_SELECTION, selectionArguments)
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun isLikelySearchContext(pkg: String, text: String): Boolean {
        if (ContentFilterEngine.isWhitelistedPackage(pkg) || ContentFilterEngine.isWhitelistedDomain(text)) {
            return false
        }
        val lowerPkg = pkg.lowercase()
        val lowerText = text.lowercase()
        return lowerPkg.contains("chrome") ||
                lowerPkg.contains("browser") ||
                lowerPkg.contains("search") ||
                lowerPkg.contains("google") ||
                lowerPkg.contains("firefox") ||
                lowerPkg.contains("opera") ||
                lowerPkg.contains("edge") ||
                lowerPkg.contains("brave") ||
                lowerPkg.contains("duckduckgo") ||
                lowerPkg.contains("samsung.android.app.sbrowser") ||
                lowerPkg.contains("webview") ||
                lowerPkg.contains("explore") ||
                lowerText.contains("http://") ||
                lowerText.contains("https://") ||
                lowerText.contains("www.") ||
                lowerText.contains(".com") ||
                lowerText.contains(".net") ||
                lowerText.contains(".org")
    }

    override fun onInterrupt() {
        FloatingReminderOverlay.dismiss()
    }

    override fun onDestroy() {
        FloatingReminderOverlay.dismiss()
        super.onDestroy()
    }
}
