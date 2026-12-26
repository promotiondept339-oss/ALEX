package com.alex.assistant

import android.annotation.SuppressLint
import android.app.AlertDialog
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.FragmentActivity

/** User-controlled browser. JavaScript and local-file access stay disabled by default. */
class AlexBrowserActivity : FragmentActivity() {
    private lateinit var browser: WebView
    private lateinit var address: EditText
    private lateinit var status: TextView

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(12), dp(12), dp(8))
            setBackgroundColor(0xFF07111F.toInt())
        }
        val title = TextView(this).apply {
            text = "ALEX • BROWSER & RESEARCH"
            textSize = 16f
            setTextColor(0xFFEAF4FF.toInt())
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, dp(10))
        }
        root.addView(title)
        address = EditText(this).apply {
            hint = "Enter website or search"
            isSingleLine = true
            setTextColor(0xFFFFFFFF.toInt())
            setHintTextColor(0xFF91A9C5.toInt())
            setBackgroundColor(0xFF142943.toInt())
            setPadding(dp(10), 0, dp(10), 0)
        }
        root.addView(address, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(48)))
        val controls = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        controls.addView(actionButton("Go") { loadAddress() }, buttonParams())
        controls.addView(actionButton("Back") { if (browser.canGoBack()) browser.goBack() }, buttonParams())
        controls.addView(actionButton("Reload") { browser.reload() }, buttonParams())
        controls.addView(actionButton("Ask Alex") { askAlex() }, buttonParams(1.3f))
        root.addView(controls)
        status = TextView(this).apply {
            text = "Browsing stays on this screen. Use Ask Alex to search with the local command layer."
            textSize = 11f
            setTextColor(0xFF91A9C5.toInt())
            setPadding(0, dp(6), 0, dp(6))
        }
        root.addView(status)
        browser = WebView(this)
        browser.settings.javaScriptEnabled = false
        browser.settings.allowFileAccess = false
        browser.settings.allowContentAccess = false
        browser.settings.domStorageEnabled = false
        browser.webChromeClient = WebChromeClient()
        browser.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                val scheme = request?.url?.scheme?.lowercase()
                return scheme != "https" && scheme != "http"
            }
            override fun onPageFinished(view: WebView?, url: String?) {
                address.setText(url.orEmpty())
                status.text = view?.title?.take(120) ?: "Page loaded"
            }
        }
        root.addView(browser, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        setContentView(root)
        browser.loadUrl("https://www.google.com/")
    }

    private fun loadAddress() {
        val raw = address.text.toString().trim()
        if (raw.isBlank()) return
        val url = when {
            raw.startsWith("https://", true) || raw.startsWith("http://", true) -> raw
            raw.contains(" ") || !raw.contains(".") -> "https://www.google.com/search?q=" + android.net.Uri.encode(raw)
            else -> "https://$raw"
        }
        browser.loadUrl(url)
    }

    private fun askAlex() {
        val question = EditText(this).apply { hint = "Ask a question or enter search terms" }
        AlertDialog.Builder(this)
            .setTitle("Ask Alex")
            .setMessage("This build can run supported offline commands and open web searches. A conversational AI model is not connected yet.")
            .setView(question)
            .setPositiveButton("Search web") { _, _ ->
                val q = question.text.toString().trim()
                if (q.isNotBlank()) {
                    address.setText("https://www.google.com/search?q=" + android.net.Uri.encode(q))
                    loadAddress()
                    status.text = "Opened web search. AI-generated summary is not available in this build."
                }
            }
            .setNegativeButton("Close", null)
            .show()
    }

    private fun actionButton(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        isAllCaps = false
        textSize = 10f
        setOnClickListener { action() }
    }
    private fun buttonParams(weight: Float = 1f) =
        LinearLayout.LayoutParams(0, dp(46), weight).apply { setMargins(dp(2), dp(4), dp(2), dp(4)) }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    override fun onDestroy() {
        browser.stopLoading()
        browser.destroy()
        super.onDestroy()
    }
}