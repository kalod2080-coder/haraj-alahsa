package com.example.data

import androidx.annotation.Keep
import com.example.R
import com.example.core.SubscriptionTier
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

const val PIN_COST_POINTS = 15L
const val PIN_PRICE_SAR = 5
const val BANNER_COST_POINTS = 200L
const val BANNER_PRICE_SAR = 59
const val COMMISSION_POINTS_PER_SAR = 3L
const val DEFAULT_COMMISSION_RATE = 2.5
const val COMMISSION_PERCENT = 2.5

fun formatCommissionPercent(rate: Double): String {
    val clamped = rate.coerceIn(0.0, 50.0)
    val roundedInt = clamped.toLong()
    return if (kotlin.math.abs(clamped - roundedInt.toDouble()) < 0.001) {
        "$roundedInt%"
    } else {
        val text = String.format(Locale.US, "%.2f", clamped)
            .trimEnd('0')
            .trimEnd('.')
        "$text%"
    }
}

fun calculateCommissionSar(amountSar: Long, rate: Double = DEFAULT_COMMISSION_RATE): Long {
    if (amountSar <= 0L || rate <= 0.0) return 0L
    return kotlin.math.round(amountSar.toDouble() * (rate.coerceIn(0.0, 50.0) / 100.0)).toLong()
}

object PlayProductIds {
    const val VIP_SILVER = "haraj_vip_silver"
    const val VIP_GOLD = "haraj_vip_gold"
    const val VIP_SHOWROOM = "haraj_vip_showroom"
    const val PIN_AD = "haraj_pin_ad"
    const val BANNER_AD = "haraj_banner_ad"
    const val COMMISSION_PAYMENT = "haraj_commission_payment"
}

data class WalletPackage(
    val points: Long,
    val priceSar: Int,
    val label: String,
    val badge: String? = null,
    val productId: String = "haraj_coins_$points"
)

object HarajAdminConfig {
    const val ADMIN_WHATSAPP_NUMBER = "966509384303"

    val WALLET_PACKAGES = listOf(
        WalletPackage(points = 50L, priceSar = 15, label = "باقة البداية", productId = "haraj_coins_50"),
        WalletPackage(points = 150L, priceSar = 39, label = "الباقة الاقتصادية", badge = "توفير 26%", productId = "haraj_coins_150"),
        WalletPackage(points = 500L, priceSar = 99, label = "الباقة الذهبية", badge = "أفضل قيمة", productId = "haraj_coins_500"),
        WalletPackage(points = 1200L, priceSar = 199, label = "باقة التجار المميزة", badge = "مميز", productId = "haraj_coins_1200"),
        WalletPackage(points = 3000L, priceSar = 399, label = "باقة المعارض الكبرى", badge = "VIP", productId = "haraj_coins_3000")
    )

    val ADMIN_EMAILS = setOf(
        "kalod2080@gmail.com",
        "a05093843030509@gmail.com",
        "qwert.199432@gmail.com"
    )

    fun isAdminEmail(email: String?): Boolean {
        val normalized = email?.trim()?.lowercase(Locale.ROOT) ?: return false
        return normalized in ADMIN_EMAILS
    }

    fun isSafeHttpUrl(raw: String): Boolean {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return false
        return trimmed.startsWith("https://", ignoreCase = true) ||
            trimmed.startsWith("http://", ignoreCase = true)
    }
}

data class AhsaDistrict(
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val mapX: Float,
    val mapY: Float,
    val subtitle: String
)

object HarajConstants {
    val CATEGORIES = listOf(
        "الكل",
        "سيارات",
        "عقارات",
        "أجهزة وإلكترونيات",
        "أثاث ومفروشات",
        "مواشي وطيور وحيوانات",
        "تمر الأحساء ومنتجات زراعية",
        "مستلزمات شخصية",
        "معدات ثقيلة",
        "وظائف وخدمات",
        "أطعمة ومشروبات",
        "أخرى"
    )

    val PUBLISH_CATEGORIES = CATEGORIES.filter { it != "الكل" }

    val EASTERN_CITIES = listOf(
        AhsaDistrict("الدمام", 26.4207, 50.0888, 0.72f, 0.08f, "مدن الشرقية الرئيسية"),
        AhsaDistrict("الخبر", 26.2172, 50.1971, 0.80f, 0.14f, "مدن الشرقية الرئيسية"),
        AhsaDistrict("الظهران", 26.2361, 50.0393, 0.75f, 0.12f, "مدن الشرقية الرئيسية"),
        AhsaDistrict("القطيف", 26.5196, 50.0115, 0.68f, 0.05f, "مدن الشرقية الرئيسية"),
        AhsaDistrict("بقيق", 25.9344, 49.6694, 0.56f, 0.18f, "مدن الشرقية الرئيسية")
    )

