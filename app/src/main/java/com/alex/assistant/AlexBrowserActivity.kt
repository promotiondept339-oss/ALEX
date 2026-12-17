package com.alex.assistant

import android.annotation.SuppressLint
import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.Toast
import android.graphics.Color
import android.view.View

class AlexBrowserActivity : Activity() {
    private lateinit var web: WebView
    private lateinit var address: EditText
    private lateinit var progress: ProgressBar

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(4, 10, 24))
            setPadding(10, 12, 10, 8)
        }
        val bar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        address = EditText(this).apply {
            hint = "Search or enter an HTTPS website"
            textSize = 14f
            setSingleLine(true)
            setTextColor(Color.WHITE)
            setHintTextColor(0xFF8DA5C5.toInt())
            setBackgroundColor(0xFF13233B.toInt())
            setPadding(12, 4, 12, 4)
        }
        val go = Button(this).apply {
            text = "GO"
            setOnClickListener { navigate() }
        }
        bar.addView(address, LinearLayout.LayoutParams(0, 52, 1f))
        bar.addView(go, LinearLayout.LayoutParams(64, 52))
        progress = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply { visibility = View.GONE }
        web = WebView(this)
        web.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            allowFileAccess = false
            allowContentAccess = false
            javaScriptCanOpenWindowsAutomatically = false
            setSupportMultipleWindows(false)
            mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
            safeBrowsingEnabled = true
        }
        CookieManager.getInstance().setAcceptCookie(true)
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, false)
        web.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, value: Int) {
                progress.progress = value
                progress.visibility = if (value in 1..99) View.VISIBLE else View.GONE
            }
        }
        web.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                if (request.url.scheme != "https") {
                    Toast.makeText(this@AlexBrowserActivity, "Alex Browser allows HTTPS pages only.", Toast.LENGTH_SHORT).show()
                    return true
                }
                return false
            }
            override fun onPageFinished(view: WebView?, url: String?) {
                address.setText(url ?: "")
            }
        }
        page.addView(bar)
        page.addView(progress, LinearLayout.LayoutParams(-1, 4))
        page.addView(web, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(page)
        web.loadUrl("https://www.google.com")
    }

    private fun navigate() {
        val raw = address.text.toString().trim()
        if (raw.isBlank()) return
        val target = if (raw.contains(" ") || (!raw.contains(".") && !raw.startsWith("https://"))) {
            "https://www.google.com/search?q=" + android.net.Uri.encode(raw)
        } else if (raw.startsWith("https://")) raw else "https://$raw"
        val uri = android.net.Uri.parse(target)
        if (uri.scheme != "https" || uri.host.isNullOrBlank()) {
            Toast.makeText(this, "Please enter a valid HTTPS website or search.", Toast.LENGTH_LONG).show()
            return
        }
        web.loadUrl(target)
    }

    @Deprecated("Deprecated in Android")
    override fun onBackPressed() {
        if (this::web.isInitialized && web.canGoBack()) web.goBack() else super.onBackPressed()
    }

    override fun onDestroy() {
        if (this::web.isInitialized) {
            web.stopLoading()
            web.destroy()
        }
        super.onDestroy()
    }
}
