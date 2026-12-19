package com.mugenwatch.app.ui.screens

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.os.Build
import android.webkit.CookieManager
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.mugenwatch.app.ui.MugenWatchViewModel
import com.mugenwatch.app.ui.theme.CerydraTheme

/**
 * Logs into discord.com inside a WebView and captures the user token from
 * localStorage once the login redirects to discord.com/app. Uses the same
 * tricks as echo-discord: custom UA, cleared WebStorage, overridden
 * localStorage.removeItem and stop detection via visited history.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun DiscordLoginScreen(
    vm: MugenWatchViewModel,
    onDone: () -> Unit
) {
    val colors = CerydraTheme.colors
    val status = remember { mutableStateOf("Loading Discord…") }
    val webViewRef = remember { mutableStateOf<WebView?>(null) }
    val tokenAttempt = remember { mutableStateOf(0) }

    fun captureToken(view: WebView, attempt: Int) {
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
            } else if (attempt < 12) {
                status.value = "Mengambil token… ($attempt/12)"
                view.postDelayed({ captureToken(view, attempt + 1) }, 500)
            } else {
                status.value = "Gagal ambil token. Coba 'Paste token manual' di Profile."
            }
        }
    }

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
        Box(modifier = Modifier.fillMaxSize()) {
            AndroidView(
                factory = { ctx ->
                    WebStorage.getInstance().deleteAllData()
                    CookieManager.getInstance().removeAllCookies(null)
                    CookieManager.getInstance().flush()
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.databaseEnabled = true
                        settings.userAgentString =
                            "Mozilla/5.0 (Linux; Android 2; Jeff Bezos) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/66.0.3359.158 Mobile Safari/537.36"
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            settings.isAlgorithmicDarkeningAllowed = true
                        }
                        CookieManager.getInstance().setAcceptCookie(true)
                        CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                        webViewClient = object : WebViewClient() {
                            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                super.onPageStarted(view, url, favicon)
                                // Prevent Discord from wiping the token from localStorage
                                view?.evaluateJavascript(
                                    "try { window.localStorage.removeItem = function(){ return true; }; } catch(e) {}",
                                    null
                                )
                            }

                            override fun doUpdateVisitedHistory(view: WebView?, url: String?, isReload: Boolean) {
                                super.doUpdateVisitedHistory(view, url, isReload)
                                if (url != null && url.startsWith("https://discord.com/app") && view != null) {
                                    status.value = "Mengambil token…"
                                    captureToken(view, 0)
                                }
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                super.onPageFinished(view, url)
                                if (url != null && url.startsWith("https://discord.com/app") && view != null) {
                                    captureToken(view, tokenAttempt.value)
                                }
                            }

                            override fun onReceivedError(view: WebView?, request: WebResourceRequest?, error: WebResourceError?) {
                                if (request?.isForMainFrame == true) {
                                    status.value = "Gagal memuat Discord: ${error?.description ?: "network error"}"
                                }
                            }
                        }
                        webViewRef.value = this
                        loadUrl("https://discord.com/login")
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
            if (status.value.contains("Loading") || status.value.contains("Mengambil")) {
                Column(
                    modifier = Modifier.align(Alignment.Center)
                        .background(Color.Black.copy(alpha = 0.7f), androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator(color = colors.primary)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(status.value, color = Color.White, fontSize = 12.sp)
                }
            } else if (status.value.contains("Gagal")) {
                Column(
                    modifier = Modifier.align(Alignment.Center).background(Color.Black.copy(alpha = 0.75f), androidx.compose.foundation.shape.RoundedCornerShape(12.dp)).padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(status.value, color = Color.White, fontSize = 12.sp)
                    TextButton(onClick = { webViewRef.value?.reload(); status.value = "Loading Discord…" }) {
                        Text("Retry", color = colors.primary, fontWeight = FontWeight.Bold)
                    }
                    TextButton(onClick = onDone) {
                        Text("Kembali", color = colors.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
