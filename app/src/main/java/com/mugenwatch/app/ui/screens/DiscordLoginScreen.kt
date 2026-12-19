package com.mugenwatch.app.ui.screens

import android.annotation.SuppressLint
import android.view.View
import android.view.ViewGroup
import android.webkit.JsResult
import android.webkit.WebChromeClient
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.mugenwatch.app.data.ApiConfig
import com.mugenwatch.app.ui.MugenWatchViewModel
import com.mugenwatch.app.ui.theme.CerydraTheme

/**
 * Discord login via WebView, following the proven Kizzy method:
 * - default WebView UA (Samsung UA only on Motorola, whose UA parsing Discord breaks)
 * - detect redirect to /app in shouldOverrideUrlLoading
 * - read token via iframe + alert, captured in onJsAlert
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun DiscordLoginScreen(
    vm: MugenWatchViewModel,
    onDone: () -> Unit
) {
    val colors = CerydraTheme.colors
    val status = remember { mutableStateOf("Membuka Discord…") }
    val rpcToken = remember { mutableStateOf<String?>(null) }
    val showManualFinish = remember { mutableStateOf(false) }

    LaunchedEffect(status.value) {
        if (status.value.contains("Menghubungkan")) {
            delay(20_000)
            if (status.value.contains("Menghubungkan")) {
                status.value = "OAuth cerydra lambat — bisa tekan 'Selesai manual'"
                showManualFinish.value = true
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
                    WebView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        webViewClient = object : WebViewClient() {
                            @Deprecated("Deprecated in Java")
                            override fun shouldOverrideUrlLoading(webView: WebView, url: String): Boolean {
                                if (url.endsWith("/app") || url.startsWith("https://discord.com/app")) {
                                    webView.stopLoading()
                                    status.value = "Mengambil token…"
                                    webView.loadUrl(JS_SNIPPET)
                                    return true
                                }
                                return false
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                super.onPageFinished(view, url)
                                if (url == null || view == null) return
                                if (url.endsWith("/app") || url.startsWith("https://discord.com/app")) {
                                    status.value = "Mengambil token…"
                                    view.loadUrl(JS_SNIPPET)
                                } else if (rpcToken.value != null && url.startsWith(ApiConfig.BASE_URL) && !url.contains("/api/auth/")) {
                                    // OAuth cerydra completed — sync session cookie
                                    val cm = android.webkit.CookieManager.getInstance()
                                    vm.api.cookieJar.syncFromWebView(ApiConfig.BASE_URL, cm.getCookie(ApiConfig.BASE_URL))
                                    vm.refreshUser()
                                    status.value = "Login berhasil"
                                    // clear status before leaving to avoid lingering overlay
                                    status.value = ""
                                    onDone()
                                }
                            }
                        }
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        if (android.os.Build.MANUFACTURER.equals("motorola", ignoreCase = true)) {
                            settings.userAgentString = SAMSUNG_USER_AGENT
                        }
                        webChromeClient = object : WebChromeClient() {
                            override fun onJsAlert(view: WebView, url: String, message: String, result: JsResult): Boolean {
                                val token = message.trim()
                                if (token.length > 50) {
                                    vm.setDiscordToken(token)
                                    vm.setDiscordRpcEnabled(true)
                                    rpcToken.value = token
                                    status.value = "Menghubungkan akun cerydra…"
                                    view.visibility = View.VISIBLE
                                    view.loadUrl("${ApiConfig.BASE_URL}/api/auth/discord")
                                } else {
                                    status.value = "Gagal ambil token. Coba 'Paste token manual' di Profile."
                                }
                                result.confirm()
                                return true
                            }
                        }
                        loadUrl("https://discord.com/login")
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
            if (status.value.contains("Membuka") || status.value.contains("Mengambil") || status.value.contains("Menghubungkan")) {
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
            } else if (status.value.contains("Gagal") || showManualFinish.value) {
                Column(
                    modifier = Modifier.align(Alignment.Center)
                        .background(Color.Black.copy(alpha = 0.75f), androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(status.value, color = Color.White, fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    if (showManualFinish.value) {
                        TextButton(onClick = {
                            val cm = android.webkit.CookieManager.getInstance()
                            vm.api.cookieJar.syncFromWebView(ApiConfig.BASE_URL, cm.getCookie(ApiConfig.BASE_URL))
                            vm.refreshUser()
                            onDone()
                        }) {
                            Text("Selesai manual", color = colors.primary, fontWeight = FontWeight.Bold)
                        }
                    }
                    TextButton(onClick = onDone) {
                        Text("Kembali", color = colors.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

private const val JS_SNIPPET =
    "javascript:(function(){var i=document.createElement('iframe');document.body.appendChild(i);alert(i.contentWindow.localStorage.token.slice(1,-1))})()"

private const val SAMSUNG_USER_AGENT =
    "Mozilla/5.0 (Linux; Android 14; SM-S921U; Build/UP1A.231005.007) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/129.0.0.0 Mobile Safari/537.36"