    val AHSA_DISTRICTS = listOf(
        AhsaDistrict("الهفوف", 25.3800, 49.5888, 0.44f, 0.54f, "وسط الأحساء التاريخي والجامعي"),
        AhsaDistrict("المبرز", 25.4211, 49.5819, 0.42f, 0.34f, "شمال المدينة والمحاسن"),
        AhsaDistrict("محاسن", 25.4170, 49.5660, 0.40f, 0.32f, "أحياء المبرز"),
        AhsaDistrict("السلمانية", 25.3590, 49.5890, 0.44f, 0.60f, "أحياء الهفوف"),
        AhsaDistrict("الخالدية", 25.3670, 49.5750, 0.42f, 0.57f, "أحياء الهفوف"),
        AhsaDistrict("المزروع", 25.3740, 49.5710, 0.41f, 0.55f, "أحياء الهفوف"),
        AhsaDistrict("الرقيقة", 25.3710, 49.5980, 0.46f, 0.56f, "أحياء الهفوف"),
        AhsaDistrict("الصالحية", 25.3840, 49.5910, 0.45f, 0.52f, "أحياء الهفوف"),
        AhsaDistrict("النزهة", 25.4250, 49.5720, 0.41f, 0.33f, "أحياء المبرز"),
        AhsaDistrict("الشهابية", 25.3620, 49.5820, 0.43f, 0.58f, "أحياء الهفوف"),
        AhsaDistrict("المعلمين", 25.3580, 49.5780, 0.42f, 0.61f, "أحياء الهفوف"),
        AhsaDistrict("الروضة", 25.3780, 49.5820, 0.43f, 0.54f, "أحياء الهفوف"),
        AhsaDistrict("البصيرة", 25.4090, 49.5920, 0.45f, 0.38f, "أحياء المبرز"),
        AhsaDistrict("القادسية", 25.4280, 49.5690, 0.40f, 0.31f, "أحياء المبرز"),
        AhsaDistrict("الفيصلية", 25.3750, 49.5950, 0.46f, 0.54f, "أحياء الهفوف"),
        AhsaDistrict("الفتح", 25.4300, 49.5790, 0.42f, 0.30f, "أحياء المبرز"),
        AhsaDistrict("اليرموك", 25.4330, 49.5740, 0.41f, 0.29f, "أحياء المبرز"),
        AhsaDistrict("الورود", 25.3640, 49.5690, 0.40f, 0.58f, "أحياء الهفوف"),
        AhsaDistrict("الراشدية", 25.4150, 49.5980, 0.46f, 0.36f, "أحياء المبرز"),
        AhsaDistrict("عين موسى", 25.4030, 49.5740, 0.42f, 0.40f, "أحياء الأحساء")
    )

