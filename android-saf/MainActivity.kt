package com.apwlabs.pyreide

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import com.apwlabs.pyreide.saf.SafBridge

class MainActivity : ComponentActivity() {

    private lateinit var webView: WebView
    private lateinit var safBridge: SafBridge

    private val pickFolderLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        uri?.let {
            safBridge.registerUri("project", it.toString())
            webView.post {
                webView.evaluateJavascript(
                    "if (window.__pyreOnSafFolderSelected) window.__pyreOnSafFolderSelected('${it.toString()}')",
                    null
                )
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        webView = WebView(this)
        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true
        webView.settings.setSupportMultipleWindows(false)

        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, url: String): Boolean {
                if (url.startsWith("pyre-saf://")) {
                    when (url) {
                        "pyre-saf://pick-folder" -> {
                            pickFolderLauncher.launch(Intent(Intent.ACTION_OPEN_DOCUMENT_TREE))
                            return true
                        }
                    }
                }
                return false
            }
        }

        safBridge = SafBridge.install(webView, this)

        setContentView(webView)

        val url = if (BuildConfig.DEBUG) {
            "http://localhost:1420"
        } else {
            "file:///android_asset/index.html"
        }
        webView.loadUrl(url)
    }
}
