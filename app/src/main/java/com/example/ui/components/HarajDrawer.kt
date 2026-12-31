package com.example.ui.components

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SettingsBrightness
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.HarajAdminConfig
import com.example.data.UserProfile
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.HarajBlue
import com.example.ui.theme.HarajBlueDark
import com.example.ui.theme.HarajBlueSoft
import com.example.ui.theme.HarajPriceGreen
import com.example.ui.theme.HarajPriceGreenSoft
import com.example.ui.theme.HarajVerifiedBlue
import com.example.ui.theme.HarajWhatsApp
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToLong

@Composable
fun HarajDrawerContent(
    profile: UserProfile?,
    userEmail: String?,
    isGuest: Boolean,
    isAdmin: Boolean,
    isVerifiedMember: Boolean,
    themeMode: AppThemeMode,
    walletPoints: Long,
    onChangeTheme: (AppThemeMode) -> Unit,
    onOpenProfile: () -> Unit,
    onOpenAdminPanel: () -> Unit,
    onAddOfferClick: () -> Unit,
    onOpenWallet: () -> Unit,
    onOpenFavorites: () -> Unit,
    onVerifyAccountToggle: () -> Unit,
    onRequestAuth: (String) -> Unit,
    onSignOutConfirmed: () -> Unit
) {
    val context = LocalContext.current
    var showCommissionDialog by remember { mutableStateOf(false) }
    var showVerificationDialog by remember { mutableStateOf(false) }
    var showSignOutDialog by remember { mutableStateOf(false) }

    val displayName = when {
        isGuest -> "زائر حراج الأحساء"
        !profile?.displayName.isNullOrBlank() -> profile!!.displayName
        else -> "عضو حراج الأحساء"
    }
    val subtitle = when {
        isGuest -> "سجّل دخولك للاستفادة من كامل المزايا"
        !userEmail.isNullOrBlank() -> userEmail
        !profile?.defaultDistrict.isNullOrBlank() -> "الأحساء - ${profile!!.defaultDistrict}"
        else -> "عضو في حراج الأحساء"
    }
    val effectiveVerified = !isGuest && (isVerifiedMember || isAdmin || profile?.verified == true)
    val completionPercent = remember(profile, userEmail, isGuest, effectiveVerified) {
        if (isGuest) 0
        else {
            val base = profile?.copy(verified = effectiveVerified)?.completionPercent() ?: 40
            if (effectiveVerified) maxOf(base, 90) else base
        }
    }

    if (showCommissionDialog) {
        CommissionPaymentDialog(
            userLabel = userEmail?.takeIf { it.isNotBlank() } ?: displayName,
            onDismiss = { showCommissionDialog = false }
        )
    }

    if (showVerificationDialog) {
        VerificationDialog(
            displayName = displayName,
            isGuest = isGuest,
            isVerified = effectiveVerified,
            onDismiss = { showVerificationDialog = false },
            onRequestVerify = {
                showVerificationDialog = false
                if (isGuest) {
                    onRequestAuth("سجّل دخولك أولاً لتوثيق عضويتك أو متجرك في حراج الأحساء.")
                } else {
                    onVerifyAccountToggle()
                    val msg = "السلام عليكم إدارة حراج الأحساء، أرغب في توثيق حسابي ومتجري:\nالاسم: $displayName\nالبريد: ${userEmail.orEmpty()}"
                    val wa = Uri.parse("https://wa.me/${HarajAdminConfig.ADMIN_WHATSAPP_NUMBER}?text=${Uri.encode(msg)}")
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, wa)) }
                        .onFailure {
                            Toast.makeText(context, "تم تفعيل طلب التوثيق وحفظ شارة العضو الموثق!", Toast.LENGTH_SHORT).show()
                        }
                }
            }
        )
    }

    if (showSignOutDialog) {
        AlertDialog(
            onDismissRequest = { showSignOutDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(18.dp),
            title = {
                Text(
                    text = "تسجيل الخروج",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "هل أنت متأكد من رغبتك في تسجيل الخروج من حسابك في حراج الأحساء؟",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSignOutDialog = false
                        onSignOutConfirmed()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("drawer_confirm_sign_out_button")
                ) {
                    Text("خروج", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutDialog = false }) {
                    Text("إلغاء", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }

    ModalDrawerSheet(
        drawerContainerColor = MaterialTheme.colorScheme.surface,
        drawerContentColor = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier
            .width(308.dp)
            .fillMaxHeight()
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
        ) {
            // Top User Card with Completion Bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.linearGradient(listOf(HarajBlue, HarajBlueDark)))
                    .statusBarsPadding()
                    .clickable {
                        if (isGuest) onRequestAuth("سجّل دخولك للوصول إلى ملفك الشخصي ومحفظتك.")
                        else onOpenProfile()
                    }
                    .padding(horizontal = 16.dp, vertical = 18.dp)
                    .testTag("drawer_user_header")
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Person,
                                contentDescription = "الصورة الشخصية",
                                tint = Color.White,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (effectiveVerified) {
                                    Spacer(Modifier.width(5.dp))
                                    Icon(
                                        imageVector = Icons.Filled.Verified,
                                        contentDescription = "حساب موثق",
                                        tint = Color(0xFF60D5FF),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (effectiveVerified) {
                                Spacer(Modifier.height(3.dp))
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = Color.White.copy(alpha = 0.18f)
                                ) {
                                    Text(
                                        text = "عضوية موثّقة ✓",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Profile completion indicator
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "اكتمال الملف الشخصي",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                            Text(
                                text = "$completionPercent%",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                        LinearProgressIndicator(
                            progress = { completionPercent / 100f },
                            color = Color(0xFF4ADE80),
                            trackColor = Color.White.copy(alpha = 0.25f),
                            strokeCap = StrokeCap.Round,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Admin Panel (ONLY for authorized admin emails)
            if (isAdmin) {
                DrawerMenuRow(
                    icon = Icons.Filled.Security,
                    label = "لوحة تحكم المدير 🛡️",
                    iconTint = Color(0xFFD97706),
                    containerColor = Color(0xFFFEF3C7).copy(alpha = 0.45f),
                    testTag = "drawer_admin_panel",
                    onClick = onOpenAdminPanel
                )
                Spacer(Modifier.height(4.dp))
            }

            DrawerMenuRow(
                icon = Icons.Filled.AddCircle,
                label = "أضف عرض +",
                iconTint = HarajBlue,
                testTag = "drawer_add_offer",
                onClick = onAddOfferClick
            )

            DrawerMenuRow(
                icon = Icons.Filled.AccountBalanceWallet,
                label = "المحفظة ونقاط التثبيت",
                iconTint = HarajPriceGreen,
                badgeText = if (isGuest) null else "$walletPoints ن",
                testTag = "drawer_wallet",
                onClick = onOpenWallet
            )

            DrawerMenuRow(
                icon = Icons.Filled.Favorite,
                label = "قائمة المفضلة",
                iconTint = Color(0xFFE11D48),
                testTag = "drawer_favorites",
                onClick = onOpenFavorites
            )

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            )

            DrawerMenuRow(
                icon = Icons.Filled.Calculate,
                label = "سداد الرسوم والعمولة (5%)",
                iconTint = HarajPriceGreen,
                testTag = "drawer_commission",
                onClick = { showCommissionDialog = true }
            )

            DrawerMenuRow(
                icon = Icons.Filled.Verified,
                label = "توثيق العضوية والمتجر",
                iconTint = HarajVerifiedBlue,
                badgeText = if (effectiveVerified) "موثّق" else null,
                testTag = "drawer_verify",
                onClick = { showVerificationDialog = true }
            )

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            )

            // Theme Mode Switcher (Light / Dark / System)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "مظهر التطبيق",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val modes = listOf(
                        Triple(AppThemeMode.LIGHT, "فاتح", Icons.Filled.LightMode),
                        Triple(AppThemeMode.DARK, "داكن", Icons.Filled.DarkMode),
                        Triple(AppThemeMode.SYSTEM, "النظام", Icons.Filled.SettingsBrightness)
                    )
                    modes.forEach { (mode, label, icon) ->
                        val selected = themeMode == mode
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clickable { onChangeTheme(mode) }
                                .testTag("theme_mode_${mode.storageKey}")
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 2.dp)
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = label,
                                    tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = label,
                                    fontSize = 11.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )

            // Sign Out / Sign In row
            if (isGuest) {
                DrawerMenuRow(
                    icon = Icons.Filled.Person,
                    label = "تسجيل الدخول / إنشاء حساب",
                    iconTint = HarajBlue,
                    testTag = "drawer_sign_in",
                    onClick = { onRequestAuth("سجّل دخولك أو أنشئ حساباً جديداً واحصل على 50 نقطة ترحيبية.") }
                )
            } else {
                DrawerMenuRow(
                    icon = Icons.AutoMirrored.Filled.Logout,
                    label = "تسجيل الخروج",
                    iconTint = MaterialTheme.colorScheme.error,
                    labelColor = MaterialTheme.colorScheme.error,
                    testTag = "drawer_sign_out",
                    onClick = { showSignOutDialog = true }
                )
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun DrawerMenuRow(
    icon: ImageVector,
    label: String,
    iconTint: Color,
    labelColor: Color = MaterialTheme.colorScheme.onSurface,
    containerColor: Color = Color.Transparent,
    badgeText: String? = null,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        color = containerColor,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 2.dp)
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = labelColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (badgeText != null) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CommissionPaymentDialog(
    userLabel: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var amountInput by remember { mutableStateOf("") }
    val amount = amountInput.toLongOrNull() ?: 0L
    val commission = (amount * 0.05).roundToLong()
    val numFormat = remember { NumberFormat.getNumberInstance(Locale.US) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Calculate, contentDescription = null, tint = HarajPriceGreen)
                Spacer(Modifier.width(8.dp))
                Text("سداد الرسوم والعمولة (5%)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "عمولة تطبيق حراج الأحساء 5% من قيمة البيع أمانة في ذمة البائع.\nقال تعالى: ﴿وَأَوْفُوا بِالْعَهْدِ ۖ إِنَّ الْعَهْدَ كَانَ مَسْئُولًا﴾",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = amountInput,
                    onValueChange = { amountInput = it.filter { ch -> ch.isDigit() }.take(9) },
                    label = { Text("مبلغ البيع بالريال") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = HarajPriceGreen),
                    modifier = Modifier.fillMaxWidth()
                )
                if (amount > 0L) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = HarajPriceGreenSoft,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("العمولة المستحقة (5%):", style = MaterialTheme.typography.bodyMedium, color = Color(0xFF065F46))
                            Text(
                                text = "${numFormat.format(commission)} ر.س",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = HarajPriceGreen
                            )
                        }
                    }
                }
                Button(
                    onClick = {
                        val msg = "السلام عليكم إدارة حراج الأحساء، أرغب في سداد عمولة التطبيق (5%).\nالحساب: $userLabel\nقيمة البيع: ${numFormat.format(amount)} ر.س\nالعمولة المستحقة: ${numFormat.format(commission)} ر.س"
                        val wa = Uri.parse("https://wa.me/${HarajAdminConfig.ADMIN_WHATSAPP_NUMBER}?text=${Uri.encode(msg)}")
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, wa)) }
                            .onFailure {
                                Toast.makeText(context, "تعذر فتح واتساب على جهازك.", Toast.LENGTH_SHORT).show()
                            }
                    },
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = HarajWhatsApp, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Icon(Icons.Filled.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("تأكيد السداد عبر واتساب", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إغلاق") }
        }
    )
}

@Composable
private fun VerificationDialog(
    displayName: String,
    isGuest: Boolean,
    isVerified: Boolean,
    onDismiss: () -> Unit,
    onRequestVerify: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Verified, contentDescription = null, tint = HarajVerifiedBlue)
                Spacer(Modifier.width(8.dp))
                Text("توثيق العضوية والمتجر", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, HarajVerifiedBlue.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.Verified, contentDescription = null, tint = HarajVerifiedBlue, modifier = Modifier.size(26.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                if (isVerified) {
                                    Spacer(Modifier.width(4.dp))
                                    Icon(Icons.Filled.Verified, contentDescription = null, tint = HarajVerifiedBlue, modifier = Modifier.size(16.dp))
                                }
                            }
                            Text(
                                text = if (isVerified) "عضويتك موثقة وتظهر بالشارة الزرقاء ✓" else "احصل على الشارة الزرقاء ✓ لزيادة ثقة المشترين",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Text(
                    text = "يمنح توثيق العضوية في حراج الأحساء شارة التوثيق الزرقاء بجانب اسمك في الإعلانات والملف الشخصي مما يضاعف موثوقية عروضك.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onRequestVerify,
                colors = ButtonDefaults.buttonColors(containerColor = HarajVerifiedBlue, contentColor = Color.White),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(
                    text = if (isGuest) "تسجيل الدخول أولاً" else if (isVerified) "تواصل مع الإدارة" else "طلب التوثيق الآن",
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إغلاق") }
        }
    )
}