    val AHSA_VILLAGES = listOf(
        AhsaDistrict("العيون", 25.6050, 49.5750, 0.38f, 0.14f, "بوابة الأحساء الشمالية"),
        AhsaDistrict("العمران", 25.4150, 49.7180, 0.72f, 0.38f, "القطاع الشرقي والواحة"),
        AhsaDistrict("الجفر", 25.3770, 49.7210, 0.76f, 0.58f, "شرق الأحساء"),
        AhsaDistrict("الطرف", 25.3640, 49.7310, 0.78f, 0.61f, "قرى الأحساء الشرقية"),
        AhsaDistrict("الحليلة", 25.4320, 49.6690, 0.60f, 0.34f, "قرى الأحساء الشرقية"),
        AhsaDistrict("القارة", 25.4120, 49.6900, 0.66f, 0.39f, "قرى الأحساء الشرقية"),
        AhsaDistrict("التويثير", 25.4020, 49.6870, 0.65f, 0.42f, "قرى الأحساء الشرقية"),
        AhsaDistrict("الجبيل", 25.4080, 49.6540, 0.58f, 0.41f, "قرى الأحساء الشرقية"),
        AhsaDistrict("الشعبة", 25.4530, 49.6180, 0.50f, 0.28f, "قرى الأحساء الشمالية"),
        AhsaDistrict("البطالية", 25.4340, 49.6350, 0.53f, 0.33f, "قرى الأحساء الشرقية"),
        AhsaDistrict("الكلابية", 25.4790, 49.6440, 0.55f, 0.25f, "قرى الأحساء الشمالية"),
        AhsaDistrict("المقدام", 25.4900, 49.6390, 0.54f, 0.23f, "قرى الأحساء الشمالية"),
        AhsaDistrict("المراح", 25.5680, 49.5930, 0.43f, 0.17f, "قرى الأحساء الشمالية"),
        AhsaDistrict("الوزية", 25.5350, 49.6020, 0.45f, 0.20f, "قرى الأحساء الشمالية"),
        AhsaDistrict("جليجلة", 25.4650, 49.6290, 0.52f, 0.27f, "قرى الأحساء الشمالية"),
        AhsaDistrict("القرين", 25.4780, 49.6130, 0.49f, 0.26f, "قرى الأحساء الشمالية"),
        AhsaDistrict("المطيرفي", 25.4680, 49.5890, 0.44f, 0.27f, "قرى الأحساء الشمالية"),
        AhsaDistrict("فضيلة", 25.4620, 49.6010, 0.47f, 0.28f, "قرى الأحساء الشمالية"),
        AhsaDistrict("المنصورة", 25.3820, 49.6980, 0.70f, 0.54f, "قرى الأحساء الشرقية"),
        AhsaDistrict("المركز", 25.3670, 49.6950, 0.69f, 0.58f, "قرى الأحساء الشرقية"),
        AhsaDistrict("الشهارين", 25.3850, 49.6780, 0.64f, 0.53f, "قرى الأحساء الشرقية"),
        AhsaDistrict("الدالوة", 25.4010, 49.6750, 0.63f, 0.45f, "قرى الأحساء الشرقية"),
        AhsaDistrict("الساباط", 25.3740, 49.7080, 0.73f, 0.57f, "قرى الأحساء الشرقية"),
        AhsaDistrict("بني معن", 25.3980, 49.6600, 0.60f, 0.47f, "قرى الأحساء الشرقية"),
        AhsaDistrict("الفضول", 25.3590, 49.7110, 0.74f, 0.63f, "قرى الأحساء الشرقية"),
        AhsaDistrict("المزاوي", 25.3910, 49.7030, 0.71f, 0.50f, "قرى الأحساء الشرقية"),
        AhsaDistrict("الطريبيل", 25.3710, 49.6820, 0.65f, 0.56f, "قرى الأحساء الشرقية"),
        AhsaDistrict("العقار", 25.3890, 49.6900, 0.67f, 0.51f, "قرى الأحساء الشرقية"),
        AhsaDistrict("الحوطة", 25.4240, 49.7290, 0.75f, 0.36f, "قرى الأحساء الشرقية"),
        AhsaDistrict("الرميلة", 25.4170, 49.7240, 0.74f, 0.37f, "قرى الأحساء الشرقية"),
        AhsaDistrict("الأسكان", 25.3550, 49.7200, 0.75f, 0.65f, "قرى الأحساء الشرقية"),
        AhsaDistrict("التهيمية", 25.3960, 49.6950, 0.68f, 0.48f, "قرى الأحساء الشرقية"),
        AhsaDistrict("سلوى", 24.7495, 50.7931, 0.90f, 0.85f, "جنوب شرق الأحساء"),
        AhsaDistrict("حرض", 24.1422, 49.0644, 0.25f, 0.90f, "جنوب الأحساء"),
        AhsaDistrict("يبرين", 23.2747, 48.9531, 0.20f, 0.95f, "جنوب الأحساء")
    )

    val DISTRICT_GROUPS: List<Pair<String, List<AhsaDistrict>>> = listOf(
        "مدن الشرقية الرئيسية" to EASTERN_CITIES,
        "مدن وأحياء الأحساء" to AHSA_DISTRICTS,
        "قرى وبلدات الأحساء الشرقية والشمالية" to AHSA_VILLAGES
    )

    val DISTRICTS: List<AhsaDistrict> = EASTERN_CITIES + AHSA_DISTRICTS + AHSA_VILLAGES

    val DISTRICT_NAMES = listOf("كل الأحياء") + DISTRICTS.map { it.name }

    fun districtByName(name: String): AhsaDistrict =
        DISTRICTS.firstOrNull { it.name == name }
            ?: AHSA_DISTRICTS.first()

    fun drawableForKey(imageKey: String): Int = when (imageKey) {
        "img_ahsa_car" -> R.drawable.img_ahsa_car
        "img_ahsa_villa" -> R.drawable.img_ahsa_villa
        "img_ahsa_dates" -> R.drawable.img_ahsa_dates
        "img_ahsa_electronics" -> R.drawable.img_ahsa_electronics
        else -> R.drawable.img_ahsa_dates
    }

    fun formatPriceSar(price: Long): String {
        if (price <= 0L) return "على السوم"
        val formatted = NumberFormat.getNumberInstance(Locale.US).format(price)
        return "$formatted ر.س"
    }

    fun formatRelativeTimeArabic(timestamp: Timestamp?): String {
        if (timestamp == null) return "الآن"
        val diffSeconds = abs((System.currentTimeMillis() - timestamp.toDate().time) / 1000L)
        return when {
            diffSeconds < 90 -> "الآن"
            diffSeconds < 3600 -> {
                val mins = diffSeconds / 60
                if (mins == 1L) "قبل دقيقة" else if (mins == 2L) "قبل دقيقتين" else "قبل $mins د"
            }
            diffSeconds < 86400 -> {
                val hrs = diffSeconds / 3600
                if (hrs == 1L) "قبل ساعة" else if (hrs == 2L) "قبل ساعتين" else "قبل $hrs س"
            }
            else -> {
                val days = diffSeconds / 86400
                if (days == 1L) "أمس" else if (days == 2L) "قبل يومين" else "قبل $days يوم"
            }
        }
    }

