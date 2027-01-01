package com.example.core

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Default official Google AdMob TEST unit IDs.
 * Admins can switch these to live AdMob IDs from the Admin Panel without editing code.
 */
object AdMobDefaults {
    const val TEST_APP_ID = "ca-app-pub-3940256099942544~3347511713"
    const val TEST_BANNER_ID = "ca-app-pub-3940256099942544/6300978111"
    const val TEST_INTERSTITIAL_ID = "ca-app-pub-3940256099942544/1033173712"
    const val TEST_REWARDED_ID = "ca-app-pub-3940256099942544/5224354917"
    const val REWARDED_POINTS_BONUS = 5L
    const val INTERSTITIAL_VIEW_INTERVAL = 5
}

data class AdMobConfig(
    val adsEnabled: Boolean = true,
    val bannerAdUnitId: String = AdMobDefaults.TEST_BANNER_ID,
    val interstitialAdUnitId: String = AdMobDefaults.TEST_INTERSTITIAL_ID,
    val rewardedAdUnitId: String = AdMobDefaults.TEST_REWARDED_ID
) {
    fun effectiveBannerId(): String = bannerAdUnitId.trim().ifBlank { AdMobDefaults.TEST_BANNER_ID }
    fun effectiveInterstitialId(): String = interstitialAdUnitId.trim().ifBlank { AdMobDefaults.TEST_INTERSTITIAL_ID }
    fun effectiveRewardedId(): String = rewardedAdUnitId.trim().ifBlank { AdMobDefaults.TEST_REWARDED_ID }
}

const val SUBSCRIPTION_DURATION_DAYS = 30
const val SUBSCRIPTION_DURATION_MS = 30L * 24L * 60L * 60L * 1000L

enum class SubscriptionTier(
    val storageKey: String,
    val titleAr: String,
    val priceSarPerMonth: Int,
    val pointsCost: Long,
    val monthlyPointsBonus: Int,
    val shortBadge: String,
    val benefits: List<String>
) {
    NONE(
        storageKey = "none",
        titleAr = "عضوية عادية",
        priceSarPerMonth = 0,
        pointsCost = 0L,
        monthlyPointsBonus = 0,
        shortBadge = "",
        benefits = emptyList()
    ),
    SILVER(
        storageKey = "silver",
        titleAr = "الباقة الفضية",
        priceSarPerMonth = 49,
        pointsCost = 150L,
        monthlyPointsBonus = 150,
        shortBadge = "تاجر فضي ✓",
        benefits = listOf(
            "شارة التوثيق الخضراء الفخمة ✓ بجانب اسمك وإعلاناتك",
            "صلاحية VIP لمدة 30 يوماً كاملة مع عداد تنازلي مباشر",
            "أولوية في الدعم الفني عبر واتساب"
        )
    ),
    GOLD(
        storageKey = "gold",
        titleAr = "الباقة الذهبية",
        priceSarPerMonth = 99,
        pointsCost = 400L,
        monthlyPointsBonus = 400,
        shortBadge = "تاجر ذهبي ✓",
        benefits = listOf(
            "شارة التوثيق الخضراء ✓ في ملفك وجميع إعلاناتك لمدة 30 يوماً",
            "تمييز احترافي لاسم المتجر في صفحة الإعلان",
            "أولوية ظهور متقدمة في نتائج البحث داخل الأحساء"
        )
    ),
    SHOWROOM(
        storageKey = "showroom",
        titleAr = "باقة المعارض",
        priceSarPerMonth = 199,
        pointsCost = 900L,
        monthlyPointsBonus = 900,
        shortBadge = "معرض معتمد ✓",
        benefits = listOf(
            "شارة التوثيق الخضراء ✓ وواجهة معرض موثّق لمدة 30 يوماً",
            "أعلى أولوية وثقة لدى المشترين في حراج الأحساء",
            "دعم مباشر مخصص لمتابعة عروض المعارض والشركات"
        )
    );

    companion object {
        fun fromKey(key: String?): SubscriptionTier =
            entries.firstOrNull { it.storageKey.equals(key, ignoreCase = true) } ?: NONE
    }

    fun playProductId(): String = when (this) {
        SILVER -> "haraj_vip_silver"
        GOLD -> "haraj_vip_gold"
        SHOWROOM -> "haraj_vip_showroom"
        NONE -> ""
    }
}

