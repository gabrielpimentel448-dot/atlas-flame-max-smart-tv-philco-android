package com.atlasflame.tv

import android.app.Activity
import android.content.Intent
import android.graphics.Typeface
import android.graphics.Color
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import android.view.accessibility.AccessibilityManager
import android.provider.Settings
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.webkit.WebView
import android.webkit.WebViewClient

class MainActivity : Activity() {
    private val REQ_MEDIA_PROJECTION = 1001
    private lateinit var accessibilityStatus: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#02050d"))
            setPadding(16, 10, 16, 0)
        }
        val title = TextView(this).apply {
            text = getString(R.string.app_name)
            textSize = 20f
            setTextColor(Color.WHITE)
            setTypeface(typeface, Typeface.BOLD)
        }
        accessibilityStatus = TextView(this).apply {
            textSize = 14f
            setTextColor(Color.LTGRAY)
            setPadding(0, 6, 0, 6)
        }
        val accessibilityButton = Button(this).apply {
            text = getString(R.string.configure_captions)
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        }
        root.addView(title)
        root.addView(accessibilityStatus)
        root.addView(accessibilityButton)

        val webView = WebView(this)
        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true
        webView.setBackgroundColor(Color.parseColor("#02050d"))
        webView.webViewClient = WebViewClient()
        webView.loadUrl("http://127.0.0.1:8080/")
        root.addView(
            webView,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f),
        )
        setContentView(root)

        val mpm = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        startActivityForResult(mpm.createScreenCaptureIntent(), REQ_MEDIA_PROJECTION)
    }

    override fun onResume() {
        super.onResume()
        val accessibilityManager = getSystemService(ACCESSIBILITY_SERVICE) as AccessibilityManager
        val enabled = accessibilityManager
            .getEnabledAccessibilityServiceList(android.accessibilityservice.AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
            .any {
                it.resolveInfo.serviceInfo.packageName == packageName &&
                    it.resolveInfo.serviceInfo.name == CaptionAccessibilityService::class.java.name
        }
        accessibilityStatus.setText(
            if (enabled) R.string.caption_service_enabled else R.string.caption_service_disabled,
        )
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQ_MEDIA_PROJECTION && resultCode == RESULT_OK && data != null) {
            val svc = Intent(this, TranslationBackgroundService::class.java).apply {
                putExtra("RESULT_CODE", resultCode)
                putExtra("RESULT_DATA", data)
            }
            startForegroundService(svc)
        }
    }
}