    fun formatShareText(listing: Listing): String {
        val serial = listing.effectiveSerialNumber()
        return buildString {
            append("حراج الأحساء\n")
            append("━━━━━━━━━━━━\n")
            append("الإعلان: ${listing.title}\n")
            append("رقم الإعلان: #$serial\n")
            append("السعر: ${formatPriceSar(listing.price)}\n")
            append("الموقع: الأحساء - ${listing.district}\n")
            append("القسم: ${listing.category}\n")
            if (listing.description.isNotBlank()) {
                append("التفاصيل: ${listing.description.take(160)}\n")
            }
            append("المشاهدات: ${effectiveListingViews(listing)}\n")
            append("━━━━━━━━━━━━")
        }
    }

    /**
     * Generates a stable, Firestore-safe profile key for a seller.
     * Demo sellers get a distinct key per sellerName so their followers remain independent.
     */
    fun sellerProfileKey(listing: Listing): String {
        return if (listing.isDemoListing()) {
            val hash = abs(listing.sellerName.trim().hashCode().toLong()).toString(16)
            "demo_$hash"
        } else {
            listing.userId.ifBlank { "seller_${abs(listing.sellerName.hashCode().toLong()).toString(16)}" }
        }
    }

    /**
     * Deterministic organic views curve combined with real Firestore views.
     * - 0..10m: starts at 3..7 and grows irregularly (+2..+5 every 2 minutes).
     * - 10m..6h: smoothly rises to 450..950 depending on listing ID hash.
     * - 6h..24h: smoothly rises above 1500 (1520..2200).
     * - 24h+: gentle continued growth capped at 99,999 organic views.
     * Strictly monotonic & identical across all users for the same listing ID & age.
     */
    fun effectiveListingViews(listing: Listing, nowMillis: Long = System.currentTimeMillis()): Long {
        val realViews = listing.viewsCount.coerceAtLeast(0L)
        val createdMs = listing.createdAt?.toDate()?.time
        val ageSeconds = if (createdMs != null && createdMs > 0L) {
            ((nowMillis - createdMs) / 1000L).coerceAtLeast(0L)
        } else {
            30L
        }
        val seed = abs(listing.id.hashCode().toLong())
        val baseStart = 3L + (seed % 5L) // 3..7 initial views
        val target6h = 450L + (seed % 501L) // 450..950 at 6h
        val target24h = 1520L + ((seed / 7L) % 680L) // 1520..2200 at 24h

        val organicViews: Long = when {
            ageSeconds <= 600L -> {
                val buckets = ageSeconds / 120L // 0..5 (every 2 minutes)
                var sum = baseStart
                for (b in 1L..buckets) {
                    sum += 2L + ((seed + b * 7L) % 4L) // +2..+5 irregular increment
                }
                sum
            }
            ageSeconds <= 21600L -> {
                // Value at 600s boundary
                var at10m = baseStart
                for (b in 1L..5L) {
                    at10m += 2L + ((seed + b * 7L) % 4L)
                }
                val totalSteps = (21600L - 600L) / 180L // 116 three-minute steps
                val elapsedSteps = (ageSeconds - 600L) / 180L
                val fraction = elapsedSteps.toDouble() / totalSteps.toDouble()
                // Slightly front-loaded organic curve with tiny deterministic per-step ripple
                val eased = 1.0 - Math.pow(1.0 - fraction, 1.35)
                val computed = at10m + ((target6h - at10m) * eased).toLong()
                computed.coerceIn(at10m, target6h)
            }
            ageSeconds <= 86400L -> {
                val progress = (ageSeconds - 21600L).toDouble() / (86400L - 21600L).toDouble()
                val eased = Math.pow(progress, 0.92)
                val computed = target6h + ((target24h - target6h) * eased).toLong()
                computed.coerceIn(target6h, target24h)
            }
            else -> {
                val extraHours = (ageSeconds - 86400L) / 3600L
                val hourlyRate = 18L + (seed % 25L)
                (target24h + extraHours * hourlyRate).coerceAtMost(99_999L)
            }
        }
        return realViews + organicViews
    }

    fun formatJoinDateArabic(millis: Long): String {
        if (millis <= 0L) return "عضو جديد"
        val fmt = java.text.SimpleDateFormat("MMM yyyy", Locale("ar", "SA"))
        return fmt.format(java.util.Date(millis))
    }

    val REPORT_REASONS = listOf(
        "إعلان وهمي أو احتيالي",
        "سلعة أو خدمة مخالفة",
        "سعر غير حقيقي أو مضلل",
        "تكرار الإعلان",
        "القسم غير مناسب",
        "محتوى مسيء أو غير لائق"
    )

