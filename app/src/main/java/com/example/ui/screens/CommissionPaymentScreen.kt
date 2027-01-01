package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.HarajBankAccounts
import com.example.data.COMMISSION_POINTS_PER_SAR
import com.example.data.HarajAdminConfig
import com.example.ui.components.HarajPriceWithRiyal
import com.example.ui.components.SaudiRiyalIcon
import com.example.ui.theme.HarajBlue
import com.example.ui.theme.HarajBlueDark
import com.example.ui.theme.HarajPriceGreen
import com.example.ui.theme.HarajPriceGreenSoft
import com.example.ui.theme.HarajWhatsApp
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToLong

@Composable
fun CommissionPaymentScreen(
    userDisplayName: String,
    userEmail: String?,
    walletPoints: Long = 0L,
    commissionRate: Double = com.example.data.DEFAULT_COMMISSION_RATE,
    isBusy: Boolean = false,
    isGuest: Boolean = false,
    onRequireAuth: (String) -> Unit = {},
    onPayWithPoints: (amountSar: Long, senderName: String, listingSerial: String, note: String, onCleared: () -> Unit) -> Unit = { _, _, _, _, _ -> },
    onPayWithCard: (amountSar: Long, senderName: String, listingSerial: String, note: String, onCleared: () -> Unit) -> Unit = { _, _, _, _, _ -> },
    onBack: () -> Unit,
    onSubmitTransfer: (senderName: String, amountSar: Long, listingSerial: String, note: String) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val numFormat = remember { NumberFormat.getNumberInstance(Locale.US) }
    val rateLabel = com.example.data.formatCommissionPercent(commissionRate)

    var saleAmountInput by remember { mutableStateOf("") }
    val saleAmount = saleAmountInput.toLongOrNull() ?: 0L
    val commissionAmount = com.example.data.calculateCommissionSar(saleAmount, commissionRate)

    var senderName by remember { mutableStateOf(userDisplayName.takeIf { it != "زائر حراج الأحساء" }.orEmpty()) }
    var transferAmountInput by remember { mutableStateOf("") }
    var listingSerialInput by remember { mutableStateOf("") }
    var noteInput by remember { mutableStateOf("") }
    var submittedSuccess by remember { mutableStateOf(false) }
    var clearanceSuccessMessage by remember { mutableStateOf<String?>(null) }

    fun copyToClipboard(label: String, value: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText(label, value))
        Toast.makeText(context, "تم نسخ $label", Toast.LENGTH_SHORT).show()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(HarajBlue, HarajBlueDark)))
                .statusBarsPadding()
                .padding(horizontal = 6.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("commission_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع", tint = Color.White)
            }
            Icon(Icons.Filled.Calculate, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "سداد الرسوم والعمولة ($rateLabel)",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "حساب العمولة والتحويل البنكي وتأكيد الإيصال",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.88f)
                )
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
        ) {
            // Sharia Verse + Live Commission Calculator
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, HarajPriceGreen.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "حاسبة عمولة حراج الأحساء ($rateLabel)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = HarajPriceGreenSoft,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "قال تعالى: ﴿وَأَوْفُوا بِالْعَهْدِ ۖ إِنَّ الْعَهْدَ كَانَ مَسْئُولًا﴾\nالعمولة $rateLabel من قيمة البيع أمانة في ذمة البائع وتُسدّد خلال 7 أيام من البيع.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF065F46),
                                modifier = Modifier.padding(10.dp)
                            )
                        }

                        OutlinedTextField(
                            value = saleAmountInput,
                            onValueChange = {
                                val cleaned = it.filter { ch -> ch.isDigit() }.take(9)
                                saleAmountInput = cleaned
                                val calc = com.example.data.calculateCommissionSar(
                                    cleaned.toLongOrNull() ?: 0L,
                                    commissionRate
                                )
                                if (calc > 0L) {
                                    transferAmountInput = calc.toString()
                                }
                            },
                            label = { Text("أدخل مبلغ البيع بالريال السعودي") },
                            placeholder = { Text("مثال: 20000") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = HarajPriceGreen,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("commission_page_sale_input")
                        )

                        if (saleAmount > 0L) {
                            val requiredCoins = (commissionAmount * COMMISSION_POINTS_PER_SAR).coerceAtLeast(COMMISSION_POINTS_PER_SAR)
                            val canAffordCoins = !isGuest && walletPoints >= requiredCoins

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(HarajPriceGreenSoft, RoundedCornerShape(12.dp))
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "العمولة المستحقة ($rateLabel):",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color(0xFF065F46)
                                )
                                HarajPriceWithRiyal(
                                    amount = commissionAmount,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = HarajPriceGreen,
                                    badgeSize = 18.dp,
                                    iconSize = 18.dp,
                                    showZeroAsSom = false
                                )
                            }

                            if (clearanceSuccessMessage != null) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color(0xFFDCFCE7),
                                    border = BorderStroke(1.2.dp, HarajPriceGreen),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = HarajPriceGreen)
                                        Text(
                                            text = clearanceSuccessMessage.orEmpty(),
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF065F46)
                                        )
                                    }
                                }
                            }

                            if (commissionAmount > 0L) {
                                Text(
                                    text = "سداد فوري وإصدار براءة ذمة (1 ريال = $COMMISSION_POINTS_PER_SAR عملات ذهبية):",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            when {
                                                isGuest -> onRequireAuth("سجّل دخولك أولاً لسداد العمولة من رصيد العملات الذهبية.")
                                                !canAffordCoins -> Toast.makeText(
                                                    context,
                                                    "رصيدك ($walletPoints عملة) غير كافٍ، المطلوب $requiredCoins عملة ذهبية.",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                                else -> onPayWithPoints(
                                                    commissionAmount,
                                                    senderName.ifBlank { userDisplayName },
                                                    listingSerialInput.trim(),
                                                    noteInput.trim()
                                                ) {
                                                    clearanceSuccessMessage = "براءة ذمة ✅ تم سداد عمولة ${numFormat.format(commissionAmount)} ر.س ($requiredCoins عملة ذهبية 🪙) وتوثيقها في سجلك."
                                                }
                                            }
                                        },
                                        enabled = !isBusy,
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = HarajBlue,
                                            contentColor = Color.White
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(58.dp)
                                            .testTag("commission_pay_points_button")
                                    ) {
                                        if (isBusy) {
                                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                                        } else {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                ) {
                                                    Icon(Icons.Filled.MonetizationOn, contentDescription = null, tint = Color(0xFFF5DC7A), modifier = Modifier.size(14.dp))
                                                    Text(
                                                        text = "سداد بالعملات الذهبية 🪙",
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 1
                                                    )
                                                }
                                                Text(
                                                    text = "${numFormat.format(requiredCoins)} عملة (رصيدك: ${numFormat.format(walletPoints)})",
                                                    fontSize = 9.sp,
                                                    color = Color(0xFFF5DC7A),
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }

                                    Button(
                                        onClick = {
                                            if (isGuest) {
                                                onRequireAuth("سجّل دخولك أولاً لسداد العمولة مباشرة عبر Google Play.")
                                            } else {
                                                onPayWithCard(
                                                    commissionAmount,
                                                    senderName.ifBlank { userDisplayName },
                                                    listingSerialInput.trim(),
                                                    noteInput.trim()
                                                ) {
                                                    clearanceSuccessMessage = "براءة ذمة ✅ تم سداد عمولة ${numFormat.format(commissionAmount)} ر.س عبر Google Play وتوثيقها في سجلك."
                                                }
                                            }
                                        },
                                        enabled = !isBusy,
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color(0xFF0066CC),
                                            contentColor = Color.White
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(58.dp)
                                            .testTag("commission_pay_card_button")
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Icon(Icons.Filled.CreditCard, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                                Text(
                                                    text = "سداد عبر Google Play 💳",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1
                                                )
                                            }
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Text(
                                                    text = numFormat.format(commissionAmount),
                                                    fontSize = 9.sp,
                                                    color = Color.White.copy(alpha = 0.92f),
                                                    maxLines = 1
                                                )
                                                SaudiRiyalIcon(
                                                    tint = Color.White.copy(alpha = 0.92f),
                                                    size = 12.dp
                                                )
                                                Text(
                                                    text = "• براءة ذمة فورية",
                                                    fontSize = 9.sp,
                                                    color = Color.White.copy(alpha = 0.92f),
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Copyable Bank Accounts Card
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.AccountBalance, contentDescription = null, tint = HarajBlue, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "الحسابات البنكية الرسمية للتحويل",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = "قم بتحويل مبلغ العمولة إلى أحد الحسابات التالية ثم أرسل نموذج تأكيد التحويل أدناه:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        HarajBankAccounts.ACCOUNTS.forEachIndexed { index, bank ->
                            if (index > 0) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = bank.bankName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = HarajBlue
                                )
                                Text(
                                    text = "اسم المستفيد: ${bank.accountHolder}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { copyToClipboard("رقم الحساب", bank.accountNumber) },
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) {
                                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("نسخ الحساب", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                                    }
                                    OutlinedButton(
                                        onClick = { copyToClipboard("رقم الآيبان (IBAN)", bank.iban) },
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) {
                                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("نسخ الآيبان", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                                Text(
                                    text = "IBAN: ${bank.iban}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Transfer Confirmation Form
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "تأكيد تحويل العمولة",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        if (submittedSuccess) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = HarajPriceGreenSoft,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = HarajPriceGreen)
                                    Text(
                                        text = "تم إرسال نموذج تأكيد التحويل بنجاح! سيراجعه المشرف ويعتمد العملية من لوحة المدير.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFF065F46),
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }

                        val fieldColors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = HarajBlue,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                        )

                        OutlinedTextField(
                            value = senderName,
                            onValueChange = { senderName = it.take(80) },
                            label = { Text("اسم المحول الكامل") },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth().testTag("transfer_sender_name_input")
                        )

                        OutlinedTextField(
                            value = transferAmountInput,
                            onValueChange = { transferAmountInput = it.filter { ch -> ch.isDigit() }.take(8) },
                            label = { Text("المبلغ المحوّل (ريال)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth().testTag("transfer_amount_input")
                        )

                        OutlinedTextField(
                            value = listingSerialInput,
                            onValueChange = { listingSerialInput = it.take(25) },
                            label = { Text("رقم الإعلان (مثال: 10042)") },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth().testTag("transfer_listing_serial_input")
                        )

                        OutlinedTextField(
                            value = noteInput,
                            onValueChange = { noteInput = it.take(200) },
                            label = { Text("ملاحظة أو اسم البنك المحول منه (اختياري)") },
                            minLines = 2,
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )

                        val canSubmit = senderName.trim().length >= 2 &&
                            (transferAmountInput.toLongOrNull() ?: 0L) > 0L

                        Button(
                            onClick = {
                                val amt = transferAmountInput.toLongOrNull() ?: 0L
                                if (canSubmit) {
                                    onSubmitTransfer(
                                        senderName.trim(),
                                        amt,
                                        listingSerialInput.trim(),
                                        noteInput.trim()
                                    )
                                    submittedSuccess = true
                                    Toast.makeText(context, "تم تسجيل تأكيد تحويل العمولة للمراجعة ✅", Toast.LENGTH_SHORT).show()
                                    noteInput = ""
                                }
                            },
                            enabled = canSubmit,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = HarajBlue,
                                contentColor = Color.White,
                                disabledContainerColor = HarajBlue.copy(alpha = 0.45f),
                                disabledContentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("submit_commission_transfer_button")
                        ) {
                            Icon(Icons.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "إرسال تأكيد تحويل العمولة",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                softWrap = false
                            )
                        }

                        Button(
                            onClick = {
                                val amt = transferAmountInput.toLongOrNull() ?: commissionAmount
                                val message = buildString {
                                    append("السلام عليكم إدارة حراج الأحساء،\n")
                                    append("أرفق لكم إيصال تحويل عمولة التطبيق ($rateLabel):\n")
                                    append("اسم المحول: ${senderName.ifBlank { userDisplayName }}\n")
                                    append("الحساب: ${userEmail.orEmpty()}\n")
                                    append("المبلغ: ${numFormat.format(amt)} ريال\n")
                                    if (listingSerialInput.isNotBlank()) {
                                        append("رقم الإعلان: #${listingSerialInput}\n")
                                    }
                                    if (noteInput.isNotBlank()) {
                                        append("ملاحظة: $noteInput")
                                    }
                                }
                                val waUri = Uri.parse(
                                    "https://wa.me/${HarajAdminConfig.ADMIN_WHATSAPP_NUMBER}?text=${Uri.encode(message)}"
                                )
                                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, waUri)) }
                                    .onFailure {
                                        Toast.makeText(context, "تعذر فتح واتساب على جهازك.", Toast.LENGTH_SHORT).show()
                                    }
                            },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = HarajWhatsApp,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("commission_whatsapp_receipt_button")
                        ) {
                            Icon(Icons.Filled.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "إرسال الإيصال عبر واتساب",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    }
}
