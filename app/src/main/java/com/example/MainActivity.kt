package com.example

import android.Manifest
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.AdMobDefaults
import com.example.core.AdminCustomerAlert
import com.example.core.AdminNotificationHelper
import com.example.core.ChatNotificationHelper
import com.example.core.CustomerWelcomeNotificationHelper
import com.example.core.GooglePlayBillingManager
import com.example.core.ListingMediaStore
import com.example.core.MonetizationManager
import com.example.core.OwnerEarningCategory
import com.example.core.PlayPurchaseTarget
import com.example.core.SUBSCRIPTION_DURATION_MS
import com.example.core.SubscriptionNotificationHelper
import com.example.core.SubscriptionTier
import com.example.core.configureAppCheck
import com.example.core.deleteCurrentAuthUserAndClearCredentials
import com.example.core.getConfiguredFirestore
import com.example.core.performSignOut
import com.example.core.reauthenticateGoogleIfNeeded
import com.example.core.toArabicErrorMessage
import com.example.data.AiChatMessage
import com.example.data.AppSettings
import com.example.data.Conversation
import com.example.data.DEFAULT_COMMISSION_RATE
import com.example.data.HarajAdminConfig
import com.example.data.HarajAiRepository
import com.example.data.Listing
import com.example.data.HarajConstants
import com.example.data.HarajRepository
import com.example.data.PendingProfileDraft
import com.example.data.PromoBanner
import com.example.data.formatCommissionPercent
import com.example.ui.HarajViewModel
import com.example.ui.MainTab
import com.example.ui.UiState
import com.example.ui.components.BannerBookingDialog
import com.example.ui.components.ForceUpdateDialog
import com.example.ui.components.HarajDrawerContent
import com.example.ui.components.findActivity
import com.example.ui.components.initMobileAdsSafely
import com.example.ui.components.rememberInterstitialAdController
import com.example.ui.components.rememberRewardedAdController
import com.example.ui.screens.AddListingScreen
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.AiAssistantScreen
import com.example.ui.screens.AboutAppScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChatRoomScreen
import com.example.ui.screens.ChatsScreen
import com.example.ui.screens.CommissionPaymentScreen
import com.example.ui.screens.DeleteAccountRequestScreen
import com.example.ui.screens.EditProfileScreen
import com.example.ui.screens.FavoritesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ListingDetailScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.ProfileWalletScreen
import com.example.ui.screens.PublicSellerProfileScreen
import com.example.ui.screens.SubscriptionsScreen
import com.example.ui.screens.TermsPrivacyScreen
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.HarajAlAhsaTheme
import com.example.ui.theme.HarajBlue
import com.example.ui.theme.HarajBlueDark
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

private const val PREFS_NAME = "haraj_prefs"
private const val KEY_THEME_MODE = "theme_mode"
private const val KEY_VERIFIED_PREFIX = "verified_"

sealed interface AppOverlay {
    data object None : AppOverlay
    data object AddListing : AppOverlay
    data class ListingDetail(val listingId: String) : AppOverlay
    data class ChatRoom(
        val conversationId: String,
        val returnToAdmin: Boolean = false,
        val initialConversation: Conversation? = null
    ) : AppOverlay
    data object AiAssistant : AppOverlay
    data object AdminPanel : AppOverlay
    data object Subscriptions : AppOverlay
    data object CommissionPayment : AppOverlay
    data object EditProfile : AppOverlay
    data object TermsPrivacy : AppOverlay
    data object AboutApp : AppOverlay
    data object DeleteAccountRequest : AppOverlay
    data class PublicSeller(
        val sellerKey: String,
        val sellerName: String,
        val sellerDistrict: String,
        val isVerified: Boolean,
        val returnListingId: String? = null
    ) : AppOverlay
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // MUST run before setContent, ViewModels, or any Firebase call
        configureAppCheck(this, intent)

        // Enable Firestore offline persistence upfront before any listeners attach
        getConfiguredFirestore(this)

        // Initialize Google Mobile Ads SDK safely
        initMobileAdsSafely(this)

        // Create high-importance notification channels with sound & vibration at startup
        AdminNotificationHelper.ensureChannel(this)
        SubscriptionNotificationHelper.ensureChannel(this)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(HarajBlue.toArgb()),
            navigationBarStyle = SystemBarStyle.light(Color.White.toArgb(), Color.White.toArgb())
        )

        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val initialTheme = AppThemeMode.fromKey(prefs.getString(KEY_THEME_MODE, AppThemeMode.LIGHT.storageKey))

        setContent {
            var themeMode by remember { mutableStateOf(initialTheme) }
            HarajAlAhsaTheme(themeMode = themeMode) {
                HarajAppRoot(
                    themeMode = themeMode,
                    onChangeTheme = { next ->
                        themeMode = next
                        prefs.edit().putString(KEY_THEME_MODE, next.storageKey).apply()
                    }
                )
            }
        }
    }
}

