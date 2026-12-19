package com.forbid.hosting

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {
    private val localUrl = "http://127.0.0.1:8080"
    private val handler = Handler(Looper.getMainLooper())
    private var retries = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                    100
                )
            }
        }

        ContextCompat.startForegroundService(this, Intent(this, ForbidHostService::class.java))

        val webView = WebView(this).apply {
            setBackgroundColor(Color.parseColor("#0D0D0D"))
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            webViewClient = object : WebViewClient() {
                override fun onReceivedError(
                    view: WebView?,
                    request: WebResourceRequest?,
                    error: WebResourceError?
                ) {
                    if (request?.isForMainFrame == true && retries < 12) {
                        retries++
                        handler.postDelayed({ view?.loadUrl(localUrl) }, 2000)
                    }
                }
            }
            loadData(
                "<html><body style='background:#0d0d0d;color:#ff2a2a;font-family:sans-serif;display:flex;height:100vh;align-items:center;justify-content:center;flex-direction:column;'>" +
                    "<h1>FORB1D HOSTING</h1><p style='color:#fff;'>Booting local engine...</p></body></html>",
                "text/html",
                "UTF-8"
            )
        }
        setContentView(webView)

        // Wait 4 seconds for Flask to start, then auto-load (retries if still booting)
        handler.postDelayed({ webView.loadUrl(localUrl) }, 4000)
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }
}
