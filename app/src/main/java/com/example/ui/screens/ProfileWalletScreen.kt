package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.HarajConstants
import com.example.data.Listing
import com.example.data.UserProfile
import com.example.data.WalletLog
import com.example.ui.components.HarajListingCard
import com.example.ui.theme.HarajBackground
import com.example.ui.theme.HarajBlue
import com.example.ui.theme.HarajBlueDark
import com.example.ui.theme.HarajBlueSoft
import com.example.ui.theme.HarajDivider
import com.example.ui.theme.HarajPinnedAmber
import com.example.ui.theme.HarajPriceGreen
import com.example.ui.theme.HarajPriceGreenSoft
import com.example.ui.theme.HarajTextPrimary
import com.example.ui.theme.HarajTextSecondary

@Composable
fun ProfileWalletScreen(
    profile: UserProfile?,
    userEmail: String?,
    walletLogs: List<WalletLog>,
    myListings: List<Listing>,
    isBusy: Boolean,
    onTopUpPoints: (Long) -> Unit,
    onListingClick: (Listing) -> Unit,
    onOpenAiAssistant: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val points = profile?.walletPoints ?: 50L
    val displayName = profile?.displayName?.ifBlank { "عضو حراج الأحساء" } ?: "عضو حراج الأحساء"

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(HarajBackground)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(HarajBlue)
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Text(
                text = "حسابي والمحفظة",
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        }

        LazyColumn(
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Account Card
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White,
                    border = BorderStroke(0.8.dp, HarajDivider),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(HarajBlueSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.Person, null, tint = HarajBlue, modifier = Modifier.size(32.dp))
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(displayName, style = MaterialTheme.typography.titleMedium, color = HarajTextPrimary)
                            if (!userEmail.isNullOrBlank()) {
                                Text(userEmail, style = MaterialTheme.typography.bodySmall, color = HarajTextSecondary)
                            }
                            Spacer(Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.LocationOn, null, tint = HarajPriceGreen, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(3.dp))
                                Text(
                                    text = "الأحساء - ${profile?.defaultDistrict ?: "الهفوف"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = HarajTextSecondary
                                )
                            }
                        }
                    }
                }
            }

            // Wallet Balance Card
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Brush.linearGradient(listOf(HarajBlue, HarajBlueDark)))
                        .padding(18.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.AccountBalanceWallet, null, tint = Color.White, modifier = Modifier.size(22.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("محفظة نقاط التثبيت", style = MaterialTheme.typography.titleMedium, color = Color.White)
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color.White.copy(alpha = 0.2f)
                            ) {
                                Text(
                                    text = "التثبيت = 15 ن",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "$points نقطة",
                            style = MaterialTheme.typography.displaySmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "استخدم نقاطك لتثبيت إعلاناتك في مقدمة نتائج حراج الأحساء.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )

                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(15L, 50L, 100L).forEach { pack ->
                                Button(
                                    onClick = { onTopUpPoints(pack) },
                                    enabled = !isBusy,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color.White,
                                        contentColor = HarajBlue
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("topup_${pack}_button")
                                ) {
                                    Icon(Icons.Filled.AddCircle, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("+$pack", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            // AI Assistant & Commission Info Row
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = HarajBlueSoft,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenAiAssistant)
                        .testTag("profile_ai_assistant_card")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.AutoAwesome, null, tint = HarajBlue, modifier = Modifier.size(26.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("مساعد حراج الأحساء الذكي", style = MaterialTheme.typography.titleSmall, color = HarajBlue)
                            Text("استشارة فورية للأسعار وحساب عمولة 5% وصياغة الإعلانات", style = MaterialTheme.typography.bodySmall, color = HarajTextSecondary)
                        }
                    }
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = HarajPriceGreenSoft,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.VerifiedUser, null, tint = HarajPriceGreen, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "نسبة عمولة التطبيق 5% من قيمة البيع أمانة في ذمة البائع وتُصرف لتطوير حراج الأحساء.",
                            style = MaterialTheme.typography.bodySmall,
                            color = HarajTextPrimary
                        )
                    }
                }
            }

            // My Listings
            if (myListings.isNotEmpty()) {
                item {
                    Text(
                        text = "إعلاناتي (${myListings.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = HarajTextPrimary,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                items(myListings.take(4), key = { "my_${it.id}" }) { item ->
                    HarajListingCard(listing = item, onClick = { onListingClick(item) })
                }
            }

            // Wallet History
            if (walletLogs.isNotEmpty()) {
                item {
                    Text(
                        text = "سجل المحفظة",
                        style = MaterialTheme.typography.titleMedium,
                        color = HarajTextPrimary,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                items(walletLogs.take(6), key = { it.id }) { log ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.White,
                        border = BorderStroke(0.6.dp, HarajDivider),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(log.title, style = MaterialTheme.typography.bodyMedium, color = HarajTextPrimary)
                                Text(
                                    text = HarajConstants.formatRelativeTimeArabic(log.createdAt),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = HarajTextSecondary
                                )
                            }
                            Text(
                                text = if (log.delta >= 0) "+${log.delta}" else "${log.delta}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (log.delta >= 0) HarajPriceGreen else HarajPinnedAmber
                            )
                        }
                    }
                }
            }

            // Sign out button
            item {
                Spacer(Modifier.height(6.dp))
                OutlinedButton(
                    onClick = onSignOut,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("تسجيل الخروج", style = MaterialTheme.typography.titleSmall)
                }
            }
        }
    }
}
