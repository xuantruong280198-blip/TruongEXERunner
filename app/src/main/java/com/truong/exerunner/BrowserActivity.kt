package com.truong.exerunner

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.View
import android.view.inputmethod.EditorInfo
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.*

class BrowserActivity : Activity() {
    private lateinit var web: WebView
    private lateinit var address: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(10, 16, 29)
        window.navigationBarColor = Color.rgb(10, 16, 29)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(10, 16, 29))
            setPadding(10, 10, 10, 0)
        }
        val bar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val back = Button(this).apply {
            text = "‹"
            isAllCaps = false
            setOnClickListener { if (web.canGoBack()) web.goBack() }
        }
        val reload = Button(this).apply {
            text = "↻"
            isAllCaps = false
            setOnClickListener { web.reload() }
        }
        address = EditText(this).apply {
            setSingleLine(true)
            textSize = 14f
            setTextColor(Color.WHITE)
            setHintTextColor(Color.LTGRAY)
            hint = "Nhập địa chỉ website"
            setHint("https://")
            imeOptions = EditorInfo.IME_ACTION_GO
            setBackgroundColor(Color.rgb(28, 40, 60))
            setPadding(12, 0, 12, 0)
            setOnEditorActionListener { _, action, _ ->
                if (action == EditorInfo.IME_ACTION_GO) { navigate(); true } else false
            }
        }
        val go = Button(this).apply {
            text = "Đi"
            isAllCaps = false
            setOnClickListener { navigate() }
        }
        bar.addView(back, LinearLayout.LayoutParams(48, 48))
        bar.addView(address, LinearLayout.LayoutParams(0, 48, 1f))
        bar.addView(go, LinearLayout.LayoutParams(52, 48))
        bar.addView(reload, LinearLayout.LayoutParams(48, 48))
        root.addView(bar)

        web = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.javaScriptCanOpenWindowsAutomatically = false
            settings.setSupportMultipleWindows(false)
            webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView?, url: String?) {
                    if (url != null) address.setText(url)
                }
            }
            webChromeClient = WebChromeClient()
            loadUrl("https://www.google.com")
        }
        root.addView(web, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun navigate() {
        var value = address.text.toString().trim()
        if (value.isBlank()) return
        if (!value.contains("://")) {
            value = if (value.contains(" ") || !value.contains(".")) {
                "https://www.google.com/search?q=" + android.net.Uri.encode(value)
            } else "https://$value"
        }
        web.loadUrl(value)
    }

    override fun onBackPressed() {
        if (::web.isInitialized && web.canGoBack()) web.goBack() else super.onBackPressed()
    }

    override fun onDestroy() {
        if (::web.isInitialized) web.destroy()
        super.onDestroy()
    }
}
