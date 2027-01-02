package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.DEFAULT_COMMISSION_RATE
import com.example.data.HarajCompanyInfo
import com.example.data.calculateCommissionSar
import com.example.data.formatCommissionPercent
import com.example.ui.theme.HarajBackground
import com.example.ui.theme.HarajBlue
import com.example.ui.theme.HarajBlueDark
import com.example.ui.theme.HarajDivider
import com.example.ui.theme.HarajPinnedAmber
import com.example.ui.theme.HarajPriceGreen
import com.example.ui.theme.HarajPriceGreenSoft
import com.example.ui.theme.HarajTextPrimary
import com.example.ui.theme.HarajTextSecondary

@Composable
fun TermsPrivacyScreen(
    commissionRate: Double = DEFAULT_COMMISSION_RATE,
    onBack: () -> Unit,
    onAcceptAndBack: (() -> Unit)? = null,
    onOpenDeleteAccountRequest: (() -> Unit)? = null
) {
    BackHandler(onBack = onBack)
    val rateLabel = formatCommissionPercent(commissionRate)
    val exampleComm = calculateCommissionSar(10_000L, commissionRate)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HarajBackground)
            .safeDrawingPadding()
    ) {
        // Royal Navy Haraj Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(HarajBlue, HarajBlueDark)))
                .padding(horizontal = 6.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("terms_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "العودة",
                    tint = Color.White
                )
            }
            Icon(
                imageVector = Icons.Filled.Policy,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "سياسة الخصوصية وشروط الاستخدام",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Text(
                    text = "حراج الأحساء الرسمي • أحكام البيع وحماية البيانات",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.85f),
                    maxLines = 1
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
            // Quranic Pledge Highlight Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = HarajPriceGreenSoft,
                border = BorderStroke(1.dp, HarajPriceGreen.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "﴿ وَأَوْفُوا بِالْعَهْدِ إِنَّ الْعَهْدَ كَانَ مَسْئُولًا ﴾",
                        style = MaterialTheme.typography.titleSmall,
                        color = HarajPriceGreen,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "باستخدامك لتطبيق حراج الأحساء أو إنشاء حساب فيه، فإنك توافق على الالتزام بجميع البنود التالية للحفاظ على بيئة بيع وشراء آمنة وموثوقة لأهالي الأحساء.",
                        style = MaterialTheme.typography.bodySmall,
                        color = HarajTextPrimary,
                        textAlign = TextAlign.Center
                    )
                }
            }

            PolicySectionCard(
                icon = Icons.Filled.Handshake,
                tint = HarajPriceGreen,
                title = "1. تعهد عمولة التطبيق ($rateLabel)",
                bullets = listOf(
                    "عمولة حراج الأحساء هي $rateLabel فقط من قيمة البيع، وتُعد أمانة في ذمة البائع عند إتمام البيع بسبب التطبيق أو الإعلان.",
                    "يُرجى سداد العمولة خلال 7 أيام من تاريخ البيع عبر التحويل البنكي ثم رفع تأكيد التحويل من صفحة «محفظتي والعمولة».",
                    "مثال توضيحي: إذا تم بيع سلعة بقيمة 10,000 ريال تكون العمولة المستحقة $exampleComm ريال فقط.",
                    "يتم استخدام العملات الذهبية لشحن ميزات التثبيت والترويج ولا تُستبدل بالعمولة المستحقة."
                )
            )

            PolicySectionCard(
                icon = Icons.Filled.Gavel,
                tint = HarajBlue,
                title = "2. أحكام البيع والشراء في حراج الأحساء",
                bullets = listOf(
                    "يجب أن تكون معلومات الإعلان والصور والوصف والسعر دقيقة ومطابقة للواقع وخالية من التضليل.",
                    "يلتزم البائع بالإفصاح الكامل عن أي عيوب مؤثرة في السلعة قبل إتمام الصفقة.",
                    "ننصح جميع المشترين بالفحص والمعاينة اليدوية داخل أحياء الأحساء وعدم تحويل أي مبالغ قبل التأكد من هوية البائع واستلام السلعة.",
                    "التطبيق وسيط تقني لعرض الإعلانات فقط ولا يتحمل مسؤولية الخلافات المباشرة بين البائع والمشتري خارج إطار التحقق الإداري."
                )
            )

            PolicySectionCard(
                icon = Icons.Filled.PrivacyTip,
                tint = HarajBlueDark,
                title = "3. سياسة الخصوصية والبيانات التي نجمعها",
                bullets = listOf(
                    "البيانات التي يجمعها التطبيق: نجمع فقط البيانات اللازمة لتشغيل حسابك، وتشمل: الاسم الكامل، رقم الجوال السعودي، البريد الإلكتروني، والحي الافتراضي في الأحساء، بالإضافة إلى محتوى الإعلانات والصور التي تنشرها باختيارك.",
                    "كيفية استخدام البيانات: يُستخدم الاسم ورقم الجوال للتواصل المباشر بين البائع والمشتري داخل الإعلانات (عبر الاتصال الهاتفي أو واتساب أو المحادثات الفورية)، وكذلك لتوثيق العضوية ومكافحة الحسابات الوهمية والدعم الفني.",
                    "حماية البيانات وعدم مشاركتها: تُحفظ جميع البيانات والمحادثات عبر بنية Firebase السحابية المشفّرة مع قواعد وصول مقيّدة، ولا نقوم ببيع أو مشاركة بياناتك الشخصية مع أي جهة تسويقية خارجية."
                )
            )

            PolicySectionCard(
                icon = Icons.Filled.Block,
                tint = HarajPinnedAmber,
                title = "4. الإعلانات والسلع الممنوعة",
                bullets = listOf(
                    "يُمنع نشر الإعلانات الوهمية أو الاحتيالية أو تكرار نفس الإعلان لإزعاج المتصفحين.",
                    "يُمنع عرض أي سلع مخالفة للأنظمة والقوانين المعمول بها في المملكة العربية السعودية أو الآداب العامة.",
                    "يحق لإدارة حراج الأحساء حذف أي إعلان مخالف أو إيقاف الحساب المخالف دون إشعار مسبق."
                )
            )

            PolicySectionCard(
                icon = Icons.Filled.SupportAgent,
                tint = HarajBlue,
                title = "5. حقوق المستخدم وطلب حذف الحساب والدعم الفني",
                bullets = listOf(
                    "حذف الحساب نهائياً في أي وقت: يمكنك مسح حسابك وجميع بياناتك وإعلاناتك وعملاتك الذهبية من خلال صفحة «طلب حذف الحساب» أو من أسفل صفحة «حسابي والمحفظة».",
                    "عند تأكيد الحذف الفوري، يتم حذف ملفك الشخصي من قاعدة البيانات وإزالة جميع إعلاناتك وحذف بيانات المصادقة نهائياً، كما تُعالج طلبات الحذف اليدوية خلال 48 ساعة عمل كحد أقصى.",
                    "الجهة المالكة والمشغلة للتطبيق: ${HarajCompanyInfo.COMPANY_NAME}.",
                    "البريد الإلكتروني الرسمي للدعم الفني وحقوق الخصوصية: ${HarajCompanyInfo.SUPPORT_EMAIL}.",
                    "آخر تحديث لهذه السياسة: 2027."
                )
            )

            if (onOpenDeleteAccountRequest != null) {
                OutlinedButton(
                    onClick = onOpenDeleteAccountRequest,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0xFFFCA5A5)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color(0xFFFEF2F2),
                        contentColor = Color(0xFFB91C1C)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("privacy_open_delete_request_button")
                ) {
                    Icon(Icons.Filled.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("الانتقال إلى صفحة «طلب حذف الحساب»", fontWeight = FontWeight.Bold)
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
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

            Spacer(Modifier.height(8.dp))
        }

        // Bottom CTA Bar
        Surface(
            color = Color.White,
            shadowElevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        if (onAcceptAndBack != null) onAcceptAndBack() else onBack()
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = HarajBlue, contentColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("terms_accept_button")
                ) {
                    Text(
                        text = if (onAcceptAndBack != null) "أوافق وأعود لإنشاء الحساب" else "فهمت وأعود",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun PolicySectionCard(
    icon: ImageVector,
    tint: Color,
    title: String,
    bullets: List<String>
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(0.7.dp, HarajDivider),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = HarajTextPrimary,
                    fontWeight = FontWeight.Bold
                )
            }
            bullets.forEach { bullet ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "•",
                        style = MaterialTheme.typography.bodyMedium,
                        color = tint,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = bullet,
                        style = MaterialTheme.typography.bodySmall,
                        color = HarajTextSecondary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
