package com.example.core

import android.app.Activity
import android.content.Context
import android.util.Log
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.ConsumeParams
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.example.data.BANNER_PRICE_SAR
import com.example.data.HarajAdminConfig
import com.example.data.PIN_PRICE_SAR
import com.example.data.PlayProductIds
import com.example.data.WalletPackage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ConcurrentHashMap

sealed interface PlayPurchaseTarget {
    val productId: String
    val label: String
    val priceSar: Long
    val pointsAwarded: Long

    data class WalletCoins(val pack: WalletPackage) : PlayPurchaseTarget {
        override val productId: String = pack.productId
        override val label: String = pack.label
        override val priceSar: Long = pack.priceSar.toLong()
        override val pointsAwarded: Long = pack.points
    }

    data class VipSubscription(val tier: SubscriptionTier) : PlayPurchaseTarget {
        override val productId: String = tier.playProductId()
        override val label: String = tier.titleAr
        override val priceSar: Long = tier.priceSarPerMonth.toLong()
        override val pointsAwarded: Long = 0L
    }

    data class PinListing(
        val listingId: String?,
        val listingTitle: String
    ) : PlayPurchaseTarget {
        override val productId: String = PlayProductIds.PIN_AD
        override val label: String = "تثبيت إعلان: ${listingTitle.ifBlank { "إعلان جديد" }}"
        override val priceSar: Long = PIN_PRICE_SAR.toLong()
        override val pointsAwarded: Long = 0L
    }

    data class BannerBooking(
        val title: String,
        val subtitle: String,
        val imageKey: String,
        val imageUrl: String,
        val targetUrl: String,
        val themeKey: String
    ) : PlayPurchaseTarget {
        override val productId: String = PlayProductIds.BANNER_AD
        override val label: String = "حجز بنر إعلاني: ${title.take(40)}"
        override val priceSar: Long = BANNER_PRICE_SAR.toLong()
        override val pointsAwarded: Long = 0L
    }

    data class CommissionSettlement(
        val amountSar: Long,
        val senderName: String,
        val listingSerial: String,
        val note: String,
        val ratePercentLabel: String = "2.5%"
    ) : PlayPurchaseTarget {
        override val productId: String = PlayProductIds.COMMISSION_PAYMENT
        override val label: String = "سداد عمولة $ratePercentLabel ($amountSar ر.س)"
        override val priceSar: Long = amountSar.coerceAtLeast(1L)
        override val pointsAwarded: Long = 0L
    }
}

data class VerifiedPlayPurchase(
    val target: PlayPurchaseTarget,
    val productId: String,
    val orderId: String,
    val purchaseToken: String,
    val purchaseTimeMs: Long
)

/**
 * Unified Google Play Billing Library (9.x) manager for:
 * - Gold coin wallet packages (haraj_coins_50 .. haraj_coins_3000)
 * - VIP merchant tiers (haraj_vip_silver, haraj_vip_gold, haraj_vip_showroom)
 * - Direct listing pin (haraj_pin_ad)
 * - Home promo banner booking (haraj_banner_ad)
 * - Commission settlement (haraj_commission_payment)
 *
 * Security & Policy:
 * - Zero manual card inputs or mock payment successes.
 * - A purchase callback is ONLY dispatched when Google Play returns BillingResponseCode.OK
 *   with Purchase.PurchaseState.PURCHASED and consumption succeeds.
 */
