package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.example.BuildConfig
import com.example.data.AppSettings
import com.example.data.HarajAdminConfig
import com.example.ui.theme.HarajBlue
import com.example.ui.theme.HarajBlueSoft
import com.example.ui.theme.HarajTextPrimary
import com.example.ui.theme.HarajTextSecondary

@Composable
fun ForceUpdateDialog(
    settings: AppSettings
) {
    val context = LocalContext.current
    val safeUrl = settings.updateUrl.trim().takeIf { HarajAdminConfig.isSafeHttpUrl(it) }

    AlertDialog(
        onDismissRequest = {},
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false
        ),
        containerColor = Color.White,
        shape = RoundedCornerShape(22.dp),
        icon = {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(HarajBlueSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.SystemUpdate,
                    contentDescription = "تحديث مهم",
                    tint = HarajBlue,
                    modifier = Modifier.size(34.dp)
                )
            }
        },
        title = {
            Text(
                text = "يتوفر تحديث جديد ومهم لحراج الأحساء",
                style = MaterialTheme.typography.titleLarge,
                color = HarajTextPrimary,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = settings.updateMessage.ifBlank {
                        "يرجى تحديث التطبيق إلى أحدث إصدار لمواصلة تصفح الإعلانات والاستمتاع بأحدث المزايا وتحسينات الأداء والأمان."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = HarajTextSecondary,
                    textAlign = TextAlign.Center
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = HarajBlueSoft.copy(alpha = 0.65f)
                ) {
                    Text(
                        text = "إصدارك الحالي: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) • المطلوب: ${settings.minVersionName.ifBlank { "${settings.minVersion}.0" }} (${settings.minVersion})",
                        style = MaterialTheme.typography.labelSmall,
                        color = HarajBlue,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val target = safeUrl ?: "https://play.google.com/store"
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(target)))
                    }
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = HarajBlue),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("force_update_button")
            ) {
                Icon(Icons.Filled.SystemUpdate, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("تحديث الآن", style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    )
}
