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
import com.example.data.HarajAdminConfig
import com.example.data.WalletPackage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ConcurrentHashMap

data class VerifiedPlayPurchase(
    val walletPackage: WalletPackage,
    val productId: String,
    val orderId: String,
    val purchaseToken: String,
    val purchaseTimeMs: Long
)

/**
 * Official Google Play Billing Library (9.x) manager for consumable gold coin packages.
 *
 * Security & Policy:
 * - Zero manual card inputs or mock payment successes.
 * - A purchase callback is ONLY dispatched when Google Play returns BillingResponseCode.OK
 *   with Purchase.PurchaseState.PURCHASED and consumption succeeds.
 * - For production hardening, verify purchaseToken on a backend Cloud Function via the
 *   Google Play Developer API before crediting wallet balances server-side.
 */
class GooglePlayBillingManager(
    context: Context,
    private val onPurchaseVerified: (VerifiedPlayPurchase) -> Unit,
    private val onMessage: (String) -> Unit
) {
    companion object {
        private const val TAG = "PlayBilling"
    }

    private val appContext = context.applicationContext
    private val productDetailsCache = ConcurrentHashMap<String, ProductDetails>()
    private val handledTokens = ConcurrentHashMap.newKeySet<String>()

    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    private val _isProcessing = MutableStateFlow(false)
    val isProcessing: StateFlow<Boolean> = _isProcessing.asStateFlow()

    @Volatile
    private var pendingPackage: WalletPackage? = null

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
                    queryAllCoinProducts()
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

    private fun queryAllCoinProducts(onFinished: (() -> Unit)? = null) {
        if (!billingClient.isReady) {
            onFinished?.invoke()
            return
        }
        val productList = HarajAdminConfig.WALLET_PACKAGES.map { pack ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(pack.productId)
                .setProductType(BillingClient.ProductType.INAPP)
                .build()
        }
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(productList)
            .build()

        billingClient.queryProductDetailsAsync(params) { billingResult, queryProductDetailsResult ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                val list = queryProductDetailsResult.productDetailsList
                list.forEach { details ->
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
        if (activity == null) {
            onMessage("تعذر فتح نافذة الدفع الرسمية حالياً.")
            return
        }
        if (_isProcessing.value) return
        _isProcessing.value = true
        pendingPackage = pack

        if (!billingClient.isReady) {
            startConnection(
                onConnected = {
                    queryAllCoinProducts {
                        launchWithCachedProduct(activity, pack)
                    }
                }
            )
            // If connection fails synchronously or stays unready, notify after brief check
            activity.window?.decorView?.postDelayed({
                if (!billingClient.isReady && _isProcessing.value) {
                    _isProcessing.value = false
                    onMessage("خدمة Google Play Billing غير متاحة حالياً على هذا الجهاز أو المتجر.")
                }
            }, 3500L)
            return
        }

        val cached = productDetailsCache[pack.productId]
        if (cached != null) {
            launchFlow(activity, cached)
        } else {
            queryAllCoinProducts {
                launchWithCachedProduct(activity, pack)
            }
        }
    }

    private fun launchWithCachedProduct(activity: Activity, pack: WalletPackage) {
        val details = productDetailsCache[pack.productId]
        if (details == null) {
            _isProcessing.value = false
            onMessage(
                "الباقة (${pack.productId}) غير مفعّلة بعد في Google Play Console. أضف معرفات الباقات لتفعيل الدفع الفوري، أو استخدم التواصل عبر واتساب."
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
                val matchedPackage = HarajAdminConfig.WALLET_PACKAGES.firstOrNull { it.productId == productId }
                    ?: pendingPackage
                if (matchedPackage == null) {
                    handledTokens.remove(token)
                    _isProcessing.value = false
                    onMessage("تم استلام الدفع لكن لم يُعثر على الباقة المطابقة ($productId).")
                    return
                }

                val consumeParams = ConsumeParams.newBuilder()
                    .setPurchaseToken(token)
                    .build()

                billingClient.consumeAsync(consumeParams) { consumeResult, _ ->
                    _isProcessing.value = false
                    if (consumeResult.responseCode == BillingClient.BillingResponseCode.OK) {
                        val verified = VerifiedPlayPurchase(
                            walletPackage = matchedPackage,
                            productId = productId.ifBlank { matchedPackage.productId },
                            orderId = purchase.orderId.orEmpty(),
                            purchaseToken = token,
                            purchaseTimeMs = purchase.purchaseTime
                        )
                        onPurchaseVerified(verified)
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
