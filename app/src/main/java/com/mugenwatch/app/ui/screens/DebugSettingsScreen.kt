package com.mugenwatch.app.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mugenwatch.app.BuildConfig
import com.mugenwatch.app.ui.MugenWatchViewModel
import com.mugenwatch.app.ui.theme.CerydraTheme

@Composable
fun DebugSettingsScreen(
    vm: MugenWatchViewModel,
    onBack: () -> Unit
) {
    val colors = CerydraTheme.colors
    val debug by vm.rpcDebugInfo.collectAsState()
    val rpcStatus by vm.rpcStatus.collectAsState()
    val context = LocalContext.current

    fun copyDebug() {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("mugenwatch-rpc-debug", vm.rpcDebugText()))
        Toast.makeText(context, "Debug info disalin", Toast.LENGTH_SHORT).show()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(colors.background),
        contentPadding = PaddingValues(bottom = 32.dp, start = 16.dp, end = 16.dp, top = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Text("Debug Settings", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp)
            }
            Text(
                "Hanya tampil di build debug. Jangan bagikan token penuh.",
                color = colors.onSurfaceVariant,
                fontSize = 12.sp,
                modifier = Modifier.padding(start = 8.dp)
            )
        }

        item {
            DebugCard("Build") {
                DebugLine("version", "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
                DebugLine("commit", BuildConfig.GIT_COMMIT)
                DebugLine("ciBuild", BuildConfig.CI_BUILD_NUMBER)
                DebugLine("debug", BuildConfig.DEBUG.toString())
            }
        }

        item {
            DebugCard("Akun / Token Discord") {
                DebugLine("hasToken", debug.hasToken.toString())
                DebugLine("tokenTail(6)", debug.tokenTail.ifBlank { "(none)" })
                DebugLine("rpcStatus", rpcStatus ?: "(none)")
                DebugLine("activeSessionTokens", debug.activeSessionTokenCount.toString())
            }
        }

        item {
            DebugCard("Presence terakhir") {
                DebugLine("lastSource", debug.lastActivitySource.ifBlank { "(none)" })
                DebugLine("posterUrl", debug.lastPosterUrl ?: "(none)")
                DebugLine("lastError", debug.lastError ?: "(none)")
                DebugLine("lastNote", debug.lastNote ?: "(none)")
                DebugLine("activeSessionTokens", debug.activeSessionTokenCount.toString())
            }
        }

        item {
            DebugCard("Last activity (jalur nonton)") {
                DebugLine("posterUrl", debug.lastWatchPosterUrl ?: "(none)")
                Text("Sebelum resolve:", color = colors.onSurfaceVariant, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                DebugCode(debug.lastWatchActivityBeforeJson.ifBlank { "(none)" })
                Spacer(modifier = Modifier.height(8.dp))
                Text("Sesudah resolve:", color = colors.onSurfaceVariant, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                DebugCode(debug.lastWatchActivityAfterJson.ifBlank { "(none)" })
            }
        }

        item {
            DebugCard("Last activity (tombol test)") {
                DebugLine("posterUrl", debug.lastTestPosterUrl ?: "(none)")
                Text("Sebelum resolve:", color = colors.onSurfaceVariant, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                DebugCode(debug.lastTestActivityBeforeJson.ifBlank { "(none)" })
                Spacer(modifier = Modifier.height(8.dp))
                Text("Sesudah resolve:", color = colors.onSurfaceVariant, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                DebugCode(debug.lastTestActivityAfterJson.ifBlank { "(none)" })
            }
        }

        item {
            DebugCard("Request terakhir: external-assets") {
                DebugLine("code", debug.externalAssets?.code?.toString() ?: "(none)")
                DebugLine("error", debug.externalAssets?.error ?: "(none)")
                DebugCode(debug.externalAssets?.body?.ifBlank { "(none)" } ?: "(none)")
            }
        }

        item {
            DebugCard("Request terakhir: headless-sessions") {
                DebugLine("code", debug.headlessSessions?.code?.toString() ?: "(none)")
                DebugLine("error", debug.headlessSessions?.error ?: "(none)")
                DebugLine("buttons dikirim", debug.buttonsIncluded.toString())
                DebugLine("buttons di respons", debug.buttonsInResponse.toString())
                DebugCode(debug.headlessSessions?.body?.ifBlank { "(none)" } ?: "(none)")
            }
        }

        item {
            DebugCard("Request terakhir: delete-session") {
                DebugLine("code", debug.deleteSession?.code?.toString() ?: "(none)")
                DebugLine("error", debug.deleteSession?.error ?: "(none)")
                DebugCode(debug.deleteSession?.body?.ifBlank { "(none)" } ?: "(none)")
            }
        }

        item {
            DebugCard("Paksa matikan RPC") {
                DebugLine("ringkasan", debug.forceClearSummary ?: "(belum dijalankan)")
                Text("Per token:", color = colors.onSurfaceVariant, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                DebugCode(debug.forceClearResults.ifBlank { "(none)" })
                Spacer(modifier = Modifier.height(8.dp))
                Text("OAuth revoke (eksperimental):", color = colors.onSurfaceVariant, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                DebugLine("code", debug.oauthRevoke?.code?.toString() ?: "(none)")
                DebugLine("error", debug.oauthRevoke?.error ?: "(none)")
                DebugCode(debug.oauthRevoke?.body?.ifBlank { "(none)" } ?: "(none)")
            }
        }

        item {
            DebugCard("Aksi") {
                DebugAction("Test RPC (poster saat ini)") { vm.testDiscordPresenceWithCurrentPoster() }
                DebugAction("Test RPC (gambar publik)") { vm.testDiscordPresenceWithPublicImage() }
                DebugAction("Test RPC (tanpa gambar)") { vm.testDiscordPresenceNoImage() }
                DebugAction("Clear presence") { vm.clearDiscordPresenceForDebug() }
                DebugAction("Copy debug info", primary = true) { copyDebug() }
            }
        }
    }
}

@Composable
private fun DebugCard(title: String, content: @Composable () -> Unit) {
    val colors = CerydraTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surface, RoundedCornerShape(14.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        content()
    }
}

@Composable
private fun DebugLine(label: String, value: String) {
    val colors = CerydraTheme.colors
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, color = colors.onSurfaceVariant, fontSize = 12.sp, modifier = Modifier.weight(0.45f))
        Text(value, color = Color.White, fontSize = 12.sp, modifier = Modifier.weight(0.55f))
    }
}

@Composable
private fun DebugCode(text: String) {
    val colors = CerydraTheme.colors
    Text(
        text = text,
        color = Color(0xFFD7E3FF),
        fontSize = 10.sp,
        fontFamily = FontFamily.Monospace,
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF0F1420), RoundedCornerShape(8.dp))
            .horizontalScroll(rememberScrollState())
            .padding(10.dp)
    )
}

@Composable
private fun DebugAction(label: String, primary: Boolean = false, onClick: () -> Unit) {
    val colors = CerydraTheme.colors
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (primary) colors.primary else colors.surfaceContainerHighest,
            contentColor = Color.White
        ),
        shape = RoundedCornerShape(10.dp)
    ) {
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}
