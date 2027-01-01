package com.example.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.core.AdMobDefaults
import com.example.ui.theme.HarajBlue
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback

private const val TAG = "HarajAdMob"

fun initMobileAdsSafely(context: Context) {
    runCatching {
        MobileAds.initialize(context.applicationContext) { status ->
            Log.d(TAG, "MobileAds initialized: ${status.adapterStatusMap.keys}")
        }
    }.onFailure { e ->
        Log.w(TAG, "MobileAds init skipped: ${e.message}")
    }
}

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Clean Google AdMob Banner container with graceful fallback card when loading, offline, or in preview.
 */
@Composable
fun HarajBannerAd(
    adUnitId: String,
    adsEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    if (!adsEnabled) return

    val isPreview = LocalInspectionMode.current
    val resolvedId = remember(adUnitId) { adUnitId.trim().ifBlank { AdMobDefaults.TEST_BANNER_ID } }
    var isAdLoaded by remember(resolvedId) { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.7.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
            .fillMaxWidth()
            .testTag("admob_banner_container")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "إعلان تجريبي • AdMob",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                    )
                }
                Text(
                    text = "Google AdMob",
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                contentAlignment = Alignment.Center
            ) {
                if (!isAdLoaded) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Campaign,
                            contentDescription = null,
                            tint = HarajBlue,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "مساحة إعلانية • Google AdMob (حراج الأحساء)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (!isPreview) {
                    AndroidView(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        factory = { ctx ->
                            AdView(ctx).apply {
                                setAdSize(AdSize.BANNER)
                                this.adUnitId = resolvedId
                                adListener = object : AdListener() {
                                    override fun onAdLoaded() {
                                        isAdLoaded = true
                                    }

                                    override fun onAdFailedToLoad(error: LoadAdError) {
                                        isAdLoaded = false
                                        Log.d(TAG, "Banner failed: ${error.message}")
                                    }
                                }
                                runCatching {
                                    loadAd(AdRequest.Builder().build())
                                }.onFailure {
                                    isAdLoaded = false
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}

class InterstitialAdController(
    private val context: Context,
    private val adUnitId: String,
    private val adsEnabled: Boolean
) {
    private var interstitialAd: InterstitialAd? = null
    private var isLoading = false
    private var detailViewsCount = 0

    fun load() {
        if (!adsEnabled || isLoading || interstitialAd != null) return
        val unitId = adUnitId.trim().ifBlank { AdMobDefaults.TEST_INTERSTITIAL_ID }
        isLoading = true
        runCatching {
            InterstitialAd.load(
                context.applicationContext,
                unitId,
                AdRequest.Builder().build(),
                object : InterstitialAdLoadCallback() {
                    override fun onAdLoaded(ad: InterstitialAd) {
                        isLoading = false
                        interstitialAd = ad
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        isLoading = false
                        interstitialAd = null
                        Log.d(TAG, "Interstitial failed: ${error.message}")
                    }
                }
            )
        }.onFailure {
            isLoading = false
            interstitialAd = null
        }
    }

    fun showIfReady(activity: Activity?, onAfter: () -> Unit = {}) {
        if (!adsEnabled || activity == null) {
            onAfter()
            return
        }
        val ad = interstitialAd
        if (ad == null) {
            load()
            onAfter()
            return
        }
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                interstitialAd = null
                load()
                onAfter()
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                interstitialAd = null
                load()
                onAfter()
            }
        }
        interstitialAd = null
        runCatching { ad.show(activity) }.onFailure {
            load()
            onAfter()
        }
    }

    fun onListingDetailViewed(activity: Activity?) {
        if (!adsEnabled) return
        detailViewsCount += 1
        if (detailViewsCount % AdMobDefaults.INTERSTITIAL_VIEW_INTERVAL == 0) {
            showIfReady(activity)
        } else if (interstitialAd == null) {
            load()
        }
    }
}

@Composable
fun rememberInterstitialAdController(
    context: Context,
    adUnitId: String,
    adsEnabled: Boolean
): InterstitialAdController {
    val controller = remember(adUnitId, adsEnabled) {
        InterstitialAdController(context.applicationContext, adUnitId, adsEnabled)
    }
    DisposableEffect(controller) {
        controller.load()
        onDispose {}
    }
    return controller
}

class RewardedAdController(
    private val context: Context,
    private val adUnitId: String,
    private val adsEnabled: Boolean,
    private val onReadyChanged: (Boolean) -> Unit
) {
    private var rewardedAd: RewardedAd? = null
    private var isLoading = false

    fun load() {
        if (!adsEnabled || isLoading || rewardedAd != null) return
        val unitId = adUnitId.trim().ifBlank { AdMobDefaults.TEST_REWARDED_ID }
        isLoading = true
        runCatching {
            RewardedAd.load(
                context.applicationContext,
                unitId,
                AdRequest.Builder().build(),
                object : RewardedAdLoadCallback() {
                    override fun onAdLoaded(ad: RewardedAd) {
                        isLoading = false
                        rewardedAd = ad
                        onReadyChanged(true)
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        isLoading = false
                        rewardedAd = null
                        onReadyChanged(false)
                        Log.d(TAG, "Rewarded failed: ${error.message}")
                    }
                }
            )
        }.onFailure {
            isLoading = false
            rewardedAd = null
            onReadyChanged(false)
        }
    }

    fun show(
        activity: Activity?,
        onRewardEarned: () -> Unit,
        onUnavailable: (String) -> Unit
    ) {
        if (!adsEnabled) {
            onUnavailable("الإعلانات متوقفة حالياً من إعدادات الإدارة.")
            return
        }
        val ad = rewardedAd
        if (ad == null || activity == null) {
            load()
            onUnavailable("جاري تجهيز إعلان المكافأة، حاول مرة أخرى خلال لحظات.")
            return
        }
        var earned = false
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                rewardedAd = null
                onReadyChanged(false)
                load()
                if (earned) {
                    onRewardEarned()
                }
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                rewardedAd = null
                onReadyChanged(false)
                load()
                onUnavailable("تعذر عرض الإعلان الآن، حاول مرة أخرى لاحقاً.")
            }
        }
        rewardedAd = null
        onReadyChanged(false)
        runCatching {
            ad.show(activity) {
                earned = true
            }
        }.onFailure {
            load()
            onUnavailable("تعذر فتح الإعلان على هذا الجهاز حالياً.")
        }
    }
}

@Composable
fun rememberRewardedAdController(
    context: Context,
    adUnitId: String,
    adsEnabled: Boolean
): Pair<RewardedAdController, Boolean> {
    var isReady by remember(adUnitId, adsEnabled) { mutableStateOf(false) }
    var refreshTick by remember { mutableIntStateOf(0) }
    val controller = remember(adUnitId, adsEnabled, refreshTick) {
        RewardedAdController(
            context = context.applicationContext,
            adUnitId = adUnitId,
            adsEnabled = adsEnabled,
            onReadyChanged = { isReady = it }
        )
    }
    DisposableEffect(controller) {
        controller.load()
        onDispose {}
    }
    return controller to isReady
}
