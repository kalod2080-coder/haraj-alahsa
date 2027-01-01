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
            .filter { it > 0L }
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

    private fun buildCommissionReply(amountSar: Long, commissionRate: Double = DEFAULT_COMMISSION_RATE): String {
        val commission = calculateCommissionSar(amountSar, commissionRate)
        val rateLabel = formatCommissionPercent(commissionRate)
        val net = (amountSar - commission).coerceAtLeast(0L)
        return buildString {
            appendLine("حساب عمولة حراج الأحساء ($rateLabel):")
            appendLine("• مبلغ البيع: ${numberFormat.format(amountSar)} ر.س")
            appendLine("• العمولة المستحقة ($rateLabel): ${numberFormat.format(commission)} ر.س")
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
                "العمولة: على المشتري أو حسب الاتفاق، ونلتزم بعمولة التطبيق الرسمية."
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
            else -> "تثبيت الإعلان في المقدمة بـ 15 عملة ذهبية 🪙 يمنحه مشاهدات أعلى بين متصفحي الأحساء."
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
        commissionRate: Double = DEFAULT_COMMISSION_RATE,
        onPartial: (String) -> Unit
    ): Result<String> = try {
        val asking = listing.price
        val currentBid = listing.highestBid
        val baseAmount = when {
            currentBid > 0L -> currentBid
            asking > 0L -> asking
            else -> 0L
        }
        val rateLabel = formatCommissionPercent(commissionRate)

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
                val comm = calculateCommissionSar(baseAmount, commissionRate)
                appendLine("• عمولة التطبيق ($rateLabel) عند هذا السعر: ${numberFormat.format(comm)} ر.س.")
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

    private fun stripPercentageValues(text: String): String =
        normalizeDigits(text).replace(Regex("""\d+(?:[.,٫]\d+)?\s*[%٪]"""), " ")

    private fun buildMarketPricesReply(
        normalized: String,
        commissionRate: Double = DEFAULT_COMMISSION_RATE
    ): String {
        val rateLabel = formatCommissionPercent(commissionRate)
        return when {
            listOf("سيار", "كامري", "هايلكس", "شاص", "لاند", "موتر").any { it in normalized } -> buildString {
                appendLine("متوسط أسعار السيارات في سوق حراج الأحساء:")
                appendLine("• سيارات السيدان الاقتصادية (كامري / إلنترا / أكسنت 2020–2023): غالباً بين 45,000 و 88,000 ر.س حسب الممشى والبدي.")
                appendLine("• سيارات البر والدفع الرباعي (هايلكس / شاص / لاندكروزر): تحظى بطلب عالٍ في الأحساء وتتراوح بين 75,000 و 195,000 ر.س حسب الموديل والنظافة.")
                appendLine("• نصيحة التسعير: اذكر الممشى، حالة البدي والمحركات، وسريان الفحص والاستمارة لتجذب المشتري الصامل.")
                append("أرسل لي مبلغ البيع لأحسب لك العمولة ($rateLabel) فوراً!")
            }.trim()

            listOf("عقار", "فيلا", "أرض", "ارض", "شقة", "شقه", "مزرع", "دور", "سكن", "أحياء", "احياء").any { it in normalized } -> buildString {
                appendLine("مؤشر أسعار العقار في أبرز أحياء الأحساء:")
                appendLine("• الهفوف (السلمانية، الخالدية، المزروعية، جنوب الهفوف): تتراوح الفلل والدوبلكسات غالباً بين 850,000 و 1,450,000 ر.س، والأراضي السكنية حسب المخطط وعرض الشارع.")
                appendLine("• المبرز (المحاسن، محاسن أرامكو، الراشدية، اليمامة): طلب نشط على الشقق التمليك (350,000 – 550,000 ر.س) والدبلكسات الحديثة.")
                appendLine("• القرى الشرقية والعيون والعمران والجفر: خيارات ممتازة للمزارع والاستراحات والأراضي الواسعة بأسعار منافسة.")
                append("تستطيع تحديد الحي على الخريطة عند إضافة عرضك لرفع وصول المشترين القريبين!")
            }.trim()

            listOf("تمر", "خلاص", "شيشي", "رطب", "دبس").any { it in normalized } -> buildString {
                appendLine("أسعار التمور ومنتجات النخيل في الأحساء:")
                appendLine("• تمر خلاص الأحساء الفاخر (المكنوز/المبرد): يبدأ الكرتون الفاخر غالباً من 90 إلى 220 ر.س حسب الفرز والوزن والمزرعة.")
                appendLine("• الرطب والدبس الأحسائي الطبيعي: يختلف السعر بحسب الموسم والكمية ونوع التعبئة.")
                append("اكتب «صياغة إعلان تمر خلاص الأحساء» وسأجهز لك إعلاناً جذاباً للنشر!")
            }.trim()

            else -> buildString {
                appendLine("دليل الأسعار وسوق حراج الأحساء:")
                appendLine("• السيارات المستعملة النظيفة في الهفوف والمبرز تلقى سرعة في البيع عند تسعيرها بقيمة السوق الواقعية.")
                appendLine("• العقارات: السلمانية والمحاسن والخالدية من أكثر الأحياء طلباً للسكن، والقرى الشرقية للمزارع والاستراحات.")
                appendLine("• الأجهزة والإلكترونيات: السوم العادل مع ذكر نسبة البطارية والضمان يختصر وقت التفاوض.")
                append("اسألني عن أي قسم (سيارات، عقار، تمور، أجهزة) أو أرسل مبلغاً لحساب عمولة $rateLabel فوراً!")
            }.trim()
        }
    }

    suspend fun sendAssistantMessage(
        history: List<AiChatMessage>,
        userMessage: String,
        commissionRate: Double = DEFAULT_COMMISSION_RATE,
        onPartial: (String) -> Unit
    ): Result<String> = try {
        val trimmed = userMessage.trim()
        val normalized = normalizeDigits(trimmed).lowercase(Locale.ROOT)
        val amount = extractAmountSar(stripPercentageValues(trimmed))
        val rateLabel = formatCommissionPercent(commissionRate)

        val isIslamicSalam = listOf("السلام عليكم", "سلام عليكم", "سلام").any { it in normalized }
        val asksWelcomeOnly = isIslamicSalam || listOf("هلا", "مرحبا", "اهلا", "أهلا", "مساء الخير", "صباح الخير", "حياك").any { it in normalized }
        val asksHowAreYou = listOf("كيف حالك", "شلونك", "شخبارك", "أخبارك", "اخبارك", "علومك", "عساك بخير", "كيفك", "وش اخبارك").any { it in normalized }
        val asksThanks = listOf("شكرا", "شكراً", "مشكور", "يعطيك العافية", "يعطيك العافيه", "الله يعافيك", "جزاك الله خير", "تسلم", "ما قصرت").any { it in normalized }
        val asksCommission = listOf("عمولة", "عموله", "نسبة", "نسبه", "حساب", "احسب", "أحسب", "بعت", "كم عمول", "2.5%", "2.5٪", "5%", "5٪", "%", "٪").any { it in normalized }
        val asksDraft = listOf("صياغة", "صياغه", "اكتب", "أكتب", "صيغ", "نسق", "تسويق", "اعلان جذاب", "إعلان جذاب", "اكتب لي اعلان", "اكتب لي إعلان").any { it in normalized }
        val asksPin = listOf("تثبيت", "مثبت", "مثبّت", "عملة", "عملات", "ذهبية", "نقاط", "محفظة", "محفظه", "شحن", "اشتراك", "باقة", "باقه").any { it in normalized }
        val asksSafety = listOf("نصب", "احتيال", "آمن", "امن", "أمان", "نصائح البيع", "نصائح الشراء", "معاينة", "معاينه", "تحويل", "ضمان", "عربون", "أمان الصفقة").any { it in normalized }
        val asksMarketPrices = listOf("اسعار", "أسعار", "سعر", "كم يسوى", "كم تسوى", "متوسط", "السوق", "أحياء", "احياء", "الهفوف", "المبرز", "العيون", "العمران", "الجفر").any { it in normalized }

        val asksToSell = listOf(
            "عندي ", "لدي ", "ابغى ابيع", "أبغى أبيع", "ابي ابيع", "أبي أبيع",
            "حاب ابيع", "حاب أبيع", "ببيع", "للبيع", "ودي ابيع", "ودي أبيع",
            "بكرة", "بكره", "ناقة", "ناقه", "حاشي", "جوال", "موتر"
        ).any { it in normalized } && !asksMarketPrices && !asksDraft

        val asksAge = listOf("كم عمري", "عمري", "كم عمرك", "عمرك").any { it in normalized }
        val mentionedOtherCity = listOf(
            "الرياض", "جدة", "جده", "الدمام", "الخبر", "الجبيل", "مكة", "مكه",
            "المدينة", "المدينه", "الطائف", "أبها", "ابها", "تبوك", "القصيم", "حائل"
        ).firstOrNull { it in normalized }
        val asksIdentity = listOf("من انت", "مين انت", "وش انت", "وش اسمك", "اسمك", "انت روبوت", "انت بشر", "وش شغلتك", "وش تسوي").any { it in normalized }

        val hasSubstantiveTopic = amount != null || asksCommission || asksDraft || asksPin || asksSafety || asksMarketPrices || asksHowAreYou || asksToSell || asksAge || mentionedOtherCity != null || asksIdentity

        val response = when {
            isIslamicSalam && !hasSubstantiveTopic -> {
                "وعليكم السلام ورحمة الله وبركاته، يا هلا ومسهلا بك في حراج الأحساء! أبشر بسعدك، كيف أقدر أخدمك اليوم؟"
            }
            asksAge -> {
                "العمر كله بطاعة الله! أنا مساعدك الذكي في حراج الأحساء، تخصصي السيارات والعقار والسلع في الهفوف والمبرز والعيون والقرى، وأبشر باللي يخدمك فيها."
            }
            mentionedOtherCity != null && amount == null && !asksDraft && !asksCommission -> {
                "ونعم بأهلنا في $mentionedOtherCity وكل مناطق المملكة! أنا مساعدك المتخصص في سوق حراج الأحساء (الهفوف، المبرز، العيون، العمران، الجفر، والقرى)، وأبشر بأي استفسار عن الأسعار أو صياغة إعلانك أو حساب عمولة $rateLabel."
            }
            asksIdentity -> {
                "أنا مساعد حراج الأحساء الذكي! مهمتي أخدمك في تسعير السلع في الأحساء، صياغة إعلانات احترافية، حساب عمولة $rateLabel بدقة، وتقديم نصائح البيع والشراء الآمن."
            }
            asksHowAreYou && !asksDraft && !asksCommission && amount == null -> {
                val salamPrefix = if (isIslamicSalam) {
                    "وعليكم السلام ورحمة الله وبركاته، يا هلا ومسهلا!\n"
                } else ""
                buildString {
                    append(salamPrefix)
                    appendLine("بخير ونعمة الله يسعدك ويبارك فيك! حياك الله في حراج الأحساء.")
                    appendLine("أبشر بالمساعدة في أي وقت — سواءً في:")
                    appendLine("• معرفة أسعار سوق الأحساء (سيارات، عقار، تمور، أجهزة، مواشي).")
                    appendLine("• حساب عمولة التطبيق ($rateLabel) لأي مبلغ بيع.")
                    appendLine("• صياغة إعلان جذاب يزيد مبيعاتك، أو نصائح البيع الآمن.")
                    append("سمّ وآمر، وش حاب نبدأ فيه؟")
                }.trim()
            }
            amount != null && (asksCommission || normalized.length <= 24 || "ريال" in normalized || "ر.س" in normalized || "سعر" in normalized) -> {
                val prefix = if (isIslamicSalam) "وعليكم السلام ورحمة الله وبركاته، يا هلا ومسهلا بك!\n\n" else ""
                prefix + buildCommissionReply(amount, commissionRate)
            }
            asksToSell -> {
                val category = detectCategoryFromText(trimmed)
                val itemHint = when {
                    listOf("بكرة", "بكره", "ناقة", "ناقه", "حاشي", "إبل", "ابل", "غنم").any { it in normalized } -> "الإبل والمواشي"
                    category == "سيارات" -> "سيارتك"
                    category == "عقارات الأحساء" -> "عقارك"
                    category == "أجهزة" -> "جهازك"
                    else -> "سلعتك"
                }
                buildString {
                    appendLine("يا هلا بك! حراج الأحساء هو أنسب مكان لعرض $itemHint والوصول للصاملين بسرعة بإذن الله.")
                    appendLine("عشان أجهز لك صياغة إعلان احترافية تسرّع البيع، عطني فقط:")
                    appendLine("1. النوع والموديل أو العمر والمواصفات.")
                    appendLine("2. الحالة العامة وهل عليها سوم أو حد معين.")
                    appendLine("3. الحي في الأحساء (الهفوف، المبرز، العيون، العمران، الجفر، القرى).")
                    append("وللنشر الفوري بالصور والفيديو، اضغط على زر (+) بوسط الشريط السفلي لإضافة عرضك الآن!")
                }.trim()
            }
            asksDraft -> {
                val category = detectCategoryFromText(trimmed)
                val district = detectDistrictFromText(trimmed)
                val cleanSubject = trimmed
                    .replace(Regex("صياغة|صياغه|اكتب|أكتب|اعلان|إعلان|جذاب|مميز|وصف|صيغ|لي|عن|في|لبيع|بيع"), " ")
                    .replace(Regex("\\s+"), " ")
                    .trim()
                    .ifBlank { if (category == "عام") "سلعة للبيع" else category }
                val (desc, tip) = buildStructuredDescription(cleanSubject, category, district)
                val prefix = if (isIslamicSalam) "وعليكم السلام ورحمة الله وبركاته، أبشر بسعدك!\n\n" else ""
                buildString {
                    append(prefix)
                    appendLine("صياغة جذابة وجاهزة لإعلانك في حراج الأحساء:")
                    appendLine("━━━━━━━━━━━━")
                    appendLine("العنوان المقترح: $cleanSubject - $district")
                    appendLine()
                    appendLine(desc)
                    appendLine("━━━━━━━━━━━━")
                    append("نصيحة لبيع أسرع: $tip")
                }.trim()
            }
            asksCommission -> {
                val exampleComm = numberFormat.format(calculateCommissionSar(1000L, commissionRate))
                buildString {
                    appendLine("عمولة تطبيق حراج الأحساء هي $rateLabel من قيمة البيع (مثال: كل 1,000 ر.س عليها $exampleComm ر.س).")
                    appendLine("أرسل لي أي مبلغ (مثلاً: 45000 أو 120 ألف) وسأحسب لك العمولة وصافي البائع فوراً.")
                    appendLine()
                    append("قال تعالى: ﴿وَأَوْفُوا بِالْعَهْدِ ۖ إِنَّ الْعَهْدَ كَانَ مَسْئُولًا﴾ [سورة الإسراء: 34]")
                }.trim()
            }
            asksSafety -> {
                buildString {
                    appendLine("نصائح البيع والشراء الآمن في الأحساء:")
                    appendLine("• لا تحوّل أي عربون أو مبلغ مالي قبل المعاينة الفعلية والتحقق من السلعة وهوية البائع.")
                    appendLine("• فضّل اللقاء في مكان عام ومزدحم داخل الهفوف أو المبرز أو حيك.")
                    appendLine("• للسيارات: افحص السيارة في مركز معتمد ونقل الملكية عبر أبشر / تم فقط.")
                    appendLine("• تأكد من توافق الصور والمواصفات وتواصل عبر محادثات التطبيق الموثقة.")
                    append("• في حال الاشتباه بأي إعلان، استخدم زر «الإبلاغ» في صفحة تفاصيل الإعلان.")
                }.trim()
            }
            asksMarketPrices -> {
                val prefix = if (isIslamicSalam) "وعليكم السلام ورحمة الله وبركاته، يا هلا بك!\n\n" else ""
                prefix + buildMarketPricesReply(normalized, commissionRate)
            }
            asksPin -> {
                buildString {
                    appendLine("تثبيت الإعلان والعملات الذهبية للمحفظة 🪙:")
                    appendLine("• تثبيت أي إعلان في مقدمة حراج الأحساء يكلف 15 عملة ذهبية.")
                    appendLine("• باقات شحن العملات الذهبية المتوفرة من صفحة «محفظة العملات الذهبية»:")
                    appendLine("  - 50 عملة ذهبية بـ 15 ريال")
                    appendLine("  - 150 عملة ذهبية بـ 39 ريال")
                    appendLine("  - 500 عملة ذهبية بـ 99 ريال")
                    append("يمكنك التواصل مباشرة عبر واتساب الإدارة لشحن رصيدك فوراً.")
                }.trim()
            }
            asksThanks && !hasSubstantiveTopic -> {
                "العفو يا غالي، الله يعافيك ويبارك لك في بيعك وشرائك! إذا احتجت أي استشارة ثانية أنا بالخدمة دائماً."
            }
            asksWelcomeOnly && trimmed.length <= 36 -> {
                "يا هلا ومسهلا بك في حراج الأحساء! أبشر بسعدك، كيف أقدر أخدمك اليوم؟"
            }
            amount != null -> buildCommissionReply(amount, commissionRate)
            else -> {
                buildString {
                    appendLine("حياك الله ويا هلا بسؤالك! يسعدني أساعدك في أي وقت داخل حراج الأحساء.")
                    appendLine("أنا متخصص في خدمتك بـ:")
                    appendLine("• تسعير وعرض السلع (اكتب مثلاً: عندي سيارة للبيع أو عندي بكرة للبيع).")
                    appendLine("• معرفة أسعار سوق الأحساء وأبرز الأحياء في الهفوف والمبرز والقرى.")
                    appendLine("• حساب عمولة $rateLabel لأي مبلغ فوراً بمجرد كتابة الرقم (مثلاً: 65000).")
                    append("• صياغة إعلان جذاب ونصائح البيع الآمن — وش حاب تستفسر عنه؟")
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