@Composable
private fun HarajAppRoot(
    themeMode: AppThemeMode,
    onChangeTheme: (AppThemeMode) -> Unit
) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var pendingDraft by remember { mutableStateOf(PendingProfileDraft()) }
    var showAuthOverlay by remember { mutableStateOf(false) }
    var authPromptMessage by remember { mutableStateOf<String?>(null) }
    var bannedNoticeMessage by remember { mutableStateOf<String?>(null) }
    var accountDeletedMessage by remember { mutableStateOf<String?>(null) }

    val rootContext = LocalContext.current
    val startupNotifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(Unit) {
        AdminNotificationHelper.ensureChannel(rootContext)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !AdminNotificationHelper.hasNotificationPermission(rootContext)
        ) {
            startupNotifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
            if (auth.currentUser != null) {
                showAuthOverlay = false
                authPromptMessage = null
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    bannedNoticeMessage?.let { banMsg ->
        AlertDialog(
            onDismissRequest = { bannedNoticeMessage = null },
            title = {
                Text(
                    text = "تم حظر الحساب 🚫",
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFB91C1C)
                )
            },
            text = {
                Text(
                    text = banMsg,
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = { bannedNoticeMessage = null },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFB91C1C),
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("banned_account_dialog_ok")
                ) {
                    Text("حسناً", fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    accountDeletedMessage?.let { deletedMsg ->
        AlertDialog(
            onDismissRequest = { accountDeletedMessage = null },
            title = {
                Text(
                    text = "تم حذف الحساب",
                    fontWeight = FontWeight.Bold,
                    color = HarajBlue
                )
            },
            text = {
                Text(
                    text = deletedMsg,
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = { accountDeletedMessage = null },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = HarajBlue,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("account_deleted_dialog_ok")
                ) {
                    Text("حسناً", fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    val user = currentUser
    if (user == null) {
        if (showAuthOverlay) {
            AuthScreen(
                promptMessage = authPromptMessage,
                onPendingDraftChanged = { pendingDraft = it },
                onAuthSuccess = {
                    currentUser = Firebase.auth.currentUser
                    showAuthOverlay = false
                    authPromptMessage = null
                },
                onContinueAsGuest = {
                    showAuthOverlay = false
                    authPromptMessage = null
                }
            )
        } else {
            HarajGuestShell(
                themeMode = themeMode,
                onChangeTheme = onChangeTheme,
                onRequireAuth = { reason ->
                    authPromptMessage = reason
                    showAuthOverlay = true
                }
            )
        }
    } else {
        key(user.uid) {
            HarajMainShell(
                currentUserId = user.uid,
                userEmail = user.email,
                initialDraft = pendingDraft,
                themeMode = themeMode,
                onChangeTheme = onChangeTheme,
                onDraftConsumed = { pendingDraft = PendingProfileDraft() },
                onBannedDetected = { msg ->
                    showAuthOverlay = false
                    bannedNoticeMessage = msg
                },
                onAccountDeleted = { msg ->
                    showAuthOverlay = false
                    authPromptMessage = null
                    accountDeletedMessage = msg
                }
            )
        }
    }
}

@Composable
private fun HarajGuestShell(
    themeMode: AppThemeMode,
    onChangeTheme: (AppThemeMode) -> Unit,
    onRequireAuth: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val aiRepository = remember { HarajAiRepository() }
    val publicRepo = remember {
        HarajRepository(getConfiguredFirestore(context))
    }
    val monetization = remember { MonetizationManager.getInstance(context) }
    val adConfig by monetization.adConfig.collectAsStateWithLifecycle()
    val interstitialController = rememberInterstitialAdController(
        context = context,
        adUnitId = adConfig.effectiveInterstitialId(),
        adsEnabled = adConfig.adsEnabled
    )

    var remoteBanners by remember { mutableStateOf<List<PromoBanner>>(emptyList()) }
    var guestRemoteListings by remember { mutableStateOf<List<Listing>>(emptyList()) }
    var isRefreshingGuest by remember { mutableStateOf(false) }
    var appSettings by remember { mutableStateOf<AppSettings?>(null) }
    var commissionRate by remember { mutableDoubleStateOf(DEFAULT_COMMISSION_RATE) }

    LaunchedEffect(publicRepo) {
        launch {
            publicRepo.observeBanners()
                .catch { emit(emptyList()) }
                .collect { remoteBanners = it }
        }
        launch {
            publicRepo.observeAppSettings()
                .catch { emit(null) }
                .collect { appSettings = it }
        }
        launch {
            publicRepo.observeCommissionRate()
                .catch { emit(DEFAULT_COMMISSION_RATE) }
                .collect { commissionRate = it }
        }
    }

    val displayBanners = remember(remoteBanners) {
        val active = remoteBanners.filter { it.active }
        if (active.isNotEmpty()) active else HarajConstants.DEFAULT_PROMO_BANNERS
    }

    val requiresForceUpdate = appSettings != null && (appSettings?.minVersion ?: 1L) > BuildConfig.VERSION_CODE
    if (requiresForceUpdate) {
        appSettings?.let { ForceUpdateDialog(settings = it) }
    }

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("الكل") }
    var selectedDistrict by remember { mutableStateOf("كل الأحياء") }
    var selectedSortMode by remember { mutableStateOf("default") }
    var nearbyOnly by remember { mutableStateOf(false) }
    var overlay by remember { mutableStateOf<AppOverlay>(AppOverlay.None) }
    var activeGuestTab by remember { mutableStateOf(MainTab.HOME) }

    // Guest AI Assistant state
    var aiMessages by remember {
        mutableStateOf(
            listOf(
                AiChatMessage(
                    id = "guest_welcome",
                    isUser = false,
                    text = "حياك الله في حراج الأحساء! أقدر أساعدك في تسعير سيارتك أو عقارك في الهفوف والمبرز والعيون، أو حساب عمولة 2.5%."
                )
            )
        )
    }
    var aiStreamingText by remember { mutableStateOf("") }
    var aiBusy by remember { mutableStateOf(false) }
    var aiError by remember { mutableStateOf<String?>(null) }
    var bidAdviceText by remember { mutableStateOf("") }
    var bidAdviceBusy by remember { mutableStateOf(false) }
    var bidAdviceError by remember { mutableStateOf<String?>(null) }

    val filteredGuestListings by remember {
        derivedStateOf {
            val q = searchQuery.trim().lowercase()
            val allGuestItems = if (guestRemoteListings.isNotEmpty()) {
                val remoteIds = guestRemoteListings.mapTo(mutableSetOf()) { it.id }
                guestRemoteListings + HarajConstants.GUEST_CATALOG_LISTINGS.filter { it.id !in remoteIds }
            } else {
                HarajConstants.GUEST_CATALOG_LISTINGS
            }
            val base = allGuestItems.filter { item ->
                val matchesCat = selectedCategory == "الكل" || item.category == selectedCategory
                val matchesDist = selectedDistrict == "كل الأحياء" || item.district == selectedDistrict
                val matchesQuery = q.isEmpty() ||
                    item.title.lowercase().contains(q) ||
                    item.description.lowercase().contains(q) ||
                    item.district.lowercase().contains(q) ||
                    item.category.lowercase().contains(q)
                matchesCat && matchesDist && matchesQuery
            }
            when (selectedSortMode) {
                "price_low" -> base.sortedBy { if (it.price <= 0L) Long.MAX_VALUE else it.price }
                "price_high" -> base.sortedByDescending { it.price }
                else -> base
            }
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = overlay is AppOverlay.None,
        drawerContent = {
            HarajDrawerContent(
                profile = null,
                userEmail = null,
                isGuest = true,
                isAdmin = false,
                isVerifiedMember = false,
                themeMode = themeMode,
                walletPoints = 0L,
                commissionRate = commissionRate,
                onChangeTheme = onChangeTheme,
                onOpenProfile = {
                    scope.launch { drawerState.close() }
                    onRequireAuth("سجّل دخولك للوصول إلى ملفك الشخصي ومحفظتك.")
                },
                onOpenAdminPanel = {},
                onAddOfferClick = {
                    scope.launch { drawerState.close() }
                    onRequireAuth("سجّل دخولك لإضافة عرض جديد في حراج الأحساء.")
                },
                onOpenWallet = {
                    scope.launch { drawerState.close() }
                    onRequireAuth("سجّل دخولك لإدارة محفظتك والحصول على 50 عملة ذهبية ترحيبية 🎁.")
                },
                onOpenFavorites = {
                    scope.launch { drawerState.close() }
                    onRequireAuth("سجّل دخولك لعرض وحفظ قائمة المفضلة.")
                },
                onOpenSubscriptions = {
                    scope.launch { drawerState.close() }
                    overlay = AppOverlay.Subscriptions
                },
                onOpenCommissionPayment = {
                    scope.launch { drawerState.close() }
                    overlay = AppOverlay.CommissionPayment
                },
                onVerifyAccountToggle = {},
                onOpenTermsPrivacy = {
                    scope.launch { drawerState.close() }
                    overlay = AppOverlay.TermsPrivacy
                },
                onOpenDeleteAccountRequest = {
                    scope.launch { drawerState.close() }
                    overlay = AppOverlay.DeleteAccountRequest
                },
                onOpenAboutApp = {
                    scope.launch { drawerState.close() }
                    overlay = AppOverlay.AboutApp
                },
                onRequestAuth = { msg ->
                    scope.launch { drawerState.close() }
                    onRequireAuth(msg)
                },
                onSignOutConfirmed = {}
            )
        }
    ) {
        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0)
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when (val current = overlay) {
                    is AppOverlay.ListingDetail -> {
                        val listing = HarajConstants.GUEST_CATALOG_LISTINGS.firstOrNull { it.id == current.listingId }
                        if (listing != null) {
                            ListingDetailScreen(
                                listing = listing,
                                currentUserId = "",
                                isGuest = true,
                                isFavorite = false,
                                replies = emptyList(),
                                isBusy = false,
                                commissionRate = commissionRate,
                                bidAdviceText = bidAdviceText,
                                bidAdviceBusy = bidAdviceBusy,
                                bidAdviceError = bidAdviceError,
                                adConfig = adConfig,
                                onBack = {
                                    bidAdviceText = ""
                                    bidAdviceError = null
                                    overlay = AppOverlay.None
                                },
                                onViewed = {
                                    interstitialController.onListingDetailViewed(context.findActivity())
                                },
                                onRequireAuth = onRequireAuth,
                                onToggleFavorite = { onRequireAuth("سجّل دخولك لحفظ الإعلان في المفضلة.") },
                                onStartChat = { onRequireAuth("سجّل دخولك لبدء محادثة مباشرة مع البائع.") },
                                onPostReply = { _, _, _ -> onRequireAuth("سجّل دخولك لإضافة رد أو سوم على الإعلان.") },
                                onReportListing = { _, _, _ -> onRequireAuth("سجّل دخولك للإبلاغ عن الإعلان المخالف.") },
                                onRequestBidAdvice = {
                                    scope.launch {
                                        bidAdviceBusy = true
                                        bidAdviceError = null
                                        bidAdviceText = ""
                                        aiRepository.streamBidAdvice(listing, commissionRate) { partial ->
                                            bidAdviceText = partial
                                        }.onFailure { e ->
                                            bidAdviceError = toArabicErrorMessage(e, "تعذر تحليل السعر حالياً.")
                                        }
                                        bidAdviceBusy = false
                                    }
                                },
                                onToggleSold = {},
                                onDeleteListing = {},
                                onOpenSellerProfile = {
                                    overlay = AppOverlay.PublicSeller(
                                        sellerKey = HarajConstants.sellerProfileKey(listing),
                                        sellerName = listing.sellerName,
                                        sellerDistrict = listing.district,
                                        isVerified = listing.verifiedSeller,
                                        returnListingId = listing.id
                                    )
                                }
                            )
                        } else {
                            overlay = AppOverlay.None
                        }
                    }

                    is AppOverlay.PublicSeller -> {
                        val sellerListings = HarajConstants.GUEST_CATALOG_LISTINGS.filter {
                            HarajConstants.sellerProfileKey(it) == current.sellerKey
                        }
                        PublicSellerProfileScreen(
                            sellerKey = current.sellerKey,
                            sellerName = current.sellerName,
                            sellerDistrict = current.sellerDistrict,
                            isVerified = current.isVerified,
                            publicProfile = null,
                            followersCount = 0,
                            isFollowing = false,
                            isOwnProfile = false,
                            isGuest = true,
                            isBusy = false,
                            sellerListings = sellerListings,
                            onBack = {
                                overlay = if (current.returnListingId != null) {
                                    AppOverlay.ListingDetail(current.returnListingId)
                                } else {
                                    AppOverlay.None
                                }
                            },
                            onToggleFollow = {
                                onRequireAuth("سجّل دخولك لمتابعة ${current.sellerName} والبقاء على اطلاع بعروضه الجديدة.")
                            },
                            onListingClick = { clicked ->
                                overlay = AppOverlay.ListingDetail(clicked.id)
                            },
                            onStartChat = {
                                onRequireAuth("سجّل دخولك لبدء محادثة مباشرة مع البائع.")
                            }
                        )
                    }

                    is AppOverlay.AiAssistant -> {
                        AiAssistantScreen(
                            messages = aiMessages,
                            streamingText = aiStreamingText,
                            isBusy = aiBusy,
                            errorMessage = aiError,
                            onBack = { overlay = AppOverlay.None },
                            onSendMessage = { raw ->
                                val clean = raw.trim()
                                if (clean.isNotEmpty() && !aiBusy) {
                                    val snapshot = aiMessages
                                    aiMessages = snapshot + AiChatMessage(UUID.randomUUID().toString(), true, clean)
                                    aiError = null
                                    aiStreamingText = ""
                                    aiBusy = true
                                    scope.launch {
                                        aiRepository.sendAssistantMessage(snapshot, clean, commissionRate) { partial ->
                                            aiStreamingText = partial
                                        }.onSuccess { fullReply ->
                                            aiMessages = aiMessages + AiChatMessage(UUID.randomUUID().toString(), false, fullReply)
                                            aiStreamingText = ""
                                        }.onFailure { e ->
                                            aiStreamingText = ""
                                            aiError = toArabicErrorMessage(e, "تعذر الحصول على رد من المساعد الذكي.")
                                        }
                                        aiBusy = false
                                    }
                                }
                            }
                        )
                    }

                    is AppOverlay.Subscriptions -> {
                        SubscriptionsScreen(
                            currentTier = SubscriptionTier.NONE,
                            userDisplayName = "زائر حراج الأحساء",
                            userEmail = null,
                            walletPoints = 0L,
                            expiresAtMillis = 0L,
                            isGuest = true,
                            isBusy = false,
                            onRequireAuth = onRequireAuth,
                            onBack = { overlay = AppOverlay.None }
                        )
                    }

                    is AppOverlay.CommissionPayment -> {
                        CommissionPaymentScreen(
                            userDisplayName = "زائر حراج الأحساء",
                            userEmail = null,
                            commissionRate = commissionRate,
                            isGuest = true,
                            onRequireAuth = onRequireAuth,
                            onBack = { overlay = AppOverlay.None },
                            onSubmitTransfer = { sender, amount, serial, note ->
                                monetization.submitCommissionTransfer(sender, "", amount, serial, note)
                            }
                        )
                    }

                    is AppOverlay.TermsPrivacy -> {
                        TermsPrivacyScreen(
                            commissionRate = commissionRate,
                            onBack = { overlay = AppOverlay.None },
                            onOpenDeleteAccountRequest = { overlay = AppOverlay.DeleteAccountRequest }
                        )
                    }

                    is AppOverlay.AboutApp -> {
                        AboutAppScreen(
                            onBack = { overlay = AppOverlay.None },
                            onOpenPrivacyPolicy = { overlay = AppOverlay.TermsPrivacy },
                            onOpenDeleteAccountRequest = { overlay = AppOverlay.DeleteAccountRequest }
                        )
                    }

                    is AppOverlay.DeleteAccountRequest -> {
                        DeleteAccountRequestScreen(
                            isGuest = true,
                            onBack = { overlay = AppOverlay.None }
                        )
                    }

                    else -> {
                        when (activeGuestTab) {
                            MainTab.NOTIFICATIONS -> NotificationsScreen(
                                walletLogs = emptyList(),
                                isGuest = true,
                                onOpenDrawer = { scope.launch { drawerState.open() } }
                            )
                            else -> HomeScreen(
                                searchQuery = searchQuery,
                                selectedCategory = selectedCategory,
                                selectedDistrict = selectedDistrict,
                                listingsState = UiState.Success(filteredGuestListings),
                                walletPoints = 0L,
                                isGuest = true,
                                banners = displayBanners,
                                adConfig = adConfig,
                                selectedSortMode = selectedSortMode,
                                nearbyOnly = nearbyOnly,
                                onSearchQueryChanged = { searchQuery = it },
                                onCategorySelected = { selectedCategory = it },
                                onDistrictSelected = {
                                    selectedDistrict = it
                                    nearbyOnly = false
                                },
                                onSortModeSelected = { selectedSortMode = it },
                                onToggleNearby = {
                                    nearbyOnly = !nearbyOnly
                                    selectedDistrict = if (nearbyOnly) "الهفوف" else "كل الأحياء"
                                },
                                onOpenDrawer = { scope.launch { drawerState.open() } },
                                onListingClick = { item ->
                                    bidAdviceText = ""
                                    bidAdviceError = null
                                    overlay = AppOverlay.ListingDetail(item.id)
                                },
                                onOpenAiAssistant = { overlay = AppOverlay.AiAssistant },
                                onOpenWallet = {
                                    onRequireAuth("سجّل دخولك للوصول إلى حسابك ومحفظتك والحصول على 50 عملة ذهبية ترحيبية 🎁.")
                                },
                                onOpenNotifications = { activeGuestTab = MainTab.NOTIFICATIONS },
                                onOpenBannerBooking = {
                                    onRequireAuth("سجّل دخولك أولاً لحجز بنرك الإعلاني في الصفحة الرئيسية.")
                                },
                                isRefreshing = isRefreshingGuest,
                                onOpenAboutApp = { overlay = AppOverlay.AboutApp },
                                onOpenPrivacyPolicy = { overlay = AppOverlay.TermsPrivacy },
                                onOpenDeleteAccountRequest = { overlay = AppOverlay.DeleteAccountRequest },
                                onRefresh = {
                                    if (!isRefreshingGuest) {
                                        scope.launch {
                                            isRefreshingGuest = true
                                            publicRepo.refreshListingsAndBannersFromServer()
                                                .onSuccess { (freshListings, freshBanners) ->
                                                    if (freshListings.isNotEmpty()) guestRemoteListings = freshListings
                                                    if (freshBanners.isNotEmpty()) remoteBanners = freshBanners
                                                    Toast.makeText(context, "تم تحديث أحدث الإعلانات والبنرات بنجاح ✓", Toast.LENGTH_SHORT).show()
                                                }
                                                .onFailure {
                                                    Toast.makeText(context, "تم عرض آخر نسخة محفوظة من الإعلانات.", Toast.LENGTH_SHORT).show()
                                                }
                                            isRefreshingGuest = false
                                        }
                                    }
                                }
                            )
                        }

                        HarajBottomBar(
                            activeTab = activeGuestTab,
                            onSelectTab = { tab ->
                                when (tab) {
                                    MainTab.HOME -> activeGuestTab = MainTab.HOME
                                    MainTab.NOTIFICATIONS -> activeGuestTab = MainTab.NOTIFICATIONS
                                    MainTab.FAVORITES -> onRequireAuth("سجّل دخولك لعرض وحفظ إعلاناتك المفضلة.")
                                    MainTab.CHATS -> onRequireAuth("سجّل دخولك للوصول إلى رسائلك مع البائعين والمشترين.")
                                    MainTab.PROFILE -> onRequireAuth("سجّل دخولك لإدارة حسابك وإعلاناتك ومحفظتك.")
                                }
                            },
                            onAddClick = {
                                onRequireAuth("سجّل دخولك لإضافة عرض جديد في حراج الأحساء وتثبيته في المقدمة.")
                            },
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HarajMainShell(
    currentUserId: String,
    userEmail: String?,
    initialDraft: PendingProfileDraft,
    themeMode: AppThemeMode,
    onChangeTheme: (AppThemeMode) -> Unit,
    onDraftConsumed: () -> Unit,
    onBannedDetected: (String) -> Unit,
    onAccountDeleted: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val credentialManager = remember { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }
    val isAdmin = remember(userEmail) { HarajAdminConfig.isAdminEmail(userEmail) }
    val monetization = remember { MonetizationManager.getInstance(context) }
    val adConfig by monetization.adConfig.collectAsStateWithLifecycle()
    val subscriptions by monetization.subscriptions.collectAsStateWithLifecycle()
    val commissionTransfers by monetization.commissionTransfers.collectAsStateWithLifecycle()
    val manualEarnings by monetization.manualEarnings.collectAsStateWithLifecycle()
    val currentSubscription = remember(subscriptions, currentUserId, userEmail) {
        monetization.subscriptionForUser(currentUserId, userEmail)
    }
    val interstitialController = rememberInterstitialAdController(
        context = context,
        adUnitId = adConfig.effectiveInterstitialId(),
        adsEnabled = adConfig.adsEnabled
    )
    val (rewardedController, _) = rememberRewardedAdController(
        context = context,
        adUnitId = adConfig.effectiveRewardedId(),
        adsEnabled = adConfig.adsEnabled
    )

    val prefs = remember { context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) }
    var isVerifiedMember by remember(currentUserId) {
        mutableStateOf(prefs.getBoolean("$KEY_VERIFIED_PREFIX$currentUserId", isAdmin))
    }

    val viewModel: HarajViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val db = getConfiguredFirestore(app)
                HarajViewModel(
                    repository = HarajRepository(db),
                    aiRepository = HarajAiRepository(),
                    currentUserId = currentUserId,
                    currentUserEmail = userEmail,
                    initialDraft = initialDraft,
                    onDraftConsumed = onDraftConsumed
                )
            }
        }
    )

    var activeTab by remember { mutableStateOf(MainTab.HOME) }
    var overlay by remember { mutableStateOf<AppOverlay>(AppOverlay.None) }

    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val selectedDistrict by viewModel.selectedDistrict.collectAsStateWithLifecycle()
    val selectedSortMode by viewModel.selectedSortMode.collectAsStateWithLifecycle()
    val nearbyOnly by viewModel.nearbyOnly.collectAsStateWithLifecycle()
    val listingsState by viewModel.listingsState.collectAsStateWithLifecycle()
    val filteredListingsState by viewModel.filteredListings.collectAsStateWithLifecycle()
    val profile by viewModel.profileState.collectAsStateWithLifecycle()
    val walletLogs by viewModel.walletLogs.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val conversations by viewModel.conversations.collectAsStateWithLifecycle()
    val replies by viewModel.selectedListingReplies.collectAsStateWithLifecycle()
    val activeMessages by viewModel.activeMessages.collectAsStateWithLifecycle()
    val banners by viewModel.banners.collectAsStateWithLifecycle()
    val appSettings by viewModel.appSettings.collectAsStateWithLifecycle()
    val commissionRate by viewModel.commissionRate.collectAsStateWithLifecycle()
    val adminReports by viewModel.adminReports.collectAsStateWithLifecycle()
    val adminUsers by viewModel.adminUsers.collectAsStateWithLifecycle()
    val adminUsersLoaded by viewModel.adminUsersLoaded.collectAsStateWithLifecycle()
    val isRefreshingUsers by viewModel.isRefreshingUsers.collectAsStateWithLifecycle()
    val adminNotifications by viewModel.adminNotifications.collectAsStateWithLifecycle()
    val paymentRequests by viewModel.paymentRequests.collectAsStateWithLifecycle()
    val customerNotifications by viewModel.customerNotifications.collectAsStateWithLifecycle()
    val searchedUser by viewModel.searchedUser.collectAsStateWithLifecycle()
    val searchUserMessage by viewModel.searchUserMessage.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val isRefreshingHome by viewModel.isRefreshingHome.collectAsStateWithLifecycle()
    var homeScrollToTopTrigger by remember { mutableIntStateOf(0) }
    var showBannerBookingDialog by remember { mutableStateOf(false) }
    var pendingDirectPinCallback by remember { mutableStateOf<(() -> Unit)?>(null) }
    var pendingCommissionClearedCallback by remember { mutableStateOf<(() -> Unit)?>(null) }

    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(currentUserId, lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            try {
                while (isActive) {
                    viewModel.updateOnlinePresenceSuspend(true)
                    delay(60_000L)
                }
            } finally {
                withContext(NonCancellable) {
                    viewModel.markOfflineNow()
                }
            }
        }
    }

    LaunchedEffect(currentUserId, isAdmin, profile?.isBanned) {
        if (!isAdmin && profile?.isBanned == true) {
            viewModel.markOfflineNow()
            performSignOut(credentialManager, scope)
            onBannedDetected(HarajRepository.BANNED_ACCOUNT_MESSAGE)
        }
    }

    val billingManager = remember(context, currentUserId) {
        GooglePlayBillingManager(
            context = context,
            onPurchaseVerified = { verified ->
                scope.launch {
                    viewModel.recordGooglePlayPurchase(
                        target = verified.target,
                        productId = verified.productId,
                        orderId = verified.orderId,
                        purchaseToken = verified.purchaseToken
                    ) { applied ->
                        if (applied) {
                            when (val t = verified.target) {
                                is PlayPurchaseTarget.WalletCoins -> {
                                    monetization.addManualEarnings(
                                        OwnerEarningCategory.POINTS,
                                        t.priceSar
                                    )
                                }
                                is PlayPurchaseTarget.VipSubscription -> {
                                    val exp = System.currentTimeMillis() + SUBSCRIPTION_DURATION_MS
                                    monetization.setSubscription(
                                        email = userEmail.orEmpty(),
                                        tier = t.tier,
                                        verified = true,
                                        expiresAtMillis = exp,
                                        userId = currentUserId,
                                        creditOwnerEarnings = true
                                    )
                                    isVerifiedMember = true
                                    prefs.edit().putBoolean("$KEY_VERIFIED_PREFIX$currentUserId", true).apply()
                                    SubscriptionNotificationHelper.showVerificationApprovedNotification(context, t.tier)
                                }
                                is PlayPurchaseTarget.PinListing -> {
                                    monetization.addManualEarnings(
                                        OwnerEarningCategory.POINTS,
                                        t.priceSar
                                    )
                                    if (t.listingId.isNullOrBlank()) {
                                        pendingDirectPinCallback?.invoke()
                                        pendingDirectPinCallback = null
                                    }
                                }
                                is PlayPurchaseTarget.BannerBooking -> {
                                    monetization.addManualEarnings(
                                        OwnerEarningCategory.POINTS,
                                        t.priceSar
                                    )
                                    showBannerBookingDialog = false
                                }
                                is PlayPurchaseTarget.CommissionSettlement -> {
                                    val tr = monetization.submitCommissionTransfer(
                                        senderName = t.senderName,
                                        userEmail = userEmail.orEmpty(),
                                        amountSar = t.amountSar,
                                        listingSerial = t.listingSerial,
                                        note = t.note.ifBlank { "سداد مباشر عبر Google Play" }
                                    )
                                    monetization.updateTransferStatus(tr.id, "approved")
                                    monetization.addManualEarnings(
                                        OwnerEarningCategory.COMMISSION,
                                        t.amountSar
                                    )
                                    pendingCommissionClearedCallback?.invoke()
                                    pendingCommissionClearedCallback = null
                                }
                            }
                        }
                    }
                }
            },
            onMessage = { msg ->
                scope.launch {
                    snackbarHostState.showSnackbar(msg)
                }
            }
        )
    }
    val billingProcessing by billingManager.isProcessing.collectAsStateWithLifecycle()
    DisposableEffect(billingManager) {
        billingManager.startConnection()
        onDispose {
            billingManager.release()
        }
    }
    val draftBusy by viewModel.draftBusy.collectAsStateWithLifecycle()
    val bidAdviceText by viewModel.bidAdviceText.collectAsStateWithLifecycle()
    val bidAdviceBusy by viewModel.bidAdviceBusy.collectAsStateWithLifecycle()
    val bidAdviceError by viewModel.bidAdviceError.collectAsStateWithLifecycle()
    val selectedSellerProfile by viewModel.selectedSellerProfile.collectAsStateWithLifecycle()
    val selectedSellerFollowersCount by viewModel.selectedSellerFollowersCount.collectAsStateWithLifecycle()
    val isFollowingSelectedSeller by viewModel.isFollowingSelectedSeller.collectAsStateWithLifecycle()
    val aiMessages by viewModel.aiMessages.collectAsStateWithLifecycle()
    val aiStreamingText by viewModel.aiStreamingText.collectAsStateWithLifecycle()
    val aiBusy by viewModel.aiBusy.collectAsStateWithLifecycle()
    val aiError by viewModel.aiError.collectAsStateWithLifecycle()
    val shouldTriggerWelcomeAlerts by viewModel.shouldTriggerWelcomeAlerts.collectAsStateWithLifecycle()

    val nowSubMs = remember(profile, currentSubscription) { System.currentTimeMillis() }
    val isPendingVerification = !isAdmin && (
        profile?.isVerificationPending() == true ||
            (profile == null && currentSubscription?.isPending() == true)
        )
    val isRevokedVerification = !isAdmin && (
        profile?.isVerificationRevoked() == true ||
            (profile == null && currentSubscription?.isRevoked() == true)
        )
    val requestedTier = remember(profile, currentSubscription) {
        val remote = profile?.requestedSubscriptionTier() ?: SubscriptionTier.NONE
        if (remote != SubscriptionTier.NONE) remote else (currentSubscription?.tier ?: SubscriptionTier.NONE)
    }

    val profileActiveTier = if (isPendingVerification || isRevokedVerification) {
        SubscriptionTier.NONE
    } else {
        profile?.effectiveSubscriptionTier(nowSubMs) ?: SubscriptionTier.NONE
    }
    val localActiveTier = if (isPendingVerification || isRevokedVerification) {
        SubscriptionTier.NONE
    } else {
        currentSubscription?.takeIf { it.isActive(nowSubMs) }?.tier ?: SubscriptionTier.NONE
    }
    val effectiveTier = if (profileActiveTier != SubscriptionTier.NONE) profileActiveTier else localActiveTier
    val effectiveExpiresAt = if (isPendingVerification || isRevokedVerification) {
        0L
    } else {
        maxOf(
            profile?.expiresAtMillis?.takeIf { it > nowSubMs } ?: 0L,
            currentSubscription?.takeIf { it.isActive(nowSubMs) }?.expiresAtMillis ?: 0L
        )
    }
    val hasExpiredLocalOrRemote = !isPendingVerification && !isRevokedVerification &&
        ((profile?.isSubscriptionExpired() == true) || (currentSubscription?.isExpired() == true))

    val verificationStatus = when {
        isAdmin -> "approved"
        isPendingVerification -> "pending"
        isRevokedVerification -> "revoked"
        effectiveTier != SubscriptionTier.NONE || profile?.effectiveVerified(nowSubMs) == true -> "approved"
        else -> "none"
    }

    val handleSubscriptionExpired: () -> Unit = {
        monetization.expireSubscriptionForUser(currentUserId, userEmail)
        viewModel.expireCurrentUserSubscription()
        if (!isAdmin) {
            isVerifiedMember = false
            prefs.edit().putBoolean("$KEY_VERIFIED_PREFIX$currentUserId", false).apply()
        }
    }

    LaunchedEffect(
        currentUserId,
        profile?.verificationStatus,
        profile?.verified,
        profile?.expiresAtMillis,
        profile?.subscriptionTier
    ) {
        val remote = profile ?: return@LaunchedEffect
        val now = System.currentTimeMillis()
        when {
            remote.isVerificationPending() -> {
                if (!isAdmin) {
                    isVerifiedMember = false
                    prefs.edit().putBoolean("$KEY_VERIFIED_PREFIX$currentUserId", false).apply()
                }
            }
            remote.isVerificationRevoked() -> {
                if (!isAdmin) {
                    isVerifiedMember = false
                    prefs.edit().putBoolean("$KEY_VERIFIED_PREFIX$currentUserId", false).apply()
                    if (currentSubscription?.status != "revoked") {
                        monetization.revokeSubscriptionForUser(currentUserId, remote.email.ifBlank { userEmail })
                    }
                }
            }
            remote.isVerificationApproved() && remote.effectiveVerified(now) -> {
                val approvedTier = remote.effectiveSubscriptionTier(now).takeIf { it != SubscriptionTier.NONE }
                    ?: SubscriptionTier.SILVER
                val exp = remote.expiresAtMillis.takeIf { it > now } ?: (now + SUBSCRIPTION_DURATION_MS)
                val wasPendingLocally = currentSubscription?.status == "pending"
                if (currentSubscription?.status != "approved" || currentSubscription.expiresAtMillis != exp) {
                    monetization.approveSubscriptionForUser(
                        userId = currentUserId,
                        email = remote.email.ifBlank { userEmail },
                        tier = approvedTier,
                        expiresAtMillis = exp
                    )
                }
                if (wasPendingLocally) {
                    SubscriptionNotificationHelper.showVerificationApprovedNotification(context, approvedTier)
                }
                isVerifiedMember = true
                prefs.edit().putBoolean("$KEY_VERIFIED_PREFIX$currentUserId", true).apply()
            }
        }
    }

    LaunchedEffect(currentUserId, effectiveExpiresAt, hasExpiredLocalOrRemote) {
        if (hasExpiredLocalOrRemote) {
            handleSubscriptionExpired()
        }
        if (effectiveExpiresAt > 0L) {
            val remaining = effectiveExpiresAt - System.currentTimeMillis()
            if (remaining > 0L) {
                kotlinx.coroutines.delay(remaining + 250L)
            }
            handleSubscriptionExpired()
        }
    }

    val effectiveVerifiedMember = isAdmin || (
        !isPendingVerification &&
            !isRevokedVerification &&
            (effectiveTier != SubscriptionTier.NONE ||
                profile?.effectiveVerified(nowSubMs) == true ||
                (isVerifiedMember && profile?.isSubscriptionExpired() != true))
        )

    val verifiedSellerIds = remember(
        currentUserId,
        effectiveVerifiedMember,
        adminUsers,
        subscriptions
    ) {
        val now = System.currentTimeMillis()
        val blockedIds = adminUsers
            .filter { !it.effectiveVerified(now) }
            .map { it.effectiveUid() }
            .toSet()
        buildSet {
            if (effectiveVerifiedMember) add(currentUserId)
            adminUsers.forEach { u ->
                if (u.effectiveVerified(now)) add(u.effectiveUid())
            }
            subscriptions.forEach { sub ->
                if (sub.isActive(now) && sub.verified && sub.userId.isNotBlank() && !blockedIds.contains(sub.userId)) {
                    add(sub.userId)
                }
            }
        }
    }

    val expiredSellerIds = remember(
        currentUserId,
        effectiveVerifiedMember,
        hasExpiredLocalOrRemote,
        adminUsers
    ) {
        buildSet {
            if (!effectiveVerifiedMember && (hasExpiredLocalOrRemote || isPendingVerification || isRevokedVerification)) {
                add(currentUserId)
            }
            val now = System.currentTimeMillis()
            adminUsers.forEach { u ->
                if (!u.effectiveVerified(now) &&
                    (u.isVerificationPending() || u.isVerificationRevoked() || u.isSubscriptionExpired(now))
                ) {
                    add(u.effectiveUid())
                }
            }
        }
    }

    val submitVerificationOrSubscription: (SubscriptionTier) -> Unit = { tier ->
        viewModel.subscribeToVipTier(
            tier = tier,
            onPendingSubmitted = {
                monetization.requestPendingSubscription(
                    email = userEmail.orEmpty(),
                    tier = tier,
                    userId = currentUserId
                )
                if (!isAdmin) {
                    isVerifiedMember = false
                    prefs.edit().putBoolean("$KEY_VERIFIED_PREFIX$currentUserId", false).apply()
                }
                SubscriptionNotificationHelper.showVerificationPendingNotification(context, tier)
                scope.launch {
                    snackbarHostState.showSnackbar("تم خصم ${tier.pointsCost} عملة ذهبية 🪙 وإرسال طلبك للمالك (قيد المراجعة ⏳)")
                }
            },
            onInsufficientPoints = { msg ->
                scope.launch { snackbarHostState.showSnackbar(msg) }
            }
        )
    }

    // Admin & Customer notification state + runtime permission (Android 13+)
    var hasNotificationPermission by remember {
        mutableStateOf(AdminNotificationHelper.hasNotificationPermission(context))
    }
    var unreadWelcomeCount by remember(currentUserId) {
        mutableIntStateOf(CustomerWelcomeNotificationHelper.getUnreadWelcomeCount(context, currentUserId))
    }
    val handledNotifIds = remember(currentUserId) { mutableSetOf<String>() }
    val adminAlerts = remember(adminNotifications, isAdmin) {
        if (!isAdmin) {
            emptyList()
        } else {
            adminNotifications.map { notif ->
                val tsMs = notif.effectiveTimestampMs().takeIf { it > 0L } ?: System.currentTimeMillis()
                AdminCustomerAlert(
                    id = notif.id.ifBlank { "${notif.userId}_$tsMs" },
                    userId = notif.userId,
                    customerName = notif.userName.ifBlank { notif.userEmail.ifBlank { "عميل جديد" } },
                    phone = notif.userPhone,
                    email = notif.userEmail,
                    registeredAtText = AdminNotificationHelper.formatDateTime(tsMs),
                    timestampMs = tsMs,
                    isUnread = !notif.isRead,
                    title = notif.title.ifBlank { AdminNotificationHelper.NEW_CUSTOMER_TITLE },
                    body = notif.body
                )
            }
        }
    }
    val unreadAdminAlertsCount = remember(adminAlerts, isAdmin) {
        if (isAdmin) adminAlerts.count { it.isUnread } else 0
    }
    val unreadCustomerNotifsCount = remember(customerNotifications) {
        customerNotifications.count { !it.isRead }
    }
    val totalBellBadgeCount = if (isAdmin) unreadAdminAlertsCount else (unreadWelcomeCount + unreadCustomerNotifsCount)
    val handledCustomerNotifIds = remember(currentUserId) { mutableSetOf<String>() }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted || AdminNotificationHelper.hasNotificationPermission(context)
    }

    // Trigger 3 welcome notifications automatically for newly created customer accounts
    LaunchedEffect(currentUserId, shouldTriggerWelcomeAlerts, profile?.createdAt, hasNotificationPermission) {
        val isPendingSignup = CustomerWelcomeNotificationHelper.hasPendingWelcome(context, currentUserId)
        val createdRecently = profile?.createdAt?.toDate()?.time?.let { createdMs ->
            System.currentTimeMillis() - createdMs < 180_000L
        } ?: false
        val isBrandNewCustomer = shouldTriggerWelcomeAlerts || isPendingSignup || (!isAdmin && createdRecently)
        if (isBrandNewCustomer && !CustomerWelcomeNotificationHelper.hasSentWelcome(context, currentUserId)) {
            unreadWelcomeCount = CustomerWelcomeNotificationHelper.triggerWelcomeNotificationsIfNeeded(
                context = context,
                uid = currentUserId,
                forceForNewAccount = true
            )
            if (shouldTriggerWelcomeAlerts) {
                viewModel.consumeWelcomeAlertsTrigger()
            }
        }
    }

    val knownConvTimestamps = remember(currentUserId) { mutableMapOf<String, Long>() }
    var convBaselineReady by remember(currentUserId) { mutableStateOf(false) }

    LaunchedEffect(currentUserId) {
        ChatNotificationHelper.ensureChannel(context)
        hasNotificationPermission = AdminNotificationHelper.hasNotificationPermission(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        kotlinx.coroutines.delay(2000L)
        convBaselineReady = true
    }

    LaunchedEffect(isAdmin) {
        if (isAdmin) {
            AdminNotificationHelper.ensureChannel(context)
            hasNotificationPermission = AdminNotificationHelper.hasNotificationPermission(context)
        }
    }

    // Live cross-device listener for incoming buyer/seller messages (text, voice, image, video) with sound alert
    LaunchedEffect(currentUserId, conversations) {
        if (!convBaselineReady) {
            if (conversations.isNotEmpty()) {
                conversations.forEach { conv ->
                    val ts = (conv.updatedAt ?: conv.createdAt)?.toDate()?.time ?: 0L
                    knownConvTimestamps[conv.id] = ts
                }
                convBaselineReady = true
            }
            return@LaunchedEffect
        }

        val activeChatId = (overlay as? AppOverlay.ChatRoom)?.conversationId
        conversations.forEach { conv ->
            val ts = (conv.updatedAt ?: conv.createdAt)?.toDate()?.time ?: 0L
            val prevTs = knownConvTimestamps[conv.id]
            val isNewerUpdate = prevTs == null || ts > prevTs
            knownConvTimestamps[conv.id] = maxOf(ts, prevTs ?: 0L)

            if (isNewerUpdate &&
                conv.lastSenderId.isNotBlank() &&
                conv.lastSenderId != currentUserId
            ) {
                ChatNotificationHelper.showIncomingMessageNotification(
                    context = context,
                    conversation = conv,
                    activeConversationId = activeChatId,
                    currentUserId = currentUserId
                )
                if (conv.id != activeChatId) {
                    val senderLabel = conv.lastSenderName.ifBlank { "عضو حراج" }
                    snackbarHostState.showSnackbar("💬 $senderLabel: ${conv.lastMessage}")
                }
            }
        }
    }

    // Live cross-device listener: any unread admin_notifications doc triggers a Heads-up
    // Android notification with sound & vibration once, shows an in-app Snackbar,
    // and keeps isRead = false so the red Bell badge remains visible until the owner views/reads them.
    LaunchedEffect(isAdmin, adminNotifications) {
        if (isAdmin) {
            val unread = adminNotifications
                .filter { !it.isRead && it.id.isNotBlank() && handledNotifIds.add(it.id) }
                .sortedBy { it.effectiveTimestampMs() }
            unread.forEach { notif ->
                if (AdminNotificationHelper.shouldTriggerHeadsUp(context, currentUserId, notif.id)) {
                    val tsMs = notif.effectiveTimestampMs().takeIf { it > 0L } ?: System.currentTimeMillis()
                    val timeText = AdminNotificationHelper.formatDateTime(tsMs)
                    val titleText = notif.title.ifBlank { AdminNotificationHelper.NEW_CUSTOMER_TITLE }
                    val bodyText = notif.body.ifBlank {
                        "العميل: ${notif.userName.ifBlank { notif.userEmail.ifBlank { "عميل جديد" } }} - الجوال: ${notif.userPhone.ifBlank { "غير مسجل" }}"
                    }
                    AdminNotificationHelper.showFirestoreAdminNotification(
                        context = context,
                        notifId = notif.id,
                        title = titleText,
                        body = bodyText,
                        timeFormatted = timeText
                    )
                    AdminNotificationHelper.markHeadsUpTriggered(context, currentUserId, notif.id)
                    snackbarHostState.showSnackbar("$titleText\n$bodyText\nالوقت: $timeText")
                }
            }
        }
    }

    // Live listener for customer notifications (e.g., card payment approved or rejected)
    LaunchedEffect(currentUserId, customerNotifications) {
        val unread = customerNotifications
            .filter { !it.isRead && it.id.isNotBlank() && handledCustomerNotifIds.add(it.id) }
            .sortedBy { it.effectiveCreatedAtMs() }
        unread.forEach { notif ->
            val key = "cust_${notif.id}"
            if (AdminNotificationHelper.shouldTriggerHeadsUp(context, currentUserId, key)) {
                SubscriptionNotificationHelper.showPaymentNotification(
                    context = context,
                    notifId = notif.id,
                    title = notif.title.ifBlank { "إشعار من إدارة حراج الأحساء" },
                    body = notif.body
                )
                AdminNotificationHelper.markHeadsUpTriggered(context, currentUserId, key)
                snackbarHostState.showSnackbar(notif.body.ifBlank { notif.title })
            }
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val allListings = (listingsState as? UiState.Success)?.data ?: emptyList()
    val walletPoints = profile?.walletPoints ?: 50L
    val homeBanners = remember(banners) {
        val active = banners.filter { it.active }
        if (active.isNotEmpty()) active else HarajConstants.DEFAULT_PROMO_BANNERS
    }

    val requiresForceUpdate = !isAdmin && appSettings != null && (appSettings?.minVersion ?: 1L) > BuildConfig.VERSION_CODE
    if (requiresForceUpdate) {
        appSettings?.let { ForceUpdateDialog(settings = it) }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = overlay is AppOverlay.None,
        drawerContent = {
            HarajDrawerContent(
                profile = profile,
                userEmail = userEmail,
                isGuest = false,
                isAdmin = isAdmin,
                isVerifiedMember = effectiveVerifiedMember,
                verificationStatus = verificationStatus,
                subscriptionTier = effectiveTier,
                themeMode = themeMode,
                walletPoints = walletPoints,
                commissionRate = commissionRate,
                onChangeTheme = onChangeTheme,
                onOpenProfile = {
                    scope.launch { drawerState.close() }
                    activeTab = MainTab.PROFILE
                },
                onOpenAdminPanel = {
                    scope.launch { drawerState.close() }
                    overlay = AppOverlay.AdminPanel
                },
                onAddOfferClick = {
                    scope.launch { drawerState.close() }
                    overlay = AppOverlay.AddListing
                },
                onOpenWallet = {
                    scope.launch { drawerState.close() }
                    activeTab = MainTab.PROFILE
                },
                onOpenFavorites = {
                    scope.launch { drawerState.close() }
                    activeTab = MainTab.FAVORITES
                },
                onOpenSubscriptions = {
                    scope.launch { drawerState.close() }
                    overlay = AppOverlay.Subscriptions
                },
                onOpenCommissionPayment = {
                    scope.launch { drawerState.close() }
                    overlay = AppOverlay.CommissionPayment
                },
                onVerifyAccountToggle = {},
                onRequestVerificationWithPoints = {
                    scope.launch { drawerState.close() }
                    submitVerificationOrSubscription(SubscriptionTier.SILVER)
                },
                onOpenWalletRecharge = {
                    scope.launch { drawerState.close() }
                    activeTab = MainTab.PROFILE
                },
                onOpenTermsPrivacy = {
                    scope.launch { drawerState.close() }
                    overlay = AppOverlay.TermsPrivacy
                },
                onOpenDeleteAccountRequest = {
                    scope.launch { drawerState.close() }
                    overlay = AppOverlay.DeleteAccountRequest
                },
                onOpenAboutApp = {
                    scope.launch { drawerState.close() }
                    overlay = AppOverlay.AboutApp
                },
                onRequestAuth = {},
                onSignOutConfirmed = {
                    scope.launch {
                        drawerState.close()
                        viewModel.markOfflineNow()
                        performSignOut(credentialManager, scope)
                    }
                }
            )
        }
    ) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0)
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when (val current = overlay) {
                    is AppOverlay.AdminPanel -> {
                        if (isAdmin) {
                            AdminPanelScreen(
                                banners = banners,
                                allListings = allListings,
                                reports = adminReports,
                                appSettings = appSettings,
                                searchedUser = searchedUser,
                                searchUserMessage = searchUserMessage,
                                isBusy = isBusy,
                                onBack = { overlay = AppOverlay.None },
                                onAddBanner = viewModel::addBanner,
                                onToggleBannerActive = viewModel::toggleBannerActive,
                                onDeleteBanner = viewModel::deleteBanner,
                                onSearchUserByEmail = viewModel::searchUserByEmail,
                                onTopUpUser = viewModel::adminTopUpUserWallet,
                                onTogglePinListing = viewModel::adminTogglePinListing,
                                onDeleteListing = viewModel::adminDeleteListing,
                                onDeleteReport = viewModel::adminDeleteReport,
                                onSaveAppSettings = viewModel::saveAppSettings,
                                commissionRate = commissionRate,
                                onSaveCommissionRate = viewModel::saveCommissionRate,
                                adConfig = adConfig,
                                subscriptions = subscriptions,
                                commissionTransfers = commissionTransfers,
                                manualEarnings = manualEarnings,
                                onSaveAdConfig = { cfg ->
                                    monetization.saveAdConfig(cfg)
                                    scope.launch { snackbarHostState.showSnackbar("تم تحديث إعدادات Google AdMob ✅") }
                                },
                                onActivateSubscription = { email, tier, verified ->
                                    val matchedCustomer = adminUsers.firstOrNull {
                                        it.email.trim().equals(email.trim(), ignoreCase = true)
                                    }
                                    val expiresAt = if (tier != SubscriptionTier.NONE) {
                                        System.currentTimeMillis() + SUBSCRIPTION_DURATION_MS
                                    } else 0L
                                    monetization.setSubscription(
                                        email = email,
                                        tier = tier,
                                        verified = verified,
                                        expiresAtMillis = expiresAt,
                                        userId = matchedCustomer?.effectiveUid().orEmpty(),
                                        creditOwnerEarnings = tier != SubscriptionTier.NONE
                                    )
                                    scope.launch { snackbarHostState.showSnackbar("تم تحديث اشتراك $email إلى ${tier.titleAr}") }
                                },
                                onUpdateTransferStatus = { id, status ->
                                    monetization.updateTransferStatus(id, status)
                                    val msg = if (status == "approved") "تم اعتماد تحويل العمولة ✓" else "تم رفض طلب التحويل"
                                    scope.launch { snackbarHostState.showSnackbar(msg) }
                                },
                                onAddManualEarnings = { category, amount ->
                                    monetization.addManualEarnings(category, amount)
                                    scope.launch { snackbarHostState.showSnackbar("تمت إضافة $amount ر.س إلى ${category.titleAr} ✓") }
                                },
                                onResetOwnerEarnings = {
                                    monetization.resetOwnerEarnings()
                                    scope.launch { snackbarHostState.showSnackbar("تم تصفير أرباح محفظة المالك بنجاح") }
                                },
                                customers = adminUsers,
                                customersLoaded = adminUsersLoaded,
                                isRefreshingCustomers = isRefreshingUsers,
                                onRefreshCustomers = viewModel::refreshAdminCustomers,
                                hasNotificationPermission = hasNotificationPermission,
                                onRequestNotificationPermission = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        hasNotificationPermission = true
                                    }
                                },
                                onSelectUserForTopUp = viewModel::selectUserForTopUp,
                                onStartDirectChatWithCustomer = { customer ->
                                    viewModel.startDirectChatWithCustomer(customer) { conv ->
                                        overlay = AppOverlay.ChatRoom(
                                            conversationId = conv.id,
                                            returnToAdmin = true,
                                            initialConversation = conv
                                        )
                                    }
                                },
                                adminAlerts = adminAlerts,
                                onMarkAllAlertsRead = {
                                    viewModel.markAllAdminNotificationsRead(
                                        adminAlerts.filter { it.isUnread }.map { it.id }
                                    )
                                },
                                onApproveCustomerVerification = { customer ->
                                    val chosenTier = customer.requestedSubscriptionTier().takeIf { it != SubscriptionTier.NONE }
                                        ?: SubscriptionTier.SILVER
                                    val exp = System.currentTimeMillis() + SUBSCRIPTION_DURATION_MS
                                    if (monetization.subscriptionForUser(customer.effectiveUid(), customer.email) == null &&
                                        customer.verificationPaidPoints > 0L
                                    ) {
                                        monetization.addManualEarnings(
                                            OwnerEarningCategory.SUBSCRIPTIONS,
                                            chosenTier.priceSarPerMonth.toLong()
                                        )
                                    }
                                    monetization.approveSubscriptionForUser(
                                        userId = customer.effectiveUid(),
                                        email = customer.email,
                                        tier = chosenTier,
                                        expiresAtMillis = exp
                                    )
                                    viewModel.adminApproveVerification(customer, chosenTier)
                                    if (customer.effectiveUid() == currentUserId) {
                                        SubscriptionNotificationHelper.showVerificationApprovedNotification(context, chosenTier)
                                    }
                                },
                                onRevokeCustomerVerification = { customer ->
                                    monetization.revokeSubscriptionForUser(customer.effectiveUid(), customer.email)
                                    viewModel.adminRevokeVerification(customer)
                                },
                                onRestoreCustomerVerification = { customer ->
                                    val chosenTier = customer.requestedSubscriptionTier().takeIf { it != SubscriptionTier.NONE }
                                        ?: SubscriptionTier.SILVER
                                    val exp = System.currentTimeMillis() + SUBSCRIPTION_DURATION_MS
                                    monetization.approveSubscriptionForUser(
                                        userId = customer.effectiveUid(),
                                        email = customer.email,
                                        tier = chosenTier,
                                        expiresAtMillis = exp
                                    )
                                    viewModel.adminRestoreVerification(customer, chosenTier)
                                },
                                onToggleUserBan = viewModel::adminToggleUserBan,
                                paymentRequests = paymentRequests,
                                onApprovePaymentRequest = { req ->
                                    viewModel.approvePaymentRequest(req) {
                                        monetization.addManualEarnings(
                                            OwnerEarningCategory.POINTS,
                                            req.priceSar
                                        )
                                    }
                                },
                                onRejectPaymentRequest = viewModel::rejectPaymentRequest,
                                onSeedListings = viewModel::seedRealisticListings,
                                onDeleteSeedListings = viewModel::deleteSeedListings
                            )
                        } else {
                            overlay = AppOverlay.None
                        }
                    }

                    is AppOverlay.Subscriptions -> {
                        SubscriptionsScreen(
                            currentTier = effectiveTier,
                            userDisplayName = profile?.displayName?.ifBlank { "عضو حراج الأحساء" } ?: "عضو حراج الأحساء",
                            userEmail = userEmail,
                            walletPoints = walletPoints,
                            expiresAtMillis = effectiveExpiresAt,
                            verificationStatus = verificationStatus,
                            requestedTier = requestedTier,
                            isGuest = false,
                            isBusy = isBusy || billingProcessing,
                            onSubscribeWithPoints = submitVerificationOrSubscription,
                            onSubscribeWithCard = { tier ->
                                billingManager.launchTargetPurchase(
                                    context.findActivity(),
                                    PlayPurchaseTarget.VipSubscription(tier)
                                )
                            },
                            onOpenBannerBooking = { showBannerBookingDialog = true },
                            onOpenWalletRecharge = {
                                overlay = AppOverlay.None
                                activeTab = MainTab.PROFILE
                            },
                            onSubscriptionExpired = handleSubscriptionExpired,
                            onBack = { overlay = AppOverlay.None }
                        )
                    }

                    is AppOverlay.EditProfile -> {
                        EditProfileScreen(
                            profile = profile,
                            fallbackEmail = userEmail,
                            isBusy = isBusy,
                            onSave = { name, bio, email, phone, district, avatarData, coverData, onDone ->
                                viewModel.updateProfile(
                                    displayName = name,
                                    phone = phone,
                                    defaultDistrict = district,
                                    bio = bio,
                                    email = email,
                                    avatarData = avatarData,
                                    coverData = coverData,
                                    onDone = onDone
                                )
                            },
                            onBack = { overlay = AppOverlay.None }
                        )
                    }

                    is AppOverlay.CommissionPayment -> {
                        CommissionPaymentScreen(
                            userDisplayName = profile?.displayName?.ifBlank { "عضو حراج الأحساء" } ?: "عضو حراج الأحساء",
                            userEmail = userEmail,
                            walletPoints = walletPoints,
                            commissionRate = commissionRate,
                            isBusy = isBusy || billingProcessing,
                            isGuest = false,
                            onPayWithPoints = { amountSar, sender, serial, note, onCleared ->
                                viewModel.payCommissionWithPoints(amountSar, sender, serial, note) {
                                    val tr = monetization.submitCommissionTransfer(
                                        senderName = sender,
                                        userEmail = userEmail.orEmpty(),
                                        amountSar = amountSar,
                                        listingSerial = serial,
                                        note = note.ifBlank { "سداد فوري من رصيد العملات الذهبية" }
                                    )
                                    monetization.updateTransferStatus(tr.id, "approved")
                                    monetization.addManualEarnings(
                                        OwnerEarningCategory.COMMISSION,
                                        amountSar
                                    )
                                    onCleared()
                                }
                            },
                            onPayWithCard = { amountSar, sender, serial, note, onCleared ->
                                pendingCommissionClearedCallback = onCleared
                                billingManager.launchTargetPurchase(
                                    context.findActivity(),
                                    PlayPurchaseTarget.CommissionSettlement(
                                        amountSar = amountSar,
                                        senderName = sender,
                                        listingSerial = serial,
                                        note = note,
                                        ratePercentLabel = formatCommissionPercent(commissionRate)
                                    )
                                )
                            },
                            onBack = { overlay = AppOverlay.None },
                            onSubmitTransfer = { sender, amount, serial, note ->
                                monetization.submitCommissionTransfer(sender, userEmail.orEmpty(), amount, serial, note)
                            }
                        )
                    }

                    is AppOverlay.AddListing -> {
                        AddListingScreen(
                            walletPoints = walletPoints,
                            commissionRate = commissionRate,
                            isBusy = isBusy || billingProcessing,
                            isDraftBusy = draftBusy,
                            onBack = { overlay = AppOverlay.None },
                            onGenerateAiDraft = { rawTitle, cat, dist, onDone ->
                                viewModel.generateAiDraft(rawTitle, cat, dist, onDone)
                            },
                            onPayDirectPinWithCard = { adTitle, onPaid ->
                                pendingDirectPinCallback = onPaid
                                billingManager.launchTargetPurchase(
                                    context.findActivity(),
                                    PlayPurchaseTarget.PinListing(
                                        listingId = null,
                                        listingTitle = adTitle
                                    )
                                )
                            },
                            onPublish = { title, desc, price, cat, dist, imgKey, phone, lat, lng, pin, pinPaidByCard, pledged, photoUris, videoUri ->
                                viewModel.publishListing(
                                    title = title,
                                    description = desc,
                                    price = price,
                                    category = cat,
                                    district = dist,
                                    imageKey = imgKey,
                                    contactPhone = phone,
                                    latitude = lat,
                                    longitude = lng,
                                    pinListing = pin,
                                    commissionPledged = pledged,
                                    verifiedSeller = effectiveVerifiedMember,
                                    pinPaidViaCard = pinPaidByCard,
                                    coverPhotoUri = photoUris.firstOrNull(),
                                    context = context
                                ) { newId ->
                                    if (photoUris.isNotEmpty() || videoUri != null) {
                                        ListingMediaStore.saveMedia(context, newId, photoUris, videoUri)
                                    }
                                    if (newId != "offline_pending") {
                                        viewModel.selectListing(newId)
                                    }
                                    overlay = AppOverlay.None
                                    activeTab = MainTab.HOME
                                    homeScrollToTopTrigger += 1
                                    interstitialController.showIfReady(context.findActivity())
                                }
                            }
                        )
                    }

                    is AppOverlay.ListingDetail -> {
                        val listing = allListings.firstOrNull { it.id == current.listingId }
                        if (listing != null) {
                            val isSellerVerified = verifiedSellerIds.contains(listing.userId) ||
                                (listing.verifiedSeller && !expiredSellerIds.contains(listing.userId))
                            ListingDetailScreen(
                                listing = listing,
                                currentUserId = currentUserId,
                                isGuest = false,
                                isVerifiedSellerOverride = isSellerVerified,
                                isFavorite = favoriteIds.contains(listing.id),
                                replies = replies,
                                isBusy = isBusy,
                                commissionRate = commissionRate,
                                bidAdviceText = bidAdviceText,
                                bidAdviceBusy = bidAdviceBusy,
                                bidAdviceError = bidAdviceError,
                                adConfig = adConfig,
                                onBack = {
                                    viewModel.selectListing(null)
                                    overlay = AppOverlay.None
                                },
                                onViewed = {
                                    viewModel.recordListingView(listing.id)
                                    interstitialController.onListingDetailViewed(context.findActivity())
                                },
                                onToggleFavorite = { viewModel.toggleFavorite(listing) },
                                onStartChat = {
                                    viewModel.startChatWithSeller(listing) { conv ->
                                        overlay = AppOverlay.ChatRoom(
                                            conversationId = conv.id,
                                            initialConversation = conv
                                        )
                                    }
                                },
                                onPostReply = { text, bid, onDone ->
                                    viewModel.postReply(listing, text, bid, onDone)
                                },
                                onReportListing = { reason, details, onDone ->
                                    viewModel.reportListing(listing, reason, details, onDone)
                                },
                                onRequestBidAdvice = { viewModel.requestBidAdvice(listing) },
                                onToggleSold = { viewModel.toggleListingSold(listing) },
                                onDeleteListing = {
                                    viewModel.deleteListing(listing) {
                                        viewModel.selectListing(null)
                                        overlay = AppOverlay.None
                                    }
                                },
                                onOpenSellerProfile = {
                                    val key = HarajConstants.sellerProfileKey(listing)
                                    viewModel.selectPublicSeller(key)
                                    overlay = AppOverlay.PublicSeller(
                                        sellerKey = key,
                                        sellerName = listing.sellerName,
                                        sellerDistrict = listing.district,
                                        isVerified = isSellerVerified,
                                        returnListingId = listing.id
                                    )
                                }
                            )
                        } else {
                            overlay = AppOverlay.None
                        }
                    }

                    is AppOverlay.PublicSeller -> {
                        val sellerListings = remember(allListings, current.sellerKey) {
                            allListings.filter { HarajConstants.sellerProfileKey(it) == current.sellerKey }
                        }
                        val firstListing = sellerListings.firstOrNull()
                        PublicSellerProfileScreen(
                            sellerKey = current.sellerKey,
                            sellerName = current.sellerName,
                            sellerDistrict = current.sellerDistrict,
                            isVerified = current.isVerified,
                            publicProfile = selectedSellerProfile,
                            followersCount = selectedSellerFollowersCount,
                            isFollowing = isFollowingSelectedSeller,
                            isOwnProfile = current.sellerKey == currentUserId,
                            isGuest = false,
                            isBusy = isBusy,
                            sellerListings = sellerListings,
                            onBack = {
                                viewModel.selectPublicSeller(null)
                                overlay = if (current.returnListingId != null) {
                                    AppOverlay.ListingDetail(current.returnListingId)
                                } else {
                                    AppOverlay.None
                                }
                            },
                            onToggleFollow = {
                                viewModel.toggleFollowSeller(current.sellerKey, current.sellerName)
                            },
                            onListingClick = { clicked ->
                                viewModel.selectPublicSeller(null)
                                viewModel.selectListing(clicked.id)
                                overlay = AppOverlay.ListingDetail(clicked.id)
                            },
                            onStartChat = {
                                viewModel.selectPublicSeller(null)
                                if (firstListing != null) {
                                    viewModel.startChatWithSeller(firstListing) { conv ->
                                        overlay = AppOverlay.ChatRoom(
                                            conversationId = conv.id,
                                            initialConversation = conv
                                        )
                                    }
                                } else {
                                    viewModel.startDirectChatWithSeller(current.sellerKey, current.sellerName) { conv ->
                                        overlay = AppOverlay.ChatRoom(
                                            conversationId = conv.id,
                                            initialConversation = conv
                                        )
                                    }
                                }
                            }
                        )
                    }

                    is AppOverlay.ChatRoom -> {
                        val conv = conversations.firstOrNull { it.id == current.conversationId }
                            ?: current.initialConversation
                        if (conv != null) {
                            ChatRoomScreen(
                                conversation = conv,
                                messages = activeMessages,
                                currentUserId = currentUserId,
                                onBack = {
                                    viewModel.selectConversation(null)
                                    if (current.returnToAdmin && isAdmin) {
                                        overlay = AppOverlay.AdminPanel
                                    } else {
                                        overlay = AppOverlay.None
                                        activeTab = MainTab.CHATS
                                    }
                                },
                                onSendMessage = { txt, onSent ->
                                    viewModel.sendChatMessage(conv, txt, onSent)
                                },
                                onSendMediaMessage = { txt, msgType, mediaData, mediaMime, localUri, durSec, onSent ->
                                    viewModel.sendMediaMessage(
                                        conversation = conv,
                                        text = txt,
                                        messageType = msgType,
                                        mediaData = mediaData,
                                        mediaMime = mediaMime,
                                        localMediaUri = localUri,
                                        audioDurationSec = durSec,
                                        onSent = onSent
                                    )
                                }
                            )
                        } else {
                            overlay = if (current.returnToAdmin && isAdmin) AppOverlay.AdminPanel else AppOverlay.None
                        }
                    }

                    is AppOverlay.AiAssistant -> {
                        AiAssistantScreen(
                            messages = aiMessages,
                            streamingText = aiStreamingText,
                            isBusy = aiBusy,
                            errorMessage = aiError,
                            onBack = { overlay = AppOverlay.None },
                            onSendMessage = { viewModel.sendAiMessage(it) }
                        )
                    }

                    is AppOverlay.TermsPrivacy -> {
                        TermsPrivacyScreen(
                            commissionRate = commissionRate,
                            onBack = { overlay = AppOverlay.None },
                            onOpenDeleteAccountRequest = { overlay = AppOverlay.DeleteAccountRequest }
                        )
                    }

                    is AppOverlay.AboutApp -> {
                        AboutAppScreen(
                            onBack = { overlay = AppOverlay.None },
                            onOpenPrivacyPolicy = { overlay = AppOverlay.TermsPrivacy },
                            onOpenDeleteAccountRequest = { overlay = AppOverlay.DeleteAccountRequest }
                        )
                    }

                    is AppOverlay.DeleteAccountRequest -> {
                        DeleteAccountRequestScreen(
                            isGuest = false,
                            initialEmail = userEmail.orEmpty(),
                            initialContact = profile?.phone?.ifBlank { profile?.effectiveName().orEmpty() }.orEmpty(),
                            isBusy = isBusy,
                            onBack = { overlay = AppOverlay.None },
                            onSubmitRequest = { mail, contact, reqReason ->
                                viewModel.submitAccountDeletionRequest(mail, contact, reqReason)
                            },
                            onDeleteAccountNow = {
                                scope.launch {
                                    val reauthOk = reauthenticateGoogleIfNeeded(context, credentialManager)
                                    if (!reauthOk) {
                                        snackbarHostState.showSnackbar("يرجى تأكيد هويتك بحساب Google لإتمام حذف الحساب.")
                                        return@launch
                                    }
                                    val deleteRes = viewModel.deleteCurrentAccountData()
                                    deleteRes.onSuccess { deletedListingIds ->
                                        deletedListingIds.forEach { adId ->
                                            runCatching { ListingMediaStore.deleteMedia(context, adId) }
                                        }
                                        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                                            .edit()
                                            .remove(KEY_VERIFIED_PREFIX + currentUserId)
                                            .apply()
                                        deleteCurrentAuthUserAndClearCredentials(context, credentialManager)
                                            .onSuccess {
                                                val doneMsg = "تم حذف حسابك وجميع بياناتك بنجاح"
                                                Toast.makeText(context, doneMsg, Toast.LENGTH_LONG).show()
                                                onAccountDeleted(doneMsg)
                                            }
                                            .onFailure { authErr ->
                                                snackbarHostState.showSnackbar(
                                                    toArabicErrorMessage(authErr, "تعذر حذف حساب المصادقة، يرجى إعادة المحاولة.")
                                                )
                                            }
                                    }.onFailure { dbErr ->
                                        snackbarHostState.showSnackbar(
                                            toArabicErrorMessage(dbErr, "تعذر حذف بيانات الحساب من الخادم.")
                                        )
                                    }
                                }
                            }
                        )
                    }

                    is AppOverlay.None -> {
                        when (activeTab) {
                            MainTab.HOME -> HomeScreen(
                                searchQuery = searchQuery,
                                selectedCategory = selectedCategory,
                                selectedDistrict = selectedDistrict,
                                listingsState = filteredListingsState,
                                walletPoints = walletPoints,
                                isGuest = false,
                                banners = homeBanners,
                                adConfig = adConfig,
                                selectedSortMode = selectedSortMode,
                                nearbyOnly = nearbyOnly,
                                verifiedSellerIds = verifiedSellerIds,
                                expiredSellerIds = expiredSellerIds,
                                onSearchQueryChanged = viewModel::onSearchQueryChanged,
                                onCategorySelected = viewModel::onCategorySelected,
                                onDistrictSelected = viewModel::onDistrictSelected,
                                onSortModeSelected = viewModel::onSortModeSelected,
                                onToggleNearby = {
                                    viewModel.toggleNearbyOnly(profile?.defaultDistrict?.ifBlank { "الهفوف" } ?: "الهفوف")
                                },
                                onOpenDrawer = { scope.launch { drawerState.open() } },
                                onListingClick = { item ->
                                    viewModel.selectListing(item.id)
                                    overlay = AppOverlay.ListingDetail(item.id)
                                },
                                onOpenAiAssistant = { overlay = AppOverlay.AiAssistant },
                                onOpenWallet = { activeTab = MainTab.PROFILE },
                                unreadNotificationsCount = totalBellBadgeCount,
                                onOpenNotifications = { activeTab = MainTab.NOTIFICATIONS },
                                onOpenBannerBooking = { showBannerBookingDialog = true },
                                isRefreshing = isRefreshingHome,
                                scrollToTopTrigger = homeScrollToTopTrigger,
                                onOpenAboutApp = { overlay = AppOverlay.AboutApp },
                                onOpenPrivacyPolicy = { overlay = AppOverlay.TermsPrivacy },
                                onOpenDeleteAccountRequest = { overlay = AppOverlay.DeleteAccountRequest },
                                onRefresh = viewModel::refreshHomeData
                            )

                            MainTab.FAVORITES -> FavoritesScreen(
                                favorites = favorites,
                                allListings = allListings,
                                verifiedSellerIds = verifiedSellerIds,
                                expiredSellerIds = expiredSellerIds,
                                onListingClick = { item ->
                                    viewModel.selectListing(item.id)
                                    overlay = AppOverlay.ListingDetail(item.id)
                                },
                                onOpenDrawer = { scope.launch { drawerState.open() } }
                            )

                            MainTab.NOTIFICATIONS -> {
                                val latestUnreadIds by rememberUpdatedState(
                                    adminAlerts.filter { it.isUnread }.map { it.id }
                                )
                                val latestUnreadCustomerIds by rememberUpdatedState(
                                    customerNotifications.filter { !it.isRead }.map { it.id }
                                )
                                DisposableEffect(isAdmin, currentUserId) {
                                    onDispose {
                                        if (isAdmin && latestUnreadIds.isNotEmpty()) {
                                            viewModel.markAllAdminNotificationsRead(latestUnreadIds)
                                        }
                                        if (!isAdmin && latestUnreadCustomerIds.isNotEmpty()) {
                                            viewModel.markAllCustomerNotificationsRead(latestUnreadCustomerIds)
                                        }
                                        if (!isAdmin && unreadWelcomeCount > 0) {
                                            unreadWelcomeCount = CustomerWelcomeNotificationHelper.markWelcomeAlertsRead(
                                                context,
                                                currentUserId
                                            )
                                        }
                                    }
                                }
                                NotificationsScreen(
                                    walletLogs = walletLogs,
                                    isGuest = false,
                                    isAdmin = isAdmin,
                                    adminAlerts = adminAlerts,
                                    onMarkAlertRead = { id -> viewModel.markAdminNotificationRead(id) },
                                    onMarkAllAlertsRead = {
                                        viewModel.markAllAdminNotificationsRead(
                                            adminAlerts.filter { it.isUnread }.map { it.id }
                                        )
                                    },
                                    unreadWelcomeCount = unreadWelcomeCount,
                                    onMarkWelcomeRead = {
                                        unreadWelcomeCount = CustomerWelcomeNotificationHelper.markWelcomeAlertsRead(
                                            context,
                                            currentUserId
                                        )
                                    },
                                    customerNotifications = customerNotifications,
                                    onMarkCustomerNotifRead = { id -> viewModel.markCustomerNotificationRead(id) },
                                    onMarkAllCustomerNotifsRead = {
                                        viewModel.markAllCustomerNotificationsRead(
                                            customerNotifications.filter { !it.isRead }.map { it.id }
                                        )
                                    },
                                    onOpenDrawer = { scope.launch { drawerState.open() } }
                                )
                            }

                            MainTab.CHATS -> ChatsScreen(
                                conversations = conversations,
                                currentUserId = currentUserId,
                                hasNotificationPermission = hasNotificationPermission,
                                onRequestNotificationPermission = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        hasNotificationPermission = true
                                    }
                                },
                                onConversationClick = { conv ->
                                    viewModel.selectConversation(conv.id)
                                    overlay = AppOverlay.ChatRoom(
                                        conversationId = conv.id,
                                        initialConversation = conv
                                    )
                                },
                                onOpenDrawer = { scope.launch { drawerState.open() } }
                            )

                            MainTab.PROFILE -> ProfileWalletScreen(
                                profile = profile,
                                userEmail = userEmail,
                                walletLogs = walletLogs,
                                myListings = allListings.filter { it.userId == currentUserId },
                                isBusy = isBusy || billingProcessing,
                                onTopUpPoints = viewModel::topUpWallet,
                                onOfficialPlayPurchase = { pack, onClose ->
                                    onClose()
                                    billingManager.launchTargetPurchase(
                                        context.findActivity(),
                                        PlayPurchaseTarget.WalletCoins(pack)
                                    )
                                },
                                onUpdateProfile = { name, phone, dist ->
                                    viewModel.updateProfile(name, phone, dist)
                                },
                                onOpenEditProfile = { overlay = AppOverlay.EditProfile },
                                onListingClick = { item ->
                                    viewModel.selectListing(item.id)
                                    overlay = AppOverlay.ListingDetail(item.id)
                                },
                                onEditListing = { item, title, desc, price, dist, onDone ->
                                    viewModel.updateListingDetails(item, title, desc, price, dist, onDone)
                                },
                                onPinListing = { item -> viewModel.pinExistingListing(item) },
                                onPinListingWithCard = { item ->
                                    billingManager.launchTargetPurchase(
                                        context.findActivity(),
                                        PlayPurchaseTarget.PinListing(
                                            listingId = item.id,
                                            listingTitle = item.title
                                        )
                                    )
                                },
                                onToggleListingSold = { item -> viewModel.toggleListingSold(item) },
                                onDeleteListing = { item -> viewModel.deleteListing(item) {} },
                                isAdmin = isAdmin,
                                isVerifiedMember = effectiveVerifiedMember,
                                verificationStatus = verificationStatus,
                                subscriptionTier = effectiveTier,
                                subscriptionExpiresAtMillis = effectiveExpiresAt,
                                onSubscriptionExpired = handleSubscriptionExpired,
                                onWatchRewardedAd = {
                                    rewardedController.show(
                                        activity = context.findActivity(),
                                        onRewardEarned = {
                                            viewModel.topUpWallet(AdMobDefaults.REWARDED_POINTS_BONUS)
                                            Toast.makeText(
                                                context,
                                                "مبروك! حصلت على +${AdMobDefaults.REWARDED_POINTS_BONUS} عملات ذهبية في محفظتك 🪙🎉",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        },
                                        onUnavailable = { message ->
                                            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                                        }
                                    )
                                },
                                onOpenSubscriptions = { overlay = AppOverlay.Subscriptions },
                                onOpenCommissionPayment = { overlay = AppOverlay.CommissionPayment },
                                onOpenAdminPanel = { overlay = AppOverlay.AdminPanel },
                                onOpenAiAssistant = { overlay = AppOverlay.AiAssistant },
                                onSignOut = {
                                    scope.launch {
                                        viewModel.markOfflineNow()
                                        performSignOut(credentialManager, scope)
                                    }
                                },
                                onDeleteAccount = {
                                    scope.launch {
                                        val reauthOk = reauthenticateGoogleIfNeeded(context, credentialManager)
                                        if (!reauthOk) {
                                            snackbarHostState.showSnackbar("يرجى تأكيد هويتك بحساب Google لإتمام حذف الحساب.")
                                            return@launch
                                        }
                                        val deleteRes = viewModel.deleteCurrentAccountData()
                                        deleteRes.onSuccess { deletedListingIds ->
                                            deletedListingIds.forEach { adId ->
                                                runCatching { ListingMediaStore.deleteMedia(context, adId) }
                                            }
                                            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                                                .edit()
                                                .remove(KEY_VERIFIED_PREFIX + currentUserId)
                                                .apply()
                                            deleteCurrentAuthUserAndClearCredentials(context, credentialManager)
                                                .onSuccess {
                                                    val doneMsg = "تم حذف حسابك وجميع بياناتك بنجاح"
                                                    Toast.makeText(context, doneMsg, Toast.LENGTH_LONG).show()
                                                    onAccountDeleted(doneMsg)
                                                }
                                                .onFailure { authErr ->
                                                    snackbarHostState.showSnackbar(
                                                        toArabicErrorMessage(authErr, "تعذر حذف حساب المصادقة، يرجى إعادة المحاولة.")
                                                    )
                                                }
                                        }.onFailure { dbErr ->
                                            snackbarHostState.showSnackbar(
                                                toArabicErrorMessage(dbErr, "تعذر حذف بيانات الحساب من الخادم.")
                                            )
                                        }
                                    }
                                }
                            )
                        }

                        HarajBottomBar(
                            activeTab = activeTab,
                            unreadNotificationsCount = totalBellBadgeCount,
                            onSelectTab = { activeTab = it },
                            onAddClick = { overlay = AppOverlay.AddListing },
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )
                    }
                }

                if (showBannerBookingDialog) {
                    BannerBookingDialog(
                        walletPoints = walletPoints,
                        isBusy = isBusy || billingProcessing,
                        isGuest = false,
                        onRequireAuth = {},
                        onDismiss = { showBannerBookingDialog = false },
                        onBookWithPoints = { title, subtitle, imageKey, imageUrl, targetUrl, themeKey ->
                            viewModel.bookBannerWithPoints(
                                title = title,
                                subtitle = subtitle,
                                imageKey = imageKey,
                                imageUrl = imageUrl,
                                targetUrl = targetUrl,
                                themeKey = themeKey,
                                onDone = { showBannerBookingDialog = false }
                            )
                        },
                        onBookWithPlayBilling = { title, subtitle, imageKey, imageUrl, targetUrl, themeKey ->
                            billingManager.launchTargetPurchase(
                                context.findActivity(),
                                PlayPurchaseTarget.BannerBooking(
                                    title = title,
                                    subtitle = subtitle,
                                    imageKey = imageKey,
                                    imageUrl = imageUrl,
                                    targetUrl = targetUrl,
                                    themeKey = themeKey
                                )
                            )
                        }
                    )
                }
            }
        }
    }
}

/**
 * Official Haraj Bottom Navigation Bar (RTL right-to-left order):
 * الرئيسية | المفضلة | زر (+) بارز بالمنتصف | الإشعارات | الرسائل
 */
@Composable
private fun HarajBottomBar(
    activeTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    onAddClick: () -> Unit,
    unreadNotificationsCount: Int = 0,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 10.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(0.8.dp)
                    .background(MaterialTheme.colorScheme.outline)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(80.dp)
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                BottomNavItem(
                    label = "الرئيسية",
                    selected = activeTab == MainTab.HOME,
                    selectedIcon = Icons.Filled.Home,
                    unselectedIcon = Icons.Outlined.Home,
                    testTag = "nav_home",
                    onClick = { onSelectTab(MainTab.HOME) }
                )

                BottomNavItem(
                    label = "المفضلة",
                    selected = activeTab == MainTab.FAVORITES,
                    selectedIcon = Icons.Filled.Favorite,
                    unselectedIcon = Icons.Outlined.FavoriteBorder,
                    testTag = "nav_favorites",
                    onClick = { onSelectTab(MainTab.FAVORITES) }
                )

                // Prominent center (+) button lifted cleanly so "أضف عرض" is fully visible without clipping
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable(onClick = onAddClick)
                        .padding(horizontal = 6.dp)
                        .testTag("nav_add_listing")
                ) {
                    Box(
                        modifier = Modifier
                            .offset(y = (-8).dp)
                            .size(44.dp)
                            .shadow(6.dp, CircleShape)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(HarajBlue, HarajBlueDark))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "أضف عرض",
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Text(
                        text = "أضف عرض",
                        fontSize = 10.sp,
                        lineHeight = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.offset(y = (-4).dp)
                    )
                }

                BottomNavItem(
                    label = "الإشعارات",
                    selected = activeTab == MainTab.NOTIFICATIONS,
                    selectedIcon = Icons.Filled.Notifications,
                    unselectedIcon = Icons.Outlined.Notifications,
                    badgeCount = unreadNotificationsCount,
                    testTag = "nav_notifications",
                    onClick = { onSelectTab(MainTab.NOTIFICATIONS) }
                )

                BottomNavItem(
                    label = "الرسائل",
                    selected = activeTab == MainTab.CHATS,
                    selectedIcon = Icons.Filled.Forum,
                    unselectedIcon = Icons.Outlined.Forum,
                    testTag = "nav_chats",
                    onClick = { onSelectTab(MainTab.CHATS) }
                )
            }
        }
    }
}

@Composable
private fun BottomNavItem(
    label: String,
    selected: Boolean,
    selectedIcon: ImageVector,
    unselectedIcon: ImageVector,
    testTag: String,
    badgeCount: Int = 0,
    onClick: () -> Unit
) {
    val tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Icon(
                imageVector = if (selected) selectedIcon else unselectedIcon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(23.dp)
            )
            if (badgeCount > 0) {
                Box(
                    modifier = Modifier
                        .offset(x = 4.dp, y = (-3).dp)
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.error),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (badgeCount > 9) "9+" else "$badgeCount",
                        color = Color.White,
                        fontSize = 9.sp,
                        lineHeight = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
    }
}
