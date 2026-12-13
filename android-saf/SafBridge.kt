package com.apwlabs.pyreide.saf

import android.webkit.JavascriptInterface
import android.webkit.WebView
import com.apwlabs.pyreide.saf.SafProvider

class SafBridge(
    private val webView: WebView,
    private val safProvider: SafProvider
) {

    @JavascriptInterface
    fun pickFolder(): String {
        return "saf://pick-folder"
    }

    @JavascriptInterface
    fun registerUri(key: String, uri: String) {
        safProvider.registerUri(key, android.net.Uri.parse(uri))
    }

    @JavascriptInterface
    fun listDirectory(uri: String): String {
        val entries = safProvider.listDirectory(uri)
        return entries.joinToString("\n") { entry ->
            "${entry["name"]}|${entry["path"]}|${entry["is_dir"]}|${entry["size"]}|${entry["extension"]}"
        }
    }

    @JavascriptInterface
    fun readFile(uri: String): String {
        return safProvider.readFile(uri)
    }

    @JavascriptInterface
    fun writeFile(uri: String, content: String) {
        safProvider.writeFile(uri, content)
    }

    @JavascriptInterface
    fun createFile(uri: String, name: String) {
        safProvider.createFile(uri, name)
    }

    @JavascriptInterface
    fun createDirectory(uri: String, name: String) {
        safProvider.createDirectory(uri, name)
    }

    @JavascriptInterface
    fun deletePath(uri: String) {
        safProvider.deletePath(uri)
    }

    companion object {
        fun install(webView: WebView, context: android.content.Context): SafBridge {
            val resolver = context.contentResolver
            val provider = SafProvider(context, resolver)
            val bridge = SafBridge(webView, provider)
            webView.settings.javaScriptEnabled = true
            webView.addJavascriptInterface(bridge, "pyreSaf")
            return bridge
        }
    }
}
