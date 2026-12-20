package com.atlasflame.tv

import android.accessibilityservice.AccessibilityService
import android.graphics.PixelFormat
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import java.util.concurrent.Executors

class CaptionAccessibilityService : AccessibilityService() {
    private val worker = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())
    private lateinit var booster: CaptionBooster
    private var overlay: SubtitleOverlayView? = null
    private var hideOverlay: Runnable? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        booster = CaptionBooster()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || event.isPassword) return
        if (event.eventType != AccessibilityEvent.TYPE_VIEW_TEXT_CHANGED &&
            event.eventType != AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED
        ) return

        val packageName = event.packageName?.toString().orEmpty()
        if (packageName == this.packageName) return
        val changedText = event.text
            .asSequence()
            .map { it.toString() }
            .map(String::trim)
            .firstOrNull { it.isNotEmpty() }
            ?: event.source?.text?.toString()?.trim().orEmpty()
        if (changedText.isEmpty() || changedText.length > 500) return

        worker.execute {
            val result = booster.boost(changedText, packageName) ?: return@execute
            mainHandler.post { showCaption(result) }
        }
    }

    override fun onInterrupt() = hideCaption()

    override fun onDestroy() {
        worker.shutdownNow()
        hideCaption()
        super.onDestroy()
    }

    private fun showCaption(caption: BoostedCaption) {
        val windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        val currentOverlay = overlay ?: SubtitleOverlayView(this).also { view ->
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT,
            ).apply {
                gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
                y = 36
            }
            windowManager.addView(view, params)
            overlay = view
        }

        currentOverlay.text = caption.text
        hideOverlay?.let(mainHandler::removeCallbacks)
        hideOverlay = Runnable { hideCaption() }.also {
            mainHandler.postDelayed(it, caption.durationMillis)
        }
    }

    private fun hideCaption() {
        hideOverlay?.let(mainHandler::removeCallbacks)
        hideOverlay = null
        overlay?.let {
            val windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
            windowManager.removeView(it)
        }
        overlay = null
    }
}