    val GUEST_CATALOG_LISTINGS: List<Listing> by lazy {
        SeedCatalog.toListingList()
    }

    val DEFAULT_PROMO_BANNERS = listOf(
        PromoBanner(
            id = "default_banner_1",
            title = "عروض معارض السيارات في الأحساء",
            subtitle = "تصفح أحدث الموديلات",
            imageKey = "img_ahsa_car",
            themeKey = "blue",
            targetCategory = "سيارات",
            active = true
        ),
        PromoBanner(
            id = "default_banner_2",
            title = "عقارات الهفوف والمبرز",
            subtitle = "أراضٍ وفلل بأسعار مميزة",
            imageKey = "img_ahsa_villa",
            themeKey = "navy",
            targetCategory = "عقارات",
            active = true
        ),
        PromoBanner(
            id = "default_banner_3",
            title = "موسم تمر خلاص الأحساء الفاخر",
            subtitle = "اطلب مباشرة من المزارع",
            imageKey = "img_ahsa_dates",
            themeKey = "green",
            targetCategory = "تمر الأحساء ومنتجات زراعية",
            active = true
        )
    )
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val uid: String = "",
    val displayName: String = "",
    val name: String = "",
    val email: String = "",
    val walletPoints: Long = 50L,
    val points: Long? = null,
    val phone: String = "",
    val defaultDistrict: String = "الهفوف",
    val bio: String = "",
    val avatarData: String = "",
    val coverData: String = "",
    val verified: Boolean = false,
    @get:PropertyName("isVerified") @PropertyName("isVerified") val isVerified: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
    @ServerTimestamp val lastLoginAt: Timestamp? = null,
    val lastLoginAtMillis: Long = 0L,
    val createdAtMillis: Long = 0L,
    val subscriptionTier: String = "none",
    val expiresAtMillis: Long = 0L,
    val verificationStatus: String = "none", // "none" | "pending" | "approved" | "revoked"
    val verificationPaidPoints: Long = 0L,
    val verificationRequestedAtMillis: Long = 0L,
    @get:PropertyName("isBanned") @PropertyName("isBanned") val isBanned: Boolean = false,
    @get:PropertyName("isOnline") @PropertyName("isOnline") val isOnline: Boolean = false,
    val lastActiveAtMillis: Long = 0L
) {
    fun effectiveUid(): String = id.ifBlank { uid.ifBlank { userId } }

    fun effectiveName(): String = displayName.ifBlank { name }.ifBlank { email.substringBefore("@").ifBlank { "عضو حراج الأحساء" } }

    fun effectivePoints(): Long = points ?: walletPoints

    fun effectiveCreatedAtMs(): Long =
        createdAtMillis.takeIf { it > 0L }
            ?: createdAt?.toDate()?.time
            ?: 0L

    fun effectiveLastLoginMs(): Long =
        lastLoginAtMillis.takeIf { it > 0L }
            ?: lastLoginAt?.toDate()?.time
            ?: updatedAt?.toDate()?.time
            ?: effectiveCreatedAtMs()

    fun effectiveLastSeenMs(): Long =
        lastActiveAtMillis.takeIf { it > 0L } ?: effectiveLastLoginMs()

    fun effectiveBanOrLastSeenMs(): Long =
        updatedAt?.toDate()?.time?.takeIf { it > 0L } ?: effectiveLastSeenMs()

    fun isVerificationPending(): Boolean =
        verificationStatus.equals("pending", ignoreCase = true)

    fun isVerificationRevoked(): Boolean =
        verificationStatus.equals("revoked", ignoreCase = true)

    fun isVerificationApproved(): Boolean =
        verificationStatus.equals("approved", ignoreCase = true)

    fun requestedSubscriptionTier(): SubscriptionTier =
        SubscriptionTier.fromKey(subscriptionTier)

    fun effectiveSubscriptionTier(nowMs: Long = System.currentTimeMillis()): SubscriptionTier {
        if (isVerificationPending() || isVerificationRevoked()) return SubscriptionTier.NONE
        val parsed = SubscriptionTier.fromKey(subscriptionTier)
        if (parsed == SubscriptionTier.NONE) return SubscriptionTier.NONE
        if (expiresAtMillis > 0L && nowMs >= expiresAtMillis) return SubscriptionTier.NONE
        if (verificationStatus.equals("none", ignoreCase = true) && !verified && !isVerified) {
            return SubscriptionTier.NONE
        }
        return parsed
    }

    fun isSubscriptionActive(nowMs: Long = System.currentTimeMillis()): Boolean {
        val tier = effectiveSubscriptionTier(nowMs)
        return tier != SubscriptionTier.NONE && (expiresAtMillis == 0L || nowMs < expiresAtMillis)
    }

    fun isSubscriptionExpired(nowMs: Long = System.currentTimeMillis()): Boolean =
        expiresAtMillis > 0L && nowMs >= expiresAtMillis

    fun effectiveVerified(nowMs: Long = System.currentTimeMillis()): Boolean {
        if (isBanned) return false
        if (isVerificationPending() || isVerificationRevoked()) return false
        if (isSubscriptionExpired(nowMs)) return false
        return isVerificationApproved() || verified || isVerified || isSubscriptionActive(nowMs)
    }

    fun isCurrentlyOnline(nowMs: Long = System.currentTimeMillis()): Boolean {
        if (isBanned || !isOnline) return false
        if (lastActiveAtMillis <= 0L) return true
        return (nowMs - lastActiveAtMillis) <= 3 * 60 * 1000L
    }

    fun completionPercent(): Int {
        var score = 0
        if (avatarData.isNotBlank()) score += 20
        if (coverData.isNotBlank()) score += 20
        if (bio.trim().length >= 3) score += 20
        if (displayName.ifBlank { name }.trim().length >= 3) score += 20
        if (phone.trim().length >= 9) score += 20
        return score.coerceIn(0, 100)
    }

    companion object {
        private fun readMillis(raw: Any?): Pair<Timestamp?, Long> = when (raw) {
            is Timestamp -> raw to raw.toDate().time
            is Number -> {
                val ms = raw.toLong()
                if (ms > 0L) Timestamp(ms / 1000L, ((ms % 1000L) * 1_000_000L).toInt()) to ms else null to 0L
            }
            else -> null to 0L
        }

        fun fromSnapshot(doc: DocumentSnapshot): UserProfile {
            val data = doc.data ?: return UserProfile(id = doc.id, userId = doc.id, uid = doc.id)
            val (createdTs, createdMs) = readMillis(data["createdAt"])
            val (updatedTs, _) = readMillis(data["updatedAt"])
            val (lastLoginTs, lastLoginMs) = readMillis(data["lastLoginAt"])
            val (_, expiresMs) = readMillis(
                data["expiresAt"] ?: data["subscriptionExpiresAt"] ?: data["expiresAtMillis"]
            )
            val subTierStr = (data["subscriptionTier"] as? String).orEmpty().ifBlank { "none" }
            val walletPts = (data["walletPoints"] as? Number)?.toLong()
                ?: (data["points"] as? Number)?.toLong()
                ?: 50L
            val pts = (data["points"] as? Number)?.toLong() ?: walletPts
            val uidStr = (data["uid"] as? String).orEmpty()
                .ifBlank { (data["userId"] as? String).orEmpty() }
                .ifBlank { doc.id }
            val nameStr = (data["name"] as? String).orEmpty()
                .ifBlank { (data["displayName"] as? String).orEmpty() }
            val displayStr = (data["displayName"] as? String).orEmpty().ifBlank { nameStr }
            val verifiedBool = (data["isVerified"] as? Boolean) ?: (data["verified"] as? Boolean) ?: false
            val verificationStatusStr = (data["verificationStatus"] as? String).orEmpty().ifBlank {
                if (verifiedBool) "approved" else "none"
            }
            val paidPointsVal = (data["verificationPaidPoints"] as? Number)?.toLong() ?: 0L
            val (_, requestedMs) = readMillis(data["verificationRequestedAt"])
            val bannedBool = (data["isBanned"] as? Boolean) ?: (data["banned"] as? Boolean) ?: false
            val onlineBool = (data["isOnline"] as? Boolean) ?: false
            val (_, lastActiveMs) = readMillis(data["lastActiveAt"])
            return UserProfile(
                id = doc.id,
                userId = (data["userId"] as? String).orEmpty().ifBlank { uidStr },
                uid = uidStr,
                displayName = displayStr,
                name = nameStr,
                email = (data["email"] as? String).orEmpty(),
                walletPoints = walletPts,
                points = pts,
                phone = (data["phone"] as? String).orEmpty(),
                defaultDistrict = (data["defaultDistrict"] as? String).orEmpty().ifBlank { "الهفوف" },
                bio = (data["bio"] as? String).orEmpty(),
                avatarData = (data["avatarData"] as? String).orEmpty(),
                coverData = (data["coverData"] as? String).orEmpty(),
                verified = verifiedBool,
                isVerified = verifiedBool,
                createdAt = createdTs,
                updatedAt = updatedTs,
                lastLoginAt = lastLoginTs,
                lastLoginAtMillis = lastLoginMs,
                createdAtMillis = createdMs,
                subscriptionTier = subTierStr,
                expiresAtMillis = expiresMs,
                verificationStatus = verificationStatusStr,
                verificationPaidPoints = paidPointsVal,
                verificationRequestedAtMillis = requestedMs,
                isBanned = bannedBool,
                isOnline = onlineBool,
                lastActiveAtMillis = lastActiveMs
            )
        }
    }
}

