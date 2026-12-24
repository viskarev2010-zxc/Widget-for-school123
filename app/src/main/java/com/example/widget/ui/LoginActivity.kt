package com.example.widget.ui

import android.app.Activity
import android.os.Bundle
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.LinearLayout
import android.widget.Toast
import androidx.activity.ComponentActivity
import com.example.widget.sync.DiaryCookieStore

/**
 * WebView для входа через ЕСИА. После входа сохраняет все cookie дневника.
 */
class LoginActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val button = Button(this).apply {
            text = "Я вошёл — сохранить"
        }
        val webView = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            webViewClient = WebViewClient()
            loadUrl(MARKS_URL)
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(
                button,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
            )
            addView(
                webView,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    0,
                    1f
                )
            )
        }
        setContentView(root)

        CookieManager.getInstance().apply {
            setAcceptCookie(true)
            setAcceptThirdPartyCookies(webView, true)
        }

        button.setOnClickListener {
            if (DiaryCookieStore.saveCurrentFromCookieManager(this)) {
                setResult(Activity.RESULT_OK)
                finish()
            } else {
                Toast.makeText(this, "Вход не выполнен: cookie не найдены", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private companion object {
        const val MARKS_URL = "https://edu.gounn.ru/?show=home"
    }
}
