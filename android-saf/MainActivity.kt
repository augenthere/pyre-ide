package com.apwlabs.pyreide

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.webkit.WebChromeClient
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import com.apwlabs.pyreide.saf.SafBridge

class MainActivity : ComponentActivity() {

    private lateinit var webView: WebView
    private lateinit var safBridge: SafBridge

    private val pickFolderLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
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
        val settings = webView.settings
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.allowFileAccess = true
        settings.allowFileAccessFromFileURLs = true
        settings.allowUniversalAccessFromFileURLs = true
        settings.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
        settings.setSupportZoom(true)
        settings.builtInZoomControls = false
        settings.displayZoomControls = false

        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, url: String): Boolean {
                if (url.startsWith("pyre-saf://")) {
                    when (url) {
                        "pyre-saf://pick-folder" -> {
                            pickFolderLauncher.launch(null)
                            return true
                        }
                    }
                }
                return false
            }
            override fun onReceivedError(view: WebView, request: android.webkit.WebResourceRequest, error: android.webkit.WebResourceError) {
                // Log error but continue
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onConsoleMessage(message: android.webkit.ConsoleMessage): Boolean {
                // Log console messages
                return true
            }
        }

        safBridge = SafBridge.install(webView, this)

        setContentView(webView)

        webView.loadUrl("file:///android_asset/index.html")
    }
}