@Keep
@IgnoreExtraProperties
data class AdminNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val body: String = "",
    val userName: String = "",
    val userPhone: String = "",
    val userEmail: String = "",
    @ServerTimestamp val timestamp: Timestamp? = null,
    val timestampMillis: Long = 0L,
    @get:PropertyName("isRead") @PropertyName("isRead") val isRead: Boolean = false
) {
    fun effectiveTimestampMs(): Long =
        timestampMillis.takeIf { it > 0L }
            ?: timestamp?.toDate()?.time
            ?: 0L

    companion object {
        fun fromSnapshot(doc: DocumentSnapshot): AdminNotification {
            val data = doc.data ?: return AdminNotification(id = doc.id)
            val rawTs = data["timestamp"]
            val (tsObj, tsMs) = when (rawTs) {
                is Timestamp -> rawTs to rawTs.toDate().time
                is Number -> {
                    val ms = rawTs.toLong()
                    if (ms > 0L) Timestamp(ms / 1000L, ((ms % 1000L) * 1_000_000L).toInt()) to ms else null to 0L
                }
                else -> null to 0L
            }
            return AdminNotification(
                id = doc.id,
                userId = (data["userId"] as? String).orEmpty(),
                title = (data["title"] as? String).orEmpty(),
                body = (data["body"] as? String).orEmpty(),
                userName = (data["userName"] as? String).orEmpty(),
                userPhone = (data["userPhone"] as? String).orEmpty(),
                userEmail = (data["userEmail"] as? String).orEmpty(),
                timestamp = tsObj,
                timestampMillis = tsMs,
                isRead = (data["isRead"] as? Boolean) ?: false
            )
        }
    }
}