class GooglePlayBillingManager(
    context: Context,
    private val onPurchaseVerified: (VerifiedPlayPurchase) -> Unit,
    private val onMessage: (String) -> Unit
) {
    companion object {
        private const val TAG = "PlayBilling"

        val ALL_INAPP_PRODUCT_IDS: List<String> = buildList {
            addAll(HarajAdminConfig.WALLET_PACKAGES.map { it.productId })
            add(PlayProductIds.VIP_SILVER)
            add(PlayProductIds.VIP_GOLD)
            add(PlayProductIds.VIP_SHOWROOM)
            add(PlayProductIds.PIN_AD)
            add(PlayProductIds.BANNER_AD)
            add(PlayProductIds.COMMISSION_PAYMENT)
        }.distinct()
    }

    private val appContext = context.applicationContext
    private val productDetailsCache = ConcurrentHashMap<String, ProductDetails>()
    private val handledTokens = ConcurrentHashMap.newKeySet<String>()

    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    private val _isProcessing = MutableStateFlow(false)
    val isProcessing: StateFlow<Boolean> = _isProcessing.asStateFlow()

    @Volatile
    private var pendingTarget: PlayPurchaseTarget? = null

    private val purchasesUpdatedListener = PurchasesUpdatedListener { billingResult, purchases ->
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                if (purchases.isNullOrEmpty()) {
                    _isProcessing.value = false
                    onMessage("لم يتم استلام تأكيد الشراء من Google Play.")
                    return@PurchasesUpdatedListener
                }
                purchases.forEach { purchase ->
                    handlePurchase(purchase)
                }
            }

            BillingClient.BillingResponseCode.USER_CANCELED -> {
                _isProcessing.value = false
                onMessage("تم إلغاء عملية الدفع.")
            }

            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
                _isProcessing.value = false
                restoreAndConsumePendingPurchases()
                onMessage("لديك عملية شراء سابقة قيد المعالجة، جاري استعادتها...")
            }

            BillingClient.BillingResponseCode.BILLING_UNAVAILABLE -> {
                _isProcessing.value = false
                onMessage("خدمة الدفع عبر Google Play غير متوفرة على هذا الجهاز حالياً.")
            }

            else -> {
                _isProcessing.value = false
                val detail = billingResult.debugMessage.takeIf { it.isNotBlank() } ?: "رمز ${billingResult.responseCode}"
                Log.w(TAG, "Purchase failed: $detail")
                onMessage("تعذر إتمام الدفع عبر Google Play ($detail).")
            }
        }
    }

    private val billingClient: BillingClient = BillingClient.newBuilder(appContext)
        .setListener(purchasesUpdatedListener)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .build()
        )
        .build()

    fun startConnection(onConnected: (() -> Unit)? = null) {
        if (billingClient.isReady) {
            _isReady.value = true
            onConnected?.invoke()
            return
        }
        billingClient.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(billingResult: BillingResult) {
                if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                    _isReady.value = true
                    queryAllProducts()
                    restoreAndConsumePendingPurchases()
                    onConnected?.invoke()
                } else {
                    _isReady.value = false
                    Log.w(TAG, "Billing setup failed: ${billingResult.responseCode} ${billingResult.debugMessage}")
                }
            }

            override fun onBillingServiceDisconnected() {
                _isReady.value = false
                Log.w(TAG, "Billing service disconnected.")
            }
        })
    }

    private fun queryAllProducts(onFinished: (() -> Unit)? = null) {
        if (!billingClient.isReady) {
            onFinished?.invoke()
            return
        }
        val productList = ALL_INAPP_PRODUCT_IDS.map { productId ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(productId)
                .setProductType(BillingClient.ProductType.INAPP)
                .build()
        }
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(productList)
            .build()

        billingClient.queryProductDetailsAsync(params) { billingResult, queryProductDetailsResult ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                queryProductDetailsResult.productDetailsList.forEach { details ->
                    productDetailsCache[details.productId] = details
                }
                if (queryProductDetailsResult.unfetchedProductList.isNotEmpty()) {
                    Log.w(
                        TAG,
                        "Unfetched Play products: ${queryProductDetailsResult.unfetchedProductList.map { it.productId }}"
                    )
                }
            } else {
                Log.w(TAG, "Failed to query products: ${billingResult.responseCode} ${billingResult.debugMessage}")
            }
            onFinished?.invoke()
        }
    }

    fun launchPurchase(activity: Activity?, pack: WalletPackage) {
        launchTargetPurchase(activity, PlayPurchaseTarget.WalletCoins(pack))
    }

    fun launchTargetPurchase(activity: Activity?, target: PlayPurchaseTarget) {
        if (activity == null) {
            onMessage("تعذر فتح نافذة الدفع الرسمية حالياً.")
            return
        }
        if (target.productId.isBlank()) {
            onMessage("الباقة غير صالحة للدفع المباشر.")
            return
        }
        if (_isProcessing.value) return
        _isProcessing.value = true
        pendingTarget = target

        if (!billingClient.isReady) {
            startConnection(
                onConnected = {
                    queryAllProducts {
                        launchWithCachedProduct(activity, target)
                    }
                }
            )
            activity.window?.decorView?.postDelayed({
                if (!billingClient.isReady && _isProcessing.value) {
                    _isProcessing.value = false
                    onMessage("خدمة Google Play Billing غير متاحة حالياً على هذا الجهاز أو المتجر.")
                }
            }, 3500L)
            return
        }

        val cached = productDetailsCache[target.productId]
        if (cached != null) {
            launchFlow(activity, cached)
        } else {
            queryAllProducts {
                launchWithCachedProduct(activity, target)
            }
        }
    }

    private fun launchWithCachedProduct(activity: Activity, target: PlayPurchaseTarget) {
        val details = productDetailsCache[target.productId]
        if (details == null) {
            _isProcessing.value = false
            onMessage(
                "المنتج (${target.productId}) غير مفعّل بعد في Google Play Console. أضف معرف المنتج لتفعيل الدفع المباشر بالبطاقة، أو ادفع بالعملات الذهبية."
            )
            return
        }
        launchFlow(activity, details)
    }

    private fun launchFlow(activity: Activity, productDetails: ProductDetails) {
        val productDetailsParams = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(productDetails)
            .build()
        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productDetailsParams))
            .build()

        val result = billingClient.launchBillingFlow(activity, flowParams)
        if (result.responseCode != BillingClient.BillingResponseCode.OK) {
            _isProcessing.value = false
            Log.w(TAG, "launchBillingFlow error: ${result.responseCode} ${result.debugMessage}")
            onMessage("تعذر بدء عملية الدفع عبر Google Play (${result.responseCode}).")
        }
    }

    private fun resolveTarget(productId: String): PlayPurchaseTarget? {
        val pending = pendingTarget
        if (pending != null && pending.productId == productId) return pending
        HarajAdminConfig.WALLET_PACKAGES.firstOrNull { it.productId == productId }?.let {
            return PlayPurchaseTarget.WalletCoins(it)
        }
        return when (productId) {
            PlayProductIds.VIP_SILVER -> PlayPurchaseTarget.VipSubscription(SubscriptionTier.SILVER)
            PlayProductIds.VIP_GOLD -> PlayPurchaseTarget.VipSubscription(SubscriptionTier.GOLD)
            PlayProductIds.VIP_SHOWROOM -> PlayPurchaseTarget.VipSubscription(SubscriptionTier.SHOWROOM)
            PlayProductIds.PIN_AD -> PlayPurchaseTarget.PinListing(null, "إعلان")
            PlayProductIds.COMMISSION_PAYMENT -> PlayPurchaseTarget.CommissionSettlement(0L, "", "", "")
            else -> null
        }
    }

    private fun handlePurchase(purchase: Purchase) {
        when (purchase.purchaseState) {
            Purchase.PurchaseState.PENDING -> {
                _isProcessing.value = false
                onMessage("عملية الدفع معلقة لدى Google Play حتى يتم التأكيد النهائي.")
            }

            Purchase.PurchaseState.PURCHASED -> {
                val token = purchase.purchaseToken
                if (token.isBlank() || !handledTokens.add(token)) {
                    _isProcessing.value = false
                    return
                }
                val productId = purchase.products.firstOrNull().orEmpty()
                val matchedTarget = resolveTarget(productId)
                if (matchedTarget == null) {
                    handledTokens.remove(token)
                    _isProcessing.value = false
                    onMessage("تم استلام الدفع لكن لم يُعثر على الخدمة المطابقة ($productId).")
                    return
                }

                val consumeParams = ConsumeParams.newBuilder()
                    .setPurchaseToken(token)
                    .build()

                billingClient.consumeAsync(consumeParams) { consumeResult, _ ->
                    _isProcessing.value = false
                    if (consumeResult.responseCode == BillingClient.BillingResponseCode.OK) {
                        onPurchaseVerified(
                            VerifiedPlayPurchase(
                                target = matchedTarget,
                                productId = productId.ifBlank { matchedTarget.productId },
                                orderId = purchase.orderId.orEmpty(),
                                purchaseToken = token,
                                purchaseTimeMs = purchase.purchaseTime
                            )
                        )
                    } else {
                        handledTokens.remove(token)
                        Log.w(TAG, "consumeAsync failed: ${consumeResult.responseCode} ${consumeResult.debugMessage}")
                        onMessage("تمت العملية لكن تعذر تأكيدها مع Google Play (${consumeResult.responseCode}).")
                    }
                }
            }

            else -> {
                _isProcessing.value = false
            }
        }
    }

    private fun restoreAndConsumePendingPurchases() {
        if (!billingClient.isReady) return
        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.INAPP)
            .build()
        billingClient.queryPurchasesAsync(params) { billingResult, purchases ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                purchases.filter { it.purchaseState == Purchase.PurchaseState.PURCHASED }
                    .forEach { handlePurchase(it) }
            }
        }
    }

    fun release() {
        _isReady.value = false
        runCatching {
            if (billingClient.isReady) {
                billingClient.endConnection()
            }
        }
    }
}
