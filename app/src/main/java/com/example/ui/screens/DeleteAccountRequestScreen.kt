package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.toArabicErrorMessage
import com.example.data.HarajCompanyInfo
import com.example.ui.theme.HarajBackground
import com.example.ui.theme.HarajBlue
import com.example.ui.theme.HarajBlueDark
import com.example.ui.theme.HarajDivider
import com.example.ui.theme.HarajPriceGreen
import com.example.ui.theme.HarajPriceGreenSoft
import com.example.ui.theme.HarajTextPrimary
import com.example.ui.theme.HarajTextSecondary
import kotlinx.coroutines.launch

@Composable
fun DeleteAccountRequestScreen(
    isGuest: Boolean,
    initialEmail: String = "",
    initialContact: String = "",
    isBusy: Boolean = false,
    onBack: () -> Unit,
    onSubmitRequest: suspend (email: String, contactInfo: String, reason: String) -> Result<String> = { _, _, _ ->
        Result.failure(IllegalStateException("يرجى إرسال الطلب عبر البريد الإلكتروني للدعم الفني."))
    },
    onDeleteAccountNow: (() -> Unit)? = null
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var accountEmail by remember(initialEmail) { mutableStateOf(initialEmail) }
    var contactInfo by remember(initialContact) { mutableStateOf(initialContact) }
    var reason by remember { mutableStateOf("") }
    var confirmed by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }
    var submittedRefId by remember { mutableStateOf<String?>(null) }
    var showImmediateDeleteDialog by remember { mutableStateOf(false) }

    val openDeletionEmail: (String, String, String) -> Unit = { mail, contact, reqReason ->
        val subject = Uri.encode("طلب حذف الحساب والبيانات - حراج الأحساء")
        val body = Uri.encode(
            buildString {
                appendLine("مرحباً فريق الدعم الفني في ${HarajCompanyInfo.COMPANY_NAME}،")
                appendLine()
                appendLine("أرغب في حذف حسابي وجميع بياناتي المرتبطة في تطبيق حراج الأحساء نهائياً.")
                appendLine("البريد الإلكتروني للحساب: $mail")
                if (contact.isNotBlank()) appendLine("بيانات التواصل / الجوال: $contact")
                if (reqReason.isNotBlank()) appendLine("سبب الطلب: $reqReason")
            }
        )
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${HarajCompanyInfo.SUPPORT_EMAIL}?subject=$subject&body=$body"))
        runCatching { context.startActivity(intent) }
            .onFailure {
                Toast.makeText(
                    context,
                    "يرجى مراسلتنا على البريد: ${HarajCompanyInfo.SUPPORT_EMAIL}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }

    if (showImmediateDeleteDialog && onDeleteAccountNow != null) {
        AlertDialog(
            onDismissRequest = { showImmediateDeleteDialog = false },
            containerColor = Color.White,
            shape = RoundedCornerShape(18.dp),
            title = {
                Text(
                    text = "تأكيد حذف الحساب نهائياً",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFB91C1C)
                )
            },
            text = {
                Text(
                    text = "هل أنت متأكد من حذف حسابك نهائياً؟ سيتم مسح جميع بياناتك وعملاتك الذهبية وإعلاناتك من حراج الأحساء ولا يمكن التراجع عن هذا الإجراء.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = HarajTextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showImmediateDeleteDialog = false
                        onDeleteAccountNow()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFB91C1C),
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("confirm_immediate_delete_button")
                ) {
                    Text("نعم، احذف نهائياً", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showImmediateDeleteDialog = false }) {
                    Text("إلغاء", color = HarajTextSecondary)
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HarajBackground)
            .safeDrawingPadding()
    ) {
        // Royal Navy Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(HarajBlue, HarajBlueDark)))
                .padding(horizontal = 6.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("delete_request_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "العودة",
                    tint = Color.White
                )
            }
            Icon(
                imageVector = Icons.Filled.DeleteForever,
                contentDescription = null,
                tint = Color(0xFFFCA5A5),
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "طلب حذف الحساب",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "متوافق مع سياسات خصوصية بيانات Google Play",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.85f)
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Warning / Data Deleted Summary Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFFFEF2F2),
                border = BorderStroke(1.dp, Color(0xFFFCA5A5)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Warning,
                            contentDescription = null,
                            tint = Color(0xFFB91C1C),
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "ما البيانات التي سيتم حذفها؟",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF991B1B)
                        )
                    }
                    Text(
                        text = "• بيانات الملف الشخصي (الاسم، البريد الإلكتروني، رقم الجوال، الحي).\n" +
                            "• جميع الإعلانات النشطة والسابقة والصور المرفقة.\n" +
                            "• المفضلة والإشعارات ورصيد العملات الذهبية داخل المحفظة.\n" +
                            "• تتم معالجة الطلبات اليدوية خلال 48 ساعة عمل كحد أقصى من قِبل ${HarajCompanyInfo.COMPANY_NAME}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF7F1D1D),
                        lineHeight = 19.sp
                    )
                }
            }

            // Immediate In-App Delete option for signed-in users
            if (!isGuest && onDeleteAccountNow != null) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, Color(0xFFFCA5A5)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "خيار 1: الحذف الفوري والمباشر لحسابك",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = HarajTextPrimary
                        )
                        Text(
                            text = "يمكنك مسح حسابك وجميع بياناتك وإعلاناتك فوراً دون انتظار مراجعة الدعم الفني.",
                            style = MaterialTheme.typography.bodySmall,
                            color = HarajTextSecondary
                        )
                        Button(
                            onClick = { showImmediateDeleteDialog = true },
                            enabled = !isBusy && !isSubmitting,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFB91C1C),
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("immediate_delete_account_button")
                        ) {
                            Icon(Icons.Filled.DeleteForever, contentDescription = null, modifier = Modifier.size(19.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("حذف حسابي نهائياً الآن", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Request Submission Form
            if (submittedRefId != null) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = HarajPriceGreenSoft,
                    border = BorderStroke(1.dp, HarajPriceGreen.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = HarajPriceGreen,
                            modifier = Modifier.size(40.dp)
                        )
                        Text(
                            text = "تم استلام طلب حذف الحساب بنجاح ✓",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = HarajPriceGreen,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "رقم المرجع: ${submittedRefId.orEmpty()}\nسيتم التحقق من الطلب وحذف حسابك وجميع بياناتك خلال 48 ساعة عمل، وإرسال إشعار تأكيد إلى بريدك الإلكتروني.",
                            style = MaterialTheme.typography.bodySmall,
                            color = HarajTextPrimary,
                            textAlign = TextAlign.Center,
                            lineHeight = 19.sp
                        )
                        OutlinedButton(
                            onClick = { openDeletionEmail(accountEmail.trim(), contactInfo.trim(), reason.trim()) },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, HarajPriceGreen)
                        ) {
                            Icon(Icons.Filled.Email, contentDescription = null, tint = HarajPriceGreen, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("إرسال نسخة إضافية للدعم الفني", color = HarajPriceGreen, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White,
                    border = BorderStroke(0.8.dp, HarajDivider),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (isGuest) "نموذج إرسال طلب حذف الحساب والبيانات" else "خيار 2: إرسال طلب حذف حساب للدعم الفني",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = HarajTextPrimary
                        )

                        val fieldColors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = HarajBlue,
                            unfocusedBorderColor = HarajDivider
                        )

                        OutlinedTextField(
                            value = accountEmail,
                            onValueChange = {
                                accountEmail = it.take(160)
                                validationError = null
                            },
                            label = { Text("البريد الإلكتروني المرتبط بالحساب *") },
                            placeholder = { Text("example@gmail.com") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("delete_req_email_input")
                        )

                        OutlinedTextField(
                            value = contactInfo,
                            onValueChange = { contactInfo = it.take(120) },
                            label = { Text("الاسم أو رقم الجوال (اختياري)") },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("delete_req_contact_input")
                        )

                        OutlinedTextField(
                            value = reason,
                            onValueChange = { reason = it.take(500) },
                            label = { Text("سبب طلب الحذف (اختياري)") },
                            minLines = 3,
                            maxLines = 5,
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("delete_req_reason_input")
                        )

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = HarajBackground,
                            border = BorderStroke(0.7.dp, if (confirmed) HarajBlue else HarajDivider),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    confirmed = !confirmed
                                    if (confirmed) validationError = null
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = confirmed,
                                    onCheckedChange = {
                                        confirmed = it
                                        if (it) validationError = null
                                    },
                                    colors = CheckboxDefaults.colors(checkedColor = HarajBlue),
                                    modifier = Modifier.testTag("delete_req_confirm_checkbox")
                                )
                                Text(
                                    text = "أقر برغبتي في حذف حسابي وجميع بياناتي نهائياً دون إمكانية الاسترجاع.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = HarajTextPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        if (validationError != null) {
                            Text(
                                text = validationError.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFB91C1C),
                                fontWeight = FontWeight.Medium
                            )
                        }

                        Button(
                            onClick = {
                                val cleanEmail = accountEmail.trim()
                                when {
                                    !cleanEmail.contains("@") || cleanEmail.length < 5 -> {
                                        validationError = "يرجى إدخال بريد إلكتروني صحيح مرتبط بالحساب."
                                    }
                                    !confirmed -> {
                                        validationError = "يرجى تحديد مربع الإقرار قبل إرسال الطلب."
                                    }
                                    isGuest -> {
                                        openDeletionEmail(cleanEmail, contactInfo.trim(), reason.trim())
                                        submittedRefId = "EMAIL-${System.currentTimeMillis().toString().takeLast(6)}"
                                    }
                                    else -> {
                                        scope.launch {
                                            isSubmitting = true
                                            onSubmitRequest(cleanEmail, contactInfo.trim(), reason.trim())
                                                .onSuccess { refId ->
                                                    submittedRefId = refId
                                                    Toast.makeText(context, "تم إرسال طلب حذف الحساب بنجاح ✓", Toast.LENGTH_LONG).show()
                                                }
                                                .onFailure { err ->
                                                    validationError = toArabicErrorMessage(
                                                        err,
                                                        "تعذر حفظ الطلب حالياً، يمكنك الإرسال عبر البريد الإلكتروني للدعم."
                                                    )
                                                }
                                            isSubmitting = false
                                        }
                                    }
                                }
                            },
                            enabled = !isSubmitting && !isBusy,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = HarajBlue,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("submit_delete_request_button")
                        ) {
                            if (isSubmitting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text(
                                    text = if (isGuest) "إرسال طلب حذف الحساب عبر البريد" else "إرسال طلب حذف الحساب",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = { openDeletionEmail(accountEmail.trim().ifBlank { "غير محدد" }, contactInfo.trim(), reason.trim()) },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, HarajBlue),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("delete_req_email_support_button")
                        ) {
                            Icon(Icons.Filled.Email, contentDescription = null, tint = HarajBlue, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "مراسلة الدعم: ${HarajCompanyInfo.SUPPORT_EMAIL}",
                                fontSize = 12.sp,
                                color = HarajBlue,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Company Footer
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = HarajCompanyInfo.COPYRIGHT_TEXT,
                    style = MaterialTheme.typography.labelSmall,
                    color = HarajTextSecondary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = HarajCompanyInfo.SUPPORT_EMAIL,
                    style = MaterialTheme.typography.labelSmall,
                    color = HarajBlue,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