@Keep
@IgnoreExtraProperties
data class WalletLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val delta: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Listing(
    @DocumentId val id: String = "",
    val userId: String = "",
    val sellerName: String = "",
    val title: String = "",
    val description: String = "",
    val price: Long = 0L,
    val category: String = "سيارات",
    val district: String = "الهفوف",
    val imageKey: String = "img_ahsa_car",
    val imageUrl: String = "",
    val imageData: String = "",
    val contactPhone: String = "",
    val serialNumber: Long = 0L,
    val viewsCount: Long = 0L,
    val latitude: Double = 25.3800,
    val longitude: Double = 49.5888,
    val pinned: Boolean = false,
    val commissionPledged: Boolean = true,
    val verifiedSeller: Boolean = false,
    @get:PropertyName("isDemoAd") @PropertyName("isDemoAd") val isDemoAd: Boolean = false,
    val status: String = "active",
    val highestBid: Long = 0L,
    val repliesCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun effectiveSerialNumber(): Long {
        if (serialNumber > 0L) return serialNumber
        return 1000000L + (abs(id.hashCode().toLong()) % 899999L)
    }

    fun isDemoListing(): Boolean = isDemoAd || id.startsWith(SEED_LISTING_PREFIX)

    fun effectiveViewsCount(nowMillis: Long = System.currentTimeMillis()): Long =
        HarajConstants.effectiveListingViews(this, nowMillis)
}

@Keep
@IgnoreExtraProperties
data class PublicSellerProfile(
    @DocumentId val id: String = "",
    val sellerKey: String = "",
    val displayName: String = "",
    val bio: String = "",
    val avatarData: String = "",
    val coverData: String = "",
    val district: String = "الهفوف",
    @get:PropertyName("isVerified") @PropertyName("isVerified") val isVerified: Boolean = false,
    val joinedAtMillis: Long = 0L
)

data class PendingProfileDraft(
    val displayName: String = "",
    val phone: String = ""
)

