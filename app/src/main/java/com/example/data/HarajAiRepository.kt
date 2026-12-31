package com.example.data

import kotlinx.coroutines.CancellationException
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToLong

class HarajAiRepository {

    private val numberFormat = NumberFormat.getNumberInstance(Locale.US)

    private fun normalizeDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            sb.append(
                when (ch) {
                    '٠' -> '0'
                    '١' -> '1'
                    '٢' -> '2'
                    '٣' -> '3'
                    '٤' -> '4'
                    '٥' -> '5'
                    '٦' -> '6'
                    '٧' -> '7'
                    '٨' -> '8'
                    '٩' -> '9'
                    '٬' -> ','
                    '٫' -> '.'
                    else -> ch
                }
            )
        }
        return sb.toString()
    }

    private fun extractAmountSar(rawText: String): Long? {
        val text = normalizeDigits(rawText).lowercase(Locale.ROOT)
        if (text.isBlank()) return null

        val millionRegex = Regex("""(\d+(?:\.\d+)?)\s*(?:مليون|ملايين)""")
        millionRegex.find(text)?.let { match ->
            val value = match.groupValues[1].toDoubleOrNull()
            if (value != null && value > 0.0) {
                return (value * 1_000_000.0).roundToLong()
            }
        }

        val thousandRegex = Regex("""(\d+(?:\.\d+)?)\s*(?:ألف|الف|الاف|آلاف|k)""")
        thousandRegex.find(text)?.let { match ->
            val value = match.groupValues[1].toDoubleOrNull()
            if (value != null && value > 0.0) {
                return (value * 1_000.0).roundToLong()
            }
        }

        val numberRegex = Regex("""\d[\d,]*""")
        val candidates = numberRegex.findAll(text)
            .mapNotNull { it.value.replace(",", "").toLongOrNull() }
            .filter { it > 0L && it != 5L }
            .toList()

        return candidates.maxOrNull()
            ?: numberRegex.find(text)?.value?.replace(",", "")?.toLongOrNull()?.takeIf { it > 0L }
    }

    private fun detectCategoryFromText(text: String): String = when {
        listOf("سيارة", "سياره", "كامري", "لاند", "شاص", "هايلكس", "تويوتا", "نيسان", "فورد", "هيونداي", "كيا", "مرسيدس", "جيب", "سوناتا", "أكسنت", "اكسنت", "موتر").any { it in text } -> "سيارات"
        listOf("عقار", "فيلا", "أرض", "ارض", "شقة", "شقه", "دور", "مزرعة", "مزرعه", "استراحة", "استراحه", "عمارة", "محل", "بيت", "إيجار", "ايجار").any { it in text } -> "عقارات الأحساء"
        listOf("جوال", "آيفون", "ايفون", "سامسونج", "لابتوب", "كمبيوتر", "بلايستيشن", "سوني", "ايباد", "شاشة", "تلفزيون", "جهاز", "كاميرا").any { it in text } -> "أجهزة"
        listOf("غنم", "حاشي", "إبل", "ابل", "خروف", "تيس", "ماعز", "طير", "حمام", "دجاج", "نحل", "مواشي").any { it in text } -> "مواشي"
        listOf("كنب", "مجلس", "غرفة", "طاولة", "سرير", "دولاب", "أثاث", "اثاث", "مطبخ", "مكيف", "ثلاجة", "غسالة").any { it in text } -> "أثاث"
        listOf("تمر", "خلاص", "شيشي", "خوص", "دبس", "رطب", "نوادر", "تراث", "بشت", "عود", "بخور").any { it in text } -> "نوادر الأحساء"
        listOf("خدمة", "خدمه", "صيانة", "نقل", "توصيل", "تنظيف", "تصميم", "تركيب", "تفصيل", "دهان", "سباكة").any { it in text } -> "خدمات"
        else -> "عام"
    }

    private fun detectDistrictFromText(text: String): String =
        HarajConstants.DISTRICTS.firstOrNull { it.name in text }?.name ?: "الهفوف"

    private fun estimatePriceSar(title: String, category: String): Long {
        val t = normalizeDigits(title)
        extractAmountSar(t)?.let { if (it >= 50L) return it }
        return when (category) {
            "سيارات" -> when {
                listOf("لاند", "شاص", "لكزس", "باترول").any { it in t } -> 125_000L
                listOf("كامري", "أكورد", "اكورد", "أفالون", "افالون", "تاهو").any { it in t } -> 78_000L
                else -> 48_000L
            }
            "عقارات الأحساء" -> when {
                listOf("فيلا", "فلة", "فله", "دور", "عمارة").any { it in t } -> 1_150_000L
                listOf("أرض", "ارض", "مخطط").any { it in t } -> 520_000L
                listOf("شقة", "شقه").any { it in t } -> 380_000L
                else -> 650_000L
            }
            "أجهزة" -> when {
                listOf("لابتوب", "ماك", "mac", "كمبيوتر", "بي سي").any { it in t.lowercase(Locale.ROOT) } -> 3_800L
                listOf("آيفون", "ايفون", "برو", "الترا", "ألترا").any { it in t } -> 3_200L
                else -> 1_800L
            }
            "مواشي" -> 1_650L
            "أثاث" -> 2_200L
            "نوادر الأحساء" -> 220L
            "خدمات" -> 0L
            else -> 0L
        }
    }

    private fun buildCommissionReply(amountSar: Long): String {
        val commission = (amountSar * 0.05).roundToLong()
        val net = (amountSar - commission).coerceAtLeast(0L)
        return buildString {
            appendLine("حساب عمولة حراج الأحساء (5%):")
            appendLine("• مبلغ البيع: ${numberFormat.format(amountSar)} ر.س")
            appendLine("• العمولة المستحقة (5%): ${numberFormat.format(commission)} ر.س")
            appendLine("• صافي المبلغ للبائع: ${numberFormat.format(net)} ر.س")
            appendLine()
            appendLine("التسليم خلال 7 أيام من إتمام البيع، وبذمة البائع.")
            appendLine("قال تعالى: ﴿وَأَوْفُوا بِالْعَهْدِ ۖ إِنَّ الْعَهْدَ كَانَ مَسْئُولًا﴾ [سورة الإسراء: 34]")
        }.trim()
    }

    private fun buildStructuredDescription(
        cleanTitle: String,
        category: String,
        district: String
    ): Pair<String, String> {
        val intro = when (category) {
            "سيارات" -> "للبيع في الأحساء ($district): $cleanTitle بحالة ممتازة ونظافة تامة."
            "عقارات الأحساء" -> "عرض عقاري مميز في الأحساء ($district): $cleanTitle بموقع استراتيجي قريب من جميع الخدمات."
            "أجهزة" -> "متوفر للبيع في الأحساء ($district): $cleanTitle استخدام خفيف وبحالة ممتازة."
            "مواشي" -> "للبيع في الأحساء ($district): $cleanTitle بصحة ممتازة وعلف نظيف."
            "أثاث" -> "فرصة في الأحساء ($district): $cleanTitle نظيف وجاهز للاستخدام الفوري."
            "نوادر الأحساء" -> "من نوادر الأحساء الأصيلة ($district): $cleanTitle بجودة عالية ومنتجات موثوقة."
            "خدمات" -> "نقدم لكم في الأحساء ($district): $cleanTitle بدقة عالية وسرعة في الإنجاز وأسعار منافسة."
            else -> "للبيع في الأحساء ($district): $cleanTitle بحالة ممتازة وبسعر مناسب."
        }

        val bullets = when (category) {
            "سيارات" -> listOf(
                "الحالة العامة: نظيفة جداً والفحص متاح للمشتري الجاد.",
                "الأوراق: يرجى توضيح حالة الاستمارة والفحص الدوري عند التواصل.",
                "المعاينة: متاحة في $district بالأحساء في الوقت المناسب."
            )
            "عقارات الأحساء" -> listOf(
                "الموقع: $district — حي مخدوم وقريب من المدارس والأسواق والطرق الرئيسية.",
                "المواصفات: يرجى إرفاق المساحة وعمر العقار وواجهة الشارع عند المعاينة.",
                "التواصل: للاستفسار والوقوف على العقار مباشرة تواصل عبر الواتساب أو الاتصال."
            )
            "أجهزة" -> listOf(
                "الحالة: يعمل بكفاءة كاملة بدون أعطال أو ملاحظات مؤثرة.",
                "الملحقات: يفضّل ذكر الضمان والكرتون والشاحن الأصلي إن وُجدت.",
                "التسليم: يد بيد في $district بالأحساء بعد المعاينة والتجربة."
            )
            "مواشي" -> listOf(
                "المعاينة: متاحة على الطبيعة في $district بالأحساء قبل الاتفاق.",
                "البيع: للصامل والسوم برقم الجوال للجدية.",
                "العمولة: على المشتري أو حسب الاتفاق، ونلتزم بعمولة التطبيق 5%."
            )
            "أثاث" -> listOf(
                "النظافة: خالٍ من الكسور أو العيوب الكبيرة وبحالة مرتبة.",
                "النقل: تحميل ونقل من $district على حساب المشتري أو بالاتفاق.",
                "السوم: البيع سمح للجادين، والتواصل عبر الخاص أو الجوال."
            )
            "نوادر الأحساء" -> listOf(
                "الجودة: فرز وتعبئة بعناية فائقة من خيرات الأحساء.",
                "التوصيل: متوفر داخل $district وجميع أحياء الأحساء والقرى الشرقية.",
                "الطلب: الكمية محدودة — احجز عبر الواتساب أو المحادثة داخل التطبيق."
            )
            "خدمات" -> listOf(
                "التغطية: نخدم $district وجميع أحياء الأحساء (الهفوف، المبرز، العيون، العمران، الجفر، القرى).",
                "الجودة: التزام كامل بالمواعيد وإتقان في العمل بأسعار واضحة.",
                "الحجز: تواصل عبر الاتصال أو الواتساب للحصول على عرض سعر فوري."
            )
            else -> listOf(
                "الحالة: ممتازة والمواصفات كما هو موضح في الصور.",
                "الموقع: $district — الأحساء.",
                "التواصل: للجادين فقط عبر الاتصال أو الواتساب أو المحادثة داخل التطبيق."
            )
        }

        val tip = when (category) {
            "سيارات" -> "صوّر السيارة في ضوء النهار مع توضيح الممشى والبدي لتصل إلى بيع أسرع."
            "عقارات الأحساء" -> "إضافة المساحة وعرض الشارع وموقع الحي على الخريطة يرفع الجدية في السوم."
            "أجهزة" -> "اذكر نسبة البطارية والضمان وسعة التخزين مع صور واضحة للشاشة والجوانب."
            "نوادر الأحساء" -> "توضيح الوزن وسنة الإنتاج وخيار التوصيل داخل الأحساء يضاعف الطلبات."
            "خدمات" -> "أضف أمثلة واضحة لمجال عملك وأوقات الاستجابة لجذب عملاء أكثر من حيك."
            else -> "تثبيت الإعلان في المقدمة بـ 15 نقطة يمنحه مشاهدات أعلى بين متصفحي الأحساء."
        }

        val description = buildString {
            appendLine(intro)
            appendLine()
            appendLine("أبرز التفاصيل:")
            bullets.forEach { appendLine("• $it") }
            appendLine()
            appendLine("الرجاء مراعاة وقت الاتصال، والسوم برقم الجوال للجدية.")
            append("تمت الصياغة عبر حراج الأحساء — ﴿وَأَوْفُوا بِالْعَهْدِ﴾.")
        }.trim()

        return description to tip
    }

    suspend fun generateListingDraft(
        rawTitle: String,
        category: String,
        district: String
    ): Result<AiListingDraft> = try {
        val cleanInput = rawTitle.trim()
        val effectiveCategory = category.ifBlank { "عام" }
        val effectiveDistrict = district.ifBlank { "الهفوف" }

        val polishedTitle = when {
            cleanInput.isBlank() -> when (effectiveCategory) {
                "سيارات" -> "سيارة نظيفة جداً للبيع في $effectiveDistrict"
                "عقارات الأحساء" -> "عرض عقاري مميز في $effectiveDistrict بالأحساء"
                "أجهزة" -> "جهاز نظيف بحالة ممتازة للبيع في $effectiveDistrict"
                "مواشي" -> "مواشي طيبة للبيع في $effectiveDistrict بالأحساء"
                "أثاث" -> "أثاث نظيف شبه جديد للبيع في $effectiveDistrict"
                "نوادر الأحساء" -> "تمر خلاص الأحساء فاخر من مزارع $effectiveDistrict"
                "خدمات" -> "خدمة احترافية سريعة في $effectiveDistrict والأحساء"
                else -> "عرض مميز للبيع في $effectiveDistrict بالأحساء"
            }
            effectiveDistrict in cleanInput -> cleanInput
            else -> "$cleanInput - $effectiveDistrict"
        }

        val (description, tip) = buildStructuredDescription(
            cleanTitle = cleanInput.ifBlank { polishedTitle },
            category = effectiveCategory,
            district = effectiveDistrict
        )

        val suggestedPrice = estimatePriceSar(cleanInput, effectiveCategory)

        Result.success(
            AiListingDraft(
                title = polishedTitle.take(100),
                description = description,
                suggestedPriceSar = suggestedPrice,
                tip = tip
            )
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun streamBidAdvice(
        listing: Listing,
        onPartial: (String) -> Unit
    ): Result<String> = try {
        val asking = listing.price
        val currentBid = listing.highestBid
        val baseAmount = when {
            currentBid > 0L -> currentBid
            asking > 0L -> asking
            else -> 0L
        }

        val advice = buildString {
            appendLine("تحليل سريع لإعلان «${listing.title}» (${listing.district}):")
            if (asking > 0L) {
                val fairLow = ((asking * 0.88) / 10).roundToLong() * 10L
                val fairHigh = ((asking * 0.96) / 10).roundToLong() * 10L
                appendLine("• السعر المطلوب: ${numberFormat.format(asking)} ر.س.")
                appendLine("• نطاق السوم العادل المقترح: بين ${numberFormat.format(fairLow)} و ${numberFormat.format(fairHigh)} ر.س.")
            } else {
                appendLine("• الإعلان على السوم — ابدأ بسوم جاد ومقارب لقيمة السوق في الأحساء.")
            }
            if (currentBid > 0L) {
                appendLine("• أعلى سوم حالي: ${numberFormat.format(currentBid)} ر.س (يفضّل الزيادة بفارق معقول لإثبات الجدية).")
            }
            if (baseAmount > 0L) {
                val comm = (baseAmount * 0.05).roundToLong()
                appendLine("• عمولة التطبيق (5%) عند هذا السعر: ${numberFormat.format(comm)} ر.س.")
            }
            appendLine("• نصيحة المعاينة: تم اللقاء في مكان عام داخل ${listing.district} وعاين السلعة جيداً قبل تحويل المبلغ.")
        }.trim()

        onPartial(advice)
        Result.success(advice)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun sendAssistantMessage(
        history: List<AiChatMessage>,
        userMessage: String,
        onPartial: (String) -> Unit
    ): Result<String> = try {
        val trimmed = userMessage.trim()
        val normalized = normalizeDigits(trimmed).lowercase(Locale.ROOT)
        val amount = extractAmountSar(trimmed)

        val asksCommission = listOf("عمولة", "عموله", "نسبة", "نسبه", "حساب", "احسب", "أحسب", "بعت", "كم عمول", "5%").any { it in normalized }
        val asksDraft = listOf("صياغة", "صياغه", "اكتب", "أكتب", "اعلان", "إعلان", "وصف", "صيغ", "نسق", "تسويق").any { it in normalized }
        val asksPin = listOf("تثبيت", "مثبت", "مثبّت", "نقاط", "محفظة", "محفظه", "شحن").any { it in normalized }
        val asksSafety = listOf("نصب", "احتيال", "آمن", "امن", "أمان", "معاينة", "تحويل", "ضمان").any { it in normalized }
        val asksGreeting = listOf("سلام", "هلا", "مرحبا", "اهلا", "أهلا", "مساء", "صباح").any { it in normalized }

        val response = when {
            amount != null && (asksCommission || normalized.length <= 24 || "ريال" in normalized || "ر.س" in normalized || "سعر" in normalized) -> {
                buildCommissionReply(amount)
            }
            asksDraft -> {
                val category = detectCategoryFromText(trimmed)
                val district = detectDistrictFromText(trimmed)
                val cleanSubject = trimmed
                    .replace(Regex("صياغة|صياغه|اكتب|أكتب|اعلان|إعلان|وصف|صيغ|لي|عن|في"), " ")
                    .replace(Regex("\\s+"), " ")
                    .trim()
                    .ifBlank { if (category == "عام") "سلعة للبيع" else category }
                val (desc, tip) = buildStructuredDescription(cleanSubject, category, district)
                buildString {
                    appendLine("صياغة جاهزة لإعلانك في حراج الأحساء:")
                    appendLine("━━━━━━━━━━━━")
                    appendLine("العنوان المقترح: $cleanSubject - $district")
                    appendLine()
                    appendLine(desc)
                    appendLine("━━━━━━━━━━━━")
                    append("نصيحة: $tip")
                }.trim()
            }
            asksCommission -> {
                buildString {
                    appendLine("عمولة تطبيق حراج الأحساء هي 5% من قيمة البيع (مثال: كل 1,000 ر.س عليها 50 ر.س).")
                    appendLine("أرسل لي أي مبلغ (مثلاً: 45000 أو 120 ألف) وسأحسب لك العمولة وصافي البائع فوراً.")
                    appendLine()
                    append("قال تعالى: ﴿وَأَوْفُوا بِالْعَهْدِ ۖ إِنَّ الْعَهْدَ كَانَ مَسْئُولًا﴾ [سورة الإسراء: 34]")
                }.trim()
            }
            asksPin -> {
                buildString {
                    appendLine("تثبيت الإعلان ونقاط المحفظة:")
                    appendLine("• تثبيت أي إعلان في مقدمة حراج الأحساء يكلف 15 نقطة.")
                    appendLine("• باقات شحن النقاط المتوفرة من صفحة «حسابي والمحفظة»:")
                    appendLine("  - 50 نقطة بـ 15 ريال")
                    appendLine("  - 150 نقطة بـ 39 ريال")
                    appendLine("  - 500 نقطة بـ 99 ريال")
                    append("يمكنك التواصل مباشرة عبر واتساب الإدارة لشحن رصيدك فوراً.")
                }.trim()
            }
            asksSafety -> {
                buildString {
                    appendLine("نصائح البيع والشراء الآمن في الأحساء:")
                    appendLine("• لا تحوّل أي عربون قبل المعاينة الفعلية والتحقق من السلعة وهوية البائع.")
                    appendLine("• فضّل اللقاء في مكان عام ومزدحم داخل الهفوف أو المبرز أو حيك.")
                    appendLine("• للسيارات: افحص السيارة في مركز معتمد ونقل الملكية عبر أبشر/تم فقط.")
                    append("• في حال الاشتباه بأي إعلان، استخدم زر «الإبلاغ» في صفحة تفاصيل الإعلان.")
                }.trim()
            }
            asksGreeting && trimmed.length <= 28 -> {
                buildString {
                    appendLine("يا هلا وسهلا بك في مساعد حراج الأحساء الذكي!")
                    appendLine("أقدر أساعدك فوراً وبدون انتظار في:")
                    appendLine("• حساب عمولة 5% وصافي البائع لأي مبلغ (اكتب مثلاً: 65000).")
                    appendLine("• صياغة إعلان احترافي وجاهز للنشر (اكتب مثلاً: صياغة إعلان كامري 2022 الهفوف).")
                    append("• نصائح السوم والتثبيت والبيع الآمن في أحياء الأحساء.")
                }.trim()
            }
            amount != null -> buildCommissionReply(amount)
            else -> {
                buildString {
                    appendLine("جاهز لخدمتك في حراج الأحساء!")
                    appendLine("• لحساب العمولة (5%): أرسل المبلغ مباشرة مثل «35000» أو «120 ألف».")
                    appendLine("• لصياغة إعلان احترافي: اكتب «صياغة إعلان» مع اسم السلعة والحي.")
                    append("• لمعرفة باقات التثبيت أو أمان البيع: اسألني عنها مباشرة وسأفيدك فوراً.")
                }.trim()
            }
        }

        onPartial(response)
        Result.success(response)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}
