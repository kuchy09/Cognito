package com.example.ui.screens

import android.annotation.SuppressLint
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.os.Handler
import android.os.Looper
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun ImmersiveLabWebView(onExit: () -> Unit) {
    BackHandler(onBack = onExit)
    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { context ->
            WebView(context).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.allowFileAccess = true
                settings.allowContentAccess = false
                webViewClient = WebViewClient()
                webChromeClient = WebChromeClient()
                addJavascriptInterface(LabBridge(onExit), "CognitoLab")
                loadUrl("file:///android_asset/lab/index.html")
            }
        }
    )
}

private class LabBridge(private val onExit: () -> Unit) {
    @JavascriptInterface
    fun exit() {
        Handler(Looper.getMainLooper()).post(onExit)
    }
}