@Keep
@IgnoreExtraProperties
data class Reply(
    @DocumentId val id: String = "",
    val listingId: String = "",
    val listingOwnerId: String = "",
    val userId: String = "",
    val authorName: String = "",
    val text: String = "",
    val bidAmount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FavoriteItem(
    @DocumentId val id: String = "",
    val listingId: String = "",
    val title: String = "",
    val price: Long = 0L,
    val district: String = "الهفوف",
    val category: String = "سيارات",
    val imageKey: String = "img_ahsa_car",
    val pinned: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Conversation(
    @DocumentId val id: String = "",
    val listingId: String = "",
    val listingTitle: String = "",
    val buyerId: String = "",
    val buyerName: String = "",
    val sellerId: String = "",
    val sellerName: String = "",
    val participantUids: List<String> = emptyList(),
    val lastMessage: String = "",
    val lastSenderId: String = "",
    val lastSenderName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val text: String = "",
    val messageType: String = "text", // text | image | audio | video
    val mediaData: String = "",
    val mediaMime: String = "",
    val localMediaUri: String = "",
    val audioDurationSec: Int = 0,
    val participantUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class AiListingDraft(
    val title: String,
    val description: String,
    val suggestedPriceSar: Long,
    val tip: String
)

data class AiChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String
)

@Keep
@IgnoreExtraProperties
data class PromoBanner(
    @DocumentId val id: String = "",
    val title: String = "",
    val subtitle: String = "",
    val imageKey: String = "img_ahsa_car",
    val imageUrl: String = "",
    val targetUrl: String = "",
    val themeKey: String = "blue",
    val targetCategory: String = "",
    val active: Boolean = true,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppSettings(
    @DocumentId val id: String = "settings",
    val minVersion: Long = 1L,
    val minVersionName: String = "1.0",
    val updateUrl: String = "",
    val updateMessage: String = "",
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ListingReport(
    @DocumentId val id: String = "",
    val listingId: String = "",
    val listingTitle: String = "",
    val reporterId: String = "",
    val reason: String = "",
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PaymentRequest(
    @DocumentId val id: String = "",
    val uid: String = "",
    val userName: String = "",
    val email: String = "",
    val phone: String = "",
    val packageLabel: String = "",
    val points: Long = 0L,
    val priceSar: Long = 0L,
    val cardLast4: String = "",
    val status: String = "pending", // pending | approved | rejected
    val processedBy: String = "",
    val createdAt: Timestamp? = null,
    val createdAtMillis: Long = 0L,
    val processedAt: Timestamp? = null
) {
    fun isPending(): Boolean = status == "pending"
    fun isApproved(): Boolean = status == "approved"
    fun isRejected(): Boolean = status == "rejected"

    fun effectiveCreatedAtMs(): Long {
        if (createdAtMillis > 0L) return createdAtMillis
        return createdAt?.toDate()?.time ?: 0L
    }

    companion object {
        fun fromSnapshot(doc: DocumentSnapshot): PaymentRequest {
            val data = doc.data.orEmpty()
            val rawCreated = data["createdAt"]
            val createdTs = rawCreated as? Timestamp
            val createdMs = when (rawCreated) {
                is Timestamp -> rawCreated.toDate().time
                is Number -> rawCreated.toLong()
                else -> 0L
            }
            val processedTs = data["processedAt"] as? Timestamp
            return PaymentRequest(
                id = doc.id,
                uid = (data["uid"] as? String).orEmpty(),
                userName = (data["userName"] as? String).orEmpty(),
                email = (data["email"] as? String).orEmpty(),
                phone = (data["phone"] as? String).orEmpty(),
                packageLabel = (data["packageLabel"] as? String).orEmpty(),
                points = (data["points"] as? Number)?.toLong() ?: 0L,
                priceSar = (data["priceSar"] as? Number)?.toLong() ?: 0L,
                cardLast4 = (data["cardLast4"] as? String).orEmpty(),
                status = (data["status"] as? String)?.ifBlank { "pending" } ?: "pending",
                processedBy = (data["processedBy"] as? String).orEmpty(),
                createdAt = createdTs,
                createdAtMillis = createdMs,
                processedAt = processedTs
            )
        }
    }
}

@Keep
@IgnoreExtraProperties
data class CustomerNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val body: String = "",
    val type: String = "system", // payment_approved | payment_rejected | system
    @get:PropertyName("isRead") @PropertyName("isRead") val isRead: Boolean = false,
    val createdAt: Timestamp? = null,
    val createdAtMillis: Long = 0L
) {
    fun effectiveCreatedAtMs(): Long {
        if (createdAtMillis > 0L) return createdAtMillis
        return createdAt?.toDate()?.time ?: 0L
    }

    companion object {
        fun fromSnapshot(doc: DocumentSnapshot): CustomerNotification {
            val data = doc.data.orEmpty()
            val rawCreated = data["createdAt"]
            val createdTs = rawCreated as? Timestamp
            val createdMs = when (rawCreated) {
                is Timestamp -> rawCreated.toDate().time
                is Number -> rawCreated.toLong()
                else -> 0L
            }
            return CustomerNotification(
                id = doc.id,
                userId = (data["userId"] as? String).orEmpty(),
                title = (data["title"] as? String).orEmpty(),
                body = (data["body"] as? String).orEmpty(),
                type = (data["type"] as? String)?.ifBlank { "system" } ?: "system",
                isRead = (data["isRead"] as? Boolean) ?: false,
                createdAt = createdTs,
                createdAtMillis = createdMs
            )
        }
    }
}

object HarajCompanyInfo {
    const val APP_NAME_AR = "حراج الأحساء"
    const val COMPANY_NAME = "YOUSEF DIGITAL VENTURES LLC"
    const val COPYRIGHT_TEXT = "جميع الحقوق محفوظة © 2027 لشركة YOUSEF DIGITAL VENTURES LLC"
    const val SUPPORT_EMAIL = "yousefdigitalventures@gmail.com"
}

