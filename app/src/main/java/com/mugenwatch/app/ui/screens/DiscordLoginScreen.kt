package com.mugenwatch.app.ui.screens

import android.annotation.SuppressLint
import android.webkit.CookieManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.mugenwatch.app.ui.MugenWatchViewModel
import com.mugenwatch.app.ui.theme.CerydraTheme

/**
 * Logs into discord.com inside a WebView and captures the user token from
 * localStorage once the login redirects to discord.com/app. This is the
 * PreMiD/echo method required for headless Rich Presence on Android.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun DiscordLoginScreen(
    vm: MugenWatchViewModel,
    onDone: () -> Unit
) {
    val colors = CerydraTheme.colors
    val context = LocalContext.current

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        Row(
            modifier = Modifier.fillMaxWidth().height(56.dp).background(colors.surface).padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onDone) {
                Icon(Icons.Filled.ArrowBack, null, tint = Color.White)
            }
            Text("Login Discord untuk Rich Presence", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
        AndroidView(
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    CookieManager.getInstance().setAcceptCookie(true)
                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                    webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView?, url: String?) {
                            super.onPageFinished(view, url)
                            if (url != null && url.startsWith("https://discord.com/app") && view != null) {
                                view.evaluateJavascript(
                                    """
                                    (function() {
                                      try { return window.localStorage.getItem('token') || ''; }
                                      catch (e) { return ''; }
                                    })()
                                    """.trimIndent()
                                ) { result ->
                                    val token = result?.trim('"').orEmpty()
                                    if (token.length > 60) {
                                        vm.setDiscordToken(token)
                                        vm.setDiscordRpcEnabled(true)
                                        onDone()
                                    }
                                }
                            }
                        }
                    }
                    loadUrl("https://discord.com/login")
                }
            },
            modifier = Modifier.fillMaxSize()
        )
    }
}