data class MerchantSubscription(
    val email: String,
    val tier: SubscriptionTier,
    val verified: Boolean,
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val expiresAtMillis: Long = 0L,
    val userId: String = "",
    val recordedInManual: Boolean = false,
    val status: String = if (verified) "approved" else "none", // "none" | "pending" | "approved" | "revoked"
    val paidPoints: Long = tier.pointsCost
) {
    fun isExpired(nowMs: Long = System.currentTimeMillis()): Boolean =
        expiresAtMillis > 0L && nowMs >= expiresAtMillis

    fun isPending(): Boolean = status.equals("pending", ignoreCase = true)

    fun isRevoked(): Boolean = status.equals("revoked", ignoreCase = true)

    fun isActive(nowMs: Long = System.currentTimeMillis()): Boolean =
        status.equals("approved", ignoreCase = true) &&
            tier != SubscriptionTier.NONE &&
            verified &&
            !isExpired(nowMs)
}

data class CommissionTransfer(
    val id: String,
    val senderName: String,
    val userEmail: String,
    val amountSar: Long,
    val listingSerial: String,
    val note: String,
    val status: String, // "pending", "approved", "rejected"
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class BankAccountInfo(
    val bankName: String,
    val accountHolder: String,
    val accountNumber: String,
    val iban: String
)

object HarajBankAccounts {
    // Replace these placeholders with official bank details before Play Store launch.
    val ACCOUNTS = listOf(
        BankAccountInfo(
            bankName = "مصرف الراجحي",
            accountHolder = "إدارة حراج الأحساء",
            accountNumber = "000000000000000",
            iban = "SA0080000000000000000000"
        ),
        BankAccountInfo(
            bankName = "البنك الأهلي السعودي (SNB)",
            accountHolder = "إدارة حراج الأحساء",
            accountNumber = "00000000000000",
            iban = "SA0010000000000000000000"
        )
    )
}

enum class OwnerEarningCategory(val titleAr: String) {
    POINTS("شحن العملات الذهبية"),
    SUBSCRIPTIONS("اشتراكات التوثيق"),
    COMMISSION("عمولات البيع 5%")
}

data class ManualOwnerEarnings(
    val pointsRechargeSar: Long = 0L,
    val subscriptionsSar: Long = 0L,
    val commissionsSar: Long = 0L,
    val resetCutoffMillis: Long = 0L
)

data class OwnerEarningsSummary(
    val pointsRechargeSar: Long = 0L,
    val subscriptionsSar: Long = 0L,
    val commissionsSar: Long = 0L
) {
    val totalSar: Long get() = pointsRechargeSar + subscriptionsSar + commissionsSar
}

class MonetizationManager private constructor(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _adConfig = MutableStateFlow(loadAdConfig())
    val adConfig: StateFlow<AdMobConfig> = _adConfig.asStateFlow()

    private val _subscriptions = MutableStateFlow(loadSubscriptions())
    val subscriptions: StateFlow<List<MerchantSubscription>> = _subscriptions.asStateFlow()

    private val _commissionTransfers = MutableStateFlow(loadTransfers())
    val commissionTransfers: StateFlow<List<CommissionTransfer>> = _commissionTransfers.asStateFlow()

    private val _manualEarnings = MutableStateFlow(loadManualEarnings())
    val manualEarnings: StateFlow<ManualOwnerEarnings> = _manualEarnings.asStateFlow()

    fun saveAdConfig(config: AdMobConfig) {
        val normalized = AdMobConfig(
            adsEnabled = config.adsEnabled,
            bannerAdUnitId = config.bannerAdUnitId.trim().ifBlank { AdMobDefaults.TEST_BANNER_ID },
            interstitialAdUnitId = config.interstitialAdUnitId.trim().ifBlank { AdMobDefaults.TEST_INTERSTITIAL_ID },
            rewardedAdUnitId = config.rewardedAdUnitId.trim().ifBlank { AdMobDefaults.TEST_REWARDED_ID }
        )
        prefs.edit()
            .putBoolean(KEY_ADS_ENABLED, normalized.adsEnabled)
            .putString(KEY_BANNER_ID, normalized.bannerAdUnitId)
            .putString(KEY_INTERSTITIAL_ID, normalized.interstitialAdUnitId)
            .putString(KEY_REWARDED_ID, normalized.rewardedAdUnitId)
            .apply()
        _adConfig.value = normalized
    }

    fun subscriptionForUser(userId: String?, email: String?, nowMs: Long = System.currentTimeMillis()): MerchantSubscription? {
        val normalizedUid = userId?.trim().orEmpty()
        val normalizedEmail = email?.trim()?.lowercase().orEmpty()
        val match = _subscriptions.value.firstOrNull { sub ->
            (normalizedUid.isNotEmpty() && sub.userId == normalizedUid) ||
                (normalizedEmail.isNotEmpty() && sub.email.equals(normalizedEmail, ignoreCase = true))
        } ?: return null
        return if (match.isExpired(nowMs)) null else match
    }

    fun subscriptionForEmail(email: String?): MerchantSubscription? =
        subscriptionForUser(userId = null, email = email)

    fun setSubscription(
        email: String,
        tier: SubscriptionTier,
        verified: Boolean,
        expiresAtMillis: Long = 0L,
        userId: String = "",
        creditOwnerEarnings: Boolean = false
    ) {
        val normalized = email.trim().lowercase()
        val cleanUid = userId.trim()
        if (normalized.isEmpty() && cleanUid.isEmpty()) return
        val now = System.currentTimeMillis()
        val effectiveExpiresAt = when {
            tier == SubscriptionTier.NONE -> 0L
            expiresAtMillis > 0L -> expiresAtMillis
            else -> now + SUBSCRIPTION_DURATION_MS
        }
        val current = _subscriptions.value.toMutableList()
        val existingMatch = current.firstOrNull { sub ->
            (normalized.isNotEmpty() && sub.email.equals(normalized, ignoreCase = true)) ||
                (cleanUid.isNotEmpty() && sub.userId == cleanUid)
        }
        current.removeAll { sub ->
            (normalized.isNotEmpty() && sub.email.equals(normalized, ignoreCase = true)) ||
                (cleanUid.isNotEmpty() && sub.userId == cleanUid)
        }
        if (tier != SubscriptionTier.NONE || verified) {
            val alreadyRecorded = existingMatch?.recordedInManual == true
            val shouldCredit = creditOwnerEarnings && !alreadyRecorded && tier != SubscriptionTier.NONE
            current.add(
                0,
                MerchantSubscription(
                    email = normalized.ifBlank { "$cleanUid@haraj.local" },
                    tier = tier,
                    verified = verified || tier != SubscriptionTier.NONE,
                    updatedAtMillis = now,
                    expiresAtMillis = effectiveExpiresAt,
                    userId = cleanUid,
                    recordedInManual = alreadyRecorded || shouldCredit,
                    status = "approved",
                    paidPoints = tier.pointsCost
                )
            )
            if (shouldCredit) {
                addManualEarnings(OwnerEarningCategory.SUBSCRIPTIONS, tier.priceSarPerMonth.toLong())
            }
        }
        persistSubscriptions(current)
        _subscriptions.value = current
    }

    fun requestPendingSubscription(
        email: String,
        tier: SubscriptionTier,
        userId: String = ""
    ) {
        val normalized = email.trim().lowercase()
        val cleanUid = userId.trim()
        if (normalized.isEmpty() && cleanUid.isEmpty()) return
        val chosenTier = if (tier == SubscriptionTier.NONE) SubscriptionTier.SILVER else tier
        val now = System.currentTimeMillis()
        val current = _subscriptions.value.toMutableList()
        current.removeAll { sub ->
            (normalized.isNotEmpty() && sub.email.equals(normalized, ignoreCase = true)) ||
                (cleanUid.isNotEmpty() && sub.userId == cleanUid)
        }
        current.add(
            0,
            MerchantSubscription(
                email = normalized.ifBlank { "$cleanUid@haraj.local" },
                tier = chosenTier,
                verified = false,
                updatedAtMillis = now,
                expiresAtMillis = 0L,
                userId = cleanUid,
                recordedInManual = true,
                status = "pending",
                paidPoints = chosenTier.pointsCost
            )
        )
        addManualEarnings(OwnerEarningCategory.SUBSCRIPTIONS, chosenTier.priceSarPerMonth.toLong())
        persistSubscriptions(current)
        _subscriptions.value = current
    }

    fun approveSubscriptionForUser(
        userId: String?,
        email: String?,
        tier: SubscriptionTier,
        expiresAtMillis: Long = System.currentTimeMillis() + SUBSCRIPTION_DURATION_MS
    ) {
        val cleanUid = userId?.trim().orEmpty()
        val normalized = email?.trim()?.lowercase().orEmpty()
        if (cleanUid.isEmpty() && normalized.isEmpty()) return
        val chosenTier = if (tier == SubscriptionTier.NONE) SubscriptionTier.SILVER else tier
        val now = System.currentTimeMillis()
        val current = _subscriptions.value.toMutableList()
        val existingMatch = current.firstOrNull { sub ->
            (cleanUid.isNotEmpty() && sub.userId == cleanUid) ||
                (normalized.isNotEmpty() && sub.email.equals(normalized, ignoreCase = true))
        }
        current.removeAll { sub ->
            (cleanUid.isNotEmpty() && sub.userId == cleanUid) ||
                (normalized.isNotEmpty() && sub.email.equals(normalized, ignoreCase = true))
        }
        current.add(
            0,
            MerchantSubscription(
                email = normalized.ifBlank { existingMatch?.email ?: "$cleanUid@haraj.local" },
                tier = chosenTier,
                verified = true,
                updatedAtMillis = now,
                expiresAtMillis = expiresAtMillis,
                userId = cleanUid.ifBlank { existingMatch?.userId.orEmpty() },
                recordedInManual = existingMatch?.recordedInManual ?: true,
                status = "approved",
                paidPoints = existingMatch?.paidPoints ?: chosenTier.pointsCost
            )
        )
        persistSubscriptions(current)
        _subscriptions.value = current
    }

    fun revokeSubscriptionForUser(userId: String?, email: String?) {
        val cleanUid = userId?.trim().orEmpty()
        val normalizedEmail = email?.trim()?.lowercase().orEmpty()
        if (cleanUid.isEmpty() && normalizedEmail.isEmpty()) return
        val now = System.currentTimeMillis()
        val current = _subscriptions.value.toMutableList()
        val existingMatch = current.firstOrNull { sub ->
            (cleanUid.isNotEmpty() && sub.userId == cleanUid) ||
                (normalizedEmail.isNotEmpty() && sub.email.equals(normalizedEmail, ignoreCase = true))
        }
        current.removeAll { sub ->
            (cleanUid.isNotEmpty() && sub.userId == cleanUid) ||
                (normalizedEmail.isNotEmpty() && sub.email.equals(normalizedEmail, ignoreCase = true))
        }
        current.add(
            0,
            MerchantSubscription(
                email = normalizedEmail.ifBlank { existingMatch?.email ?: "$cleanUid@haraj.local" },
                tier = existingMatch?.tier ?: SubscriptionTier.SILVER,
                verified = false,
                updatedAtMillis = now,
                expiresAtMillis = 0L,
                userId = cleanUid.ifBlank { existingMatch?.userId.orEmpty() },
                recordedInManual = true,
                status = "revoked",
                paidPoints = existingMatch?.paidPoints ?: 0L
            )
        )
        persistSubscriptions(current)
        _subscriptions.value = current
    }

    fun expireSubscriptionForUser(userId: String?, email: String?) {
        val cleanUid = userId?.trim().orEmpty()
        val normalizedEmail = email?.trim()?.lowercase().orEmpty()
        if (cleanUid.isEmpty() && normalizedEmail.isEmpty()) return
        val current = _subscriptions.value.toMutableList()
        val changed = current.removeAll { sub ->
            (cleanUid.isNotEmpty() && sub.userId == cleanUid) ||
                (normalizedEmail.isNotEmpty() && sub.email.equals(normalizedEmail, ignoreCase = true))
        }
        if (changed) {
            persistSubscriptions(current)
            _subscriptions.value = current
        }
    }

    fun submitCommissionTransfer(
        senderName: String,
        userEmail: String,
        amountSar: Long,
        listingSerial: String,
        note: String
    ): CommissionTransfer {
        val record = CommissionTransfer(
            id = UUID.randomUUID().toString(),
            senderName = senderName.trim(),
            userEmail = userEmail.trim().lowercase(),
            amountSar = amountSar.coerceAtLeast(1L),
            listingSerial = listingSerial.trim(),
            note = note.trim(),
            status = "pending",
            createdAtMillis = System.currentTimeMillis()
        )
        val updated = listOf(record) + _commissionTransfers.value
        persistTransfers(updated)
        _commissionTransfers.value = updated
        return record
    }

    fun updateTransferStatus(transferId: String, newStatus: String) {
        val updated = _commissionTransfers.value.map {
            if (it.id == transferId) it.copy(status = newStatus) else it
        }
        persistTransfers(updated)
        _commissionTransfers.value = updated
    }

    fun addManualEarnings(category: OwnerEarningCategory, amountSar: Long) {
        if (amountSar <= 0L) return
        val current = _manualEarnings.value
        val updated = when (category) {
            OwnerEarningCategory.POINTS -> current.copy(pointsRechargeSar = current.pointsRechargeSar + amountSar)
            OwnerEarningCategory.SUBSCRIPTIONS -> current.copy(subscriptionsSar = current.subscriptionsSar + amountSar)
            OwnerEarningCategory.COMMISSION -> current.copy(commissionsSar = current.commissionsSar + amountSar)
        }
        persistManualEarnings(updated)
        _manualEarnings.value = updated
    }

    fun resetOwnerEarnings() {
        val cleared = ManualOwnerEarnings(
            pointsRechargeSar = 0L,
            subscriptionsSar = 0L,
            commissionsSar = 0L,
            resetCutoffMillis = System.currentTimeMillis()
        )
        persistManualEarnings(cleared)
        _manualEarnings.value = cleared
    }

    private fun loadManualEarnings(): ManualOwnerEarnings {
        return ManualOwnerEarnings(
            pointsRechargeSar = prefs.getLong(KEY_MANUAL_POINTS_SAR, 0L).coerceAtLeast(0L),
            subscriptionsSar = prefs.getLong(KEY_MANUAL_SUBS_SAR, 0L).coerceAtLeast(0L),
            commissionsSar = prefs.getLong(KEY_MANUAL_COMM_SAR, 0L).coerceAtLeast(0L),
            resetCutoffMillis = prefs.getLong(KEY_EARNINGS_RESET_CUTOFF, 0L).coerceAtLeast(0L)
        )
    }

    private fun persistManualEarnings(value: ManualOwnerEarnings) {
        prefs.edit()
            .putLong(KEY_MANUAL_POINTS_SAR, value.pointsRechargeSar)
            .putLong(KEY_MANUAL_SUBS_SAR, value.subscriptionsSar)
            .putLong(KEY_MANUAL_COMM_SAR, value.commissionsSar)
            .putLong(KEY_EARNINGS_RESET_CUTOFF, value.resetCutoffMillis)
            .apply()
    }

    private fun loadAdConfig(): AdMobConfig {
        return AdMobConfig(
            adsEnabled = prefs.getBoolean(KEY_ADS_ENABLED, true),
            bannerAdUnitId = prefs.getString(KEY_BANNER_ID, AdMobDefaults.TEST_BANNER_ID)
                ?.takeIf { it.isNotBlank() } ?: AdMobDefaults.TEST_BANNER_ID,
            interstitialAdUnitId = prefs.getString(KEY_INTERSTITIAL_ID, AdMobDefaults.TEST_INTERSTITIAL_ID)
                ?.takeIf { it.isNotBlank() } ?: AdMobDefaults.TEST_INTERSTITIAL_ID,
            rewardedAdUnitId = prefs.getString(KEY_REWARDED_ID, AdMobDefaults.TEST_REWARDED_ID)
                ?.takeIf { it.isNotBlank() } ?: AdMobDefaults.TEST_REWARDED_ID
        )
    }

    private fun loadSubscriptions(): List<MerchantSubscription> {
        val raw = prefs.getString(KEY_SUBSCRIPTIONS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val email = obj.optString("email").trim().lowercase()
                    val userId = obj.optString("userId").trim()
                    if (email.isEmpty() && userId.isEmpty()) continue
                    val parsedTier = SubscriptionTier.fromKey(obj.optString("tier"))
                    val verifiedBool = obj.optBoolean("verified", false)
                    val parsedStatus = obj.optString("status").ifBlank {
                        if (verifiedBool) "approved" else "pending"
                    }
                    add(
                        MerchantSubscription(
                            email = email,
                            tier = parsedTier,
                            verified = verifiedBool,
                            updatedAtMillis = obj.optLong("updatedAt", System.currentTimeMillis()),
                            expiresAtMillis = obj.optLong("expiresAt", 0L),
                            userId = userId,
                            recordedInManual = obj.optBoolean("recordedInManual", false),
                            status = parsedStatus,
                            paidPoints = obj.optLong("paidPoints", parsedTier.pointsCost)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun persistSubscriptions(list: List<MerchantSubscription>) {
        val arr = JSONArray()
        list.forEach { sub ->
            arr.put(
                JSONObject().apply {
                    put("email", sub.email)
                    put("userId", sub.userId)
                    put("tier", sub.tier.storageKey)
                    put("verified", sub.verified)
                    put("updatedAt", sub.updatedAtMillis)
                    put("expiresAt", sub.expiresAtMillis)
                    put("recordedInManual", sub.recordedInManual)
                    put("status", sub.status)
                    put("paidPoints", sub.paidPoints)
                }
            )
        }
        prefs.edit().putString(KEY_SUBSCRIPTIONS, arr.toString()).apply()
    }

    private fun loadTransfers(): List<CommissionTransfer> {
        val raw = prefs.getString(KEY_TRANSFERS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    add(
                        CommissionTransfer(
                            id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                            senderName = obj.optString("senderName"),
                            userEmail = obj.optString("userEmail"),
                            amountSar = obj.optLong("amountSar", 0L),
                            listingSerial = obj.optString("listingSerial"),
                            note = obj.optString("note"),
                            status = obj.optString("status", "pending"),
                            createdAtMillis = obj.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun persistTransfers(list: List<CommissionTransfer>) {
        val arr = JSONArray()
        list.forEach { tr ->
            arr.put(
                JSONObject().apply {
                    put("id", tr.id)
                    put("senderName", tr.senderName)
                    put("userEmail", tr.userEmail)
                    put("amountSar", tr.amountSar)
                    put("listingSerial", tr.listingSerial)
                    put("note", tr.note)
                    put("status", tr.status)
                    put("createdAt", tr.createdAtMillis)
                }
            )
        }
        prefs.edit().putString(KEY_TRANSFERS, arr.toString()).apply()
    }

    companion object {
        private const val PREFS_NAME = "haraj_monetization"
        private const val KEY_ADS_ENABLED = "ads_enabled"
        private const val KEY_BANNER_ID = "banner_ad_unit_id"
        private const val KEY_INTERSTITIAL_ID = "interstitial_ad_unit_id"
        private const val KEY_REWARDED_ID = "rewarded_ad_unit_id"
        private const val KEY_SUBSCRIPTIONS = "merchant_subscriptions_json"
        private const val KEY_TRANSFERS = "commission_transfers_json"
        private const val KEY_MANUAL_POINTS_SAR = "owner_manual_points_sar"
        private const val KEY_MANUAL_SUBS_SAR = "owner_manual_subs_sar"
        private const val KEY_MANUAL_COMM_SAR = "owner_manual_comm_sar"
        private const val KEY_EARNINGS_RESET_CUTOFF = "owner_earnings_reset_cutoff_ms"

        fun computeOwnerEarningsSummary(
            subscriptions: List<MerchantSubscription>,
            transfers: List<CommissionTransfer>,
            manual: ManualOwnerEarnings
        ): OwnerEarningsSummary {
            val autoSubs = subscriptions
                .filter { !it.recordedInManual && it.updatedAtMillis >= manual.resetCutoffMillis }
                .sumOf { it.tier.priceSarPerMonth.toLong() }
            val autoCommissions = transfers
                .filter { it.status == "approved" && it.createdAtMillis >= manual.resetCutoffMillis }
                .sumOf { it.amountSar }
            return OwnerEarningsSummary(
                pointsRechargeSar = manual.pointsRechargeSar,
                subscriptionsSar = autoSubs + manual.subscriptionsSar,
                commissionsSar = autoCommissions + manual.commissionsSar
            )
        }

        @Volatile
        private var instance: MonetizationManager? = null

        fun getInstance(context: Context): MonetizationManager {
            return instance ?: synchronized(this) {
                instance ?: MonetizationManager(context).also { instance = it }
            }
        }
    }
}
