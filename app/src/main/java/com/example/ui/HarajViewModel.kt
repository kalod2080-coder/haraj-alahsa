package com.example.ui

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.ChatMediaHelper
import com.example.core.PlayPurchaseTarget
import com.example.core.SubscriptionTier
import com.example.core.isOfflineOrTransientError
import com.example.core.toArabicErrorMessage
import com.example.data.AdminNotification
import com.example.data.AiChatMessage
import com.example.data.AiListingDraft
import com.example.data.AppSettings
import com.example.data.ChatMessage
import com.example.data.Conversation
import com.example.data.CustomerNotification
import com.example.data.DEFAULT_COMMISSION_RATE
import com.example.data.FavoriteItem
import com.example.data.formatCommissionPercent
import com.example.data.HarajAdminConfig
import com.example.data.HarajAiRepository
import com.example.data.HarajConstants
import com.example.data.HarajRepository
import com.example.data.Listing
import com.example.data.ListingReport
import com.example.data.PaymentRequest
import com.example.data.PendingProfileDraft
import com.example.data.PromoBanner
import com.example.data.PublicSellerProfile
import com.example.data.Reply
import com.example.data.UserProfile
import com.example.data.WalletLog
import com.example.data.WalletPackage
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.UUID

private const val TAG = "HarajViewModel"
private const val STOP_TIMEOUT_MS = 5000L

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class MainTab {
    HOME, FAVORITES, NOTIFICATIONS, CHATS, PROFILE
}

class HarajViewModel(
    private val repository: HarajRepository,
    private val aiRepository: HarajAiRepository,
    val currentUserId: String,
    val currentUserEmail: String? = null,
    initialDraft: PendingProfileDraft = PendingProfileDraft(),
    onDraftConsumed: () -> Unit = {}
) : ViewModel() {

    val isAdmin: Boolean = HarajAdminConfig.isAdminEmail(currentUserEmail)

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow("الكل")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _selectedDistrict = MutableStateFlow("كل الأحياء")
    val selectedDistrict: StateFlow<String> = _selectedDistrict.asStateFlow()

    private val _selectedSortMode = MutableStateFlow("default")
    val selectedSortMode: StateFlow<String> = _selectedSortMode.asStateFlow()

    private val _nearbyOnly = MutableStateFlow(false)
    val nearbyOnly: StateFlow<Boolean> = _nearbyOnly.asStateFlow()

    private val _selectedListingId = MutableStateFlow<String?>(null)
    val selectedListingId: StateFlow<String?> = _selectedListingId.asStateFlow()

    private val _activeConversationId = MutableStateFlow<String?>(null)
    val activeConversationId: StateFlow<String?> = _activeConversationId.asStateFlow()

    private val _selectedSellerKey = MutableStateFlow<String?>(null)

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _isRefreshingHome = MutableStateFlow(false)
    val isRefreshingHome: StateFlow<Boolean> = _isRefreshingHome.asStateFlow()

    private val _recentLocalListings = MutableStateFlow<List<Listing>>(emptyList())
    private val _serverRefreshedListings = MutableStateFlow<List<Listing>>(emptyList())
    private val _serverRefreshedBanners = MutableStateFlow<List<PromoBanner>?>(null)

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val events = _events.asSharedFlow()

    private val viewedListingIds = mutableSetOf<String>()

    // AI Assistant state
    private val _aiMessages = MutableStateFlow(
        listOf(
            AiChatMessage(
                id = "welcome",
                isUser = false,
                text = "حياك الله في حراج الأحساء! أقدر أساعدك في تسعير سيارتك أو عقارك في الهفوف والمبرز والعيون، حساب عمولة 2.5%، أو صياغة إعلان مميز يسرّع البيع."
            )
        )
    )
    val aiMessages: StateFlow<List<AiChatMessage>> = _aiMessages.asStateFlow()

    private val _aiStreamingText = MutableStateFlow("")
    val aiStreamingText: StateFlow<String> = _aiStreamingText.asStateFlow()

    private val _aiBusy = MutableStateFlow(false)
    val aiBusy: StateFlow<Boolean> = _aiBusy.asStateFlow()

    private val _aiError = MutableStateFlow<String?>(null)
    val aiError: StateFlow<String?> = _aiError.asStateFlow()

    // Listing detail AI bid advisor state
    private val _bidAdviceText = MutableStateFlow("")
    val bidAdviceText: StateFlow<String> = _bidAdviceText.asStateFlow()

    private val _bidAdviceBusy = MutableStateFlow(false)
    val bidAdviceBusy: StateFlow<Boolean> = _bidAdviceBusy.asStateFlow()

    private val _bidAdviceError = MutableStateFlow<String?>(null)
    val bidAdviceError: StateFlow<String?> = _bidAdviceError.asStateFlow()

    // Add Listing AI draft state
    private val _draftBusy = MutableStateFlow(false)
    val draftBusy: StateFlow<Boolean> = _draftBusy.asStateFlow()

    private val _shouldTriggerWelcomeAlerts = MutableStateFlow(false)
    val shouldTriggerWelcomeAlerts: StateFlow<Boolean> = _shouldTriggerWelcomeAlerts.asStateFlow()

    fun consumeWelcomeAlertsTrigger() {
        _shouldTriggerWelcomeAlerts.value = false
    }

    init {
        viewModelScope.launch {
            repository.ensureProfileAndSeedMarketplace(initialDraft)
                .onSuccess { isNewUser ->
                    if (isNewUser) {
                        _shouldTriggerWelcomeAlerts.value = true
                    }
                    onDraftConsumed()
                }
                .onFailure { e ->
                    if (isOfflineOrTransientError(e)) {
                        Log.d(TAG, "Offline mode active; initial seed deferred gracefully.")
                    } else {
                        Log.w(TAG, "Profile seed warning: ${e.message}")
                    }
                }
        }
    }

    val commissionRate: StateFlow<Double> = repository.observeCommissionRate()
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            emit(DEFAULT_COMMISSION_RATE)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), DEFAULT_COMMISSION_RATE)

    private val demoAdsEnabled: StateFlow<Boolean> = repository.observeDemoAdsEnabled()
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            emit(true)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), true)

    // Two-tier error unwrapping for snapshots() streams with optimistic local listings & demo catalog merge
    val listingsState: StateFlow<UiState<List<Listing>>> = combine(
        repository.observeListings()
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                val root = fsError ?: error
                Log.w(TAG, "Error observing listings (falling back gracefully)", root)
                emit(emptyList())
            },
        _recentLocalListings,
        _serverRefreshedListings,
        demoAdsEnabled
    ) { remoteList, localRecent, serverRefreshed, showDemoAds ->
        val byId = linkedMapOf<String, Listing>()
        remoteList.forEach { if (it.id.isNotBlank()) byId[it.id] = it }
        serverRefreshed.forEach { item ->
            if (item.id.isNotBlank() && !byId.containsKey(item.id)) {
                byId[item.id] = item
            }
        }
        localRecent.forEach { item ->
            if (item.id.isNotBlank() && !byId.containsKey(item.id)) {
                byId[item.id] = item
            }
        }
        val combinedRemote = byId.values.toList()
        val merged = if (showDemoAds) {
            val remoteIds = combinedRemote.mapTo(mutableSetOf()) { it.id }
            val missingDemo = HarajConstants.GUEST_CATALOG_LISTINGS.filter { it.id !in remoteIds }
            (combinedRemote + missingDemo).sortedWith(
                compareByDescending<Listing> { it.pinned }
                    .thenByDescending { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
            )
        } else {
            combinedRemote
                .filter { !it.isDemoListing() }
                .sortedWith(
                    compareByDescending<Listing> { it.pinned }
                        .thenByDescending { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
                )
        }
        UiState.Success(merged)
    }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            UiState.Success(HarajConstants.GUEST_CATALOG_LISTINGS)
        )

    val filteredListings: StateFlow<UiState<List<Listing>>> = combine(
        listingsState,
        searchQuery,
        selectedCategory,
        selectedDistrict,
        selectedSortMode
    ) { state, query, category, district, sortMode ->
        when (state) {
            is UiState.Loading -> UiState.Loading
            is UiState.Error -> state
            is UiState.Success -> {
                val q = query.trim().lowercase()
                val baseFiltered = state.data.filter { item ->
                    val matchesCat = category == "الكل" || item.category == category ||
                        (category == "عقارات" && item.category == "عقارات الأحساء") ||
                        (category == "أجهزة وإلكترونيات" && item.category == "أجهزة") ||
                        (category == "أثاث ومفروشات" && item.category == "أثاث") ||
                        (category == "مواشي وطيور وحيوانات" && item.category == "مواشي") ||
                        (category == "تمر الأحساء ومنتجات زراعية" && item.category == "نوادر الأحساء") ||
                        (category == "وظائف وخدمات" && item.category == "خدمات")
                    val matchesDist = district == "كل الأحياء" || item.district == district
                    val matchesQuery = q.isEmpty() ||
                        item.title.lowercase().contains(q) ||
                        item.description.lowercase().contains(q) ||
                        item.district.lowercase().contains(q) ||
                        item.category.lowercase().contains(q)
                    matchesCat && matchesDist && matchesQuery
                }
                val sorted = when (sortMode) {
                    "price_low" -> baseFiltered.sortedWith(
                        compareBy<Listing> { if (it.price <= 0L) Long.MAX_VALUE else it.price }
                    )
                    "price_high" -> baseFiltered.sortedByDescending { it.price }
                    "latest" -> baseFiltered.sortedByDescending { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
                    else -> baseFiltered
                }
                UiState.Success(sorted)
            }
        }
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        UiState.Success(HarajConstants.GUEST_CATALOG_LISTINGS)
    )

    val profileState: StateFlow<UserProfile?> = repository.observeUserProfile(currentUserId)
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing profile", fsError ?: error)
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    val walletLogs: StateFlow<List<WalletLog>> = repository.observeWalletLogs(currentUserId)
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing wallet logs", fsError ?: error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val favorites: StateFlow<List<FavoriteItem>> = repository.observeFavorites(currentUserId)
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing favorites", fsError ?: error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val favoriteIds: StateFlow<Set<String>> = favorites
        .map { list -> list.map { it.listingId }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptySet())

    val conversations: StateFlow<List<Conversation>> = repository.observeConversations(currentUserId)
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing conversations", fsError ?: error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val selectedListingReplies: StateFlow<List<Reply>> = _selectedListingId
        .flatMapLatest { listingId ->
            if (listingId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeReplies(listingId)
        }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing replies", fsError ?: error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val activeMessages: StateFlow<List<ChatMessage>> = _activeConversationId
        .flatMapLatest { convId ->
            if (convId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeMessages(convId, currentUserId)
        }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing messages", fsError ?: error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val selectedSellerProfile: StateFlow<PublicSellerProfile?> = _selectedSellerKey
        .flatMapLatest { key ->
            if (key.isNullOrBlank()) flowOf(null)
            else repository.observePublicSellerProfile(key)
        }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val selectedSellerFollowersCount: StateFlow<Int> = _selectedSellerKey
        .flatMapLatest { key ->
            if (key.isNullOrBlank()) flowOf(0)
            else repository.observeSellerFollowersCount(key)
        }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            emit(0)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), 0)

    @OptIn(ExperimentalCoroutinesApi::class)
    val isFollowingSelectedSeller: StateFlow<Boolean> = _selectedSellerKey
        .flatMapLatest { key ->
            if (key.isNullOrBlank() || currentUserId.isBlank()) flowOf(false)
            else repository.observeIsFollowingSeller(currentUserId, key)
        }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            emit(false)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), false)

    val banners: StateFlow<List<PromoBanner>> = combine(
        repository.observeBanners()
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                Log.w(TAG, "Error observing banners", fsError ?: error)
                emit(emptyList())
            },
        _serverRefreshedBanners
    ) { live, refreshed ->
        if (live.isNotEmpty()) live else (refreshed ?: emptyList())
    }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val appSettings: StateFlow<AppSettings?> = repository.observeAppSettings()
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing app settings", fsError ?: error)
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    val adminReports: StateFlow<List<ListingReport>> = if (isAdmin) {
        repository.observeReports()
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                Log.w(TAG, "Error observing admin reports", fsError ?: error)
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())
    } else {
        MutableStateFlow<List<ListingReport>>(emptyList()).asStateFlow()
    }

    private val _adminUsersLoaded = MutableStateFlow(false)
    val adminUsersLoaded: StateFlow<Boolean> = _adminUsersLoaded.asStateFlow()

    private val _isRefreshingUsers = MutableStateFlow(false)
    val isRefreshingUsers: StateFlow<Boolean> = _isRefreshingUsers.asStateFlow()

    private val _manualUsers = MutableStateFlow<List<UserProfile>?>(null)

    private val liveAdminUsers: StateFlow<List<UserProfile>> = if (isAdmin) {
        repository.observeAllUsers()
            .map { list ->
                _adminUsersLoaded.value = true
                _manualUsers.value = null
                list
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                Log.w(TAG, "Error observing admin users", fsError ?: error)
                _adminUsersLoaded.value = true
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())
    } else {
        MutableStateFlow<List<UserProfile>>(emptyList()).asStateFlow()
    }

    val adminUsers: StateFlow<List<UserProfile>> = combine(
        liveAdminUsers,
        _manualUsers
    ) { live, manual ->
        manual ?: live
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    private val _manualNotifications = MutableStateFlow<List<AdminNotification>?>(null)

    private val liveAdminNotifications: StateFlow<List<AdminNotification>> = if (isAdmin) {
        repository.observeAdminNotifications()
            .map { list ->
                _manualNotifications.value = null
                list
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                Log.w(TAG, "Error observing admin notifications", fsError ?: error)
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())
    } else {
        MutableStateFlow<List<AdminNotification>>(emptyList()).asStateFlow()
    }

    val adminNotifications: StateFlow<List<AdminNotification>> = combine(
        liveAdminNotifications,
        _manualNotifications
    ) { live, manual ->
        manual ?: live
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val paymentRequests: StateFlow<List<PaymentRequest>> = if (isAdmin) {
        repository.observePaymentRequests()
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                Log.w(TAG, "Error observing payment requests", fsError ?: error)
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())
    } else {
        MutableStateFlow<List<PaymentRequest>>(emptyList()).asStateFlow()
    }

    val customerNotifications: StateFlow<List<CustomerNotification>> =
        repository.observeCustomerNotifications(currentUserId)
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                Log.w(TAG, "Error observing customer notifications", fsError ?: error)
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    // --- Admin User Search State ---
    private val _searchedUser = MutableStateFlow<UserProfile?>(null)
    val searchedUser: StateFlow<UserProfile?> = _searchedUser.asStateFlow()

    private val _searchUserMessage = MutableStateFlow<String?>(null)
    val searchUserMessage: StateFlow<String?> = _searchUserMessage.asStateFlow()

    // --- UI Filters & Selection ---

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
    }

    fun onCategorySelected(category: String) {
        _selectedCategory.value = category
    }

    fun onDistrictSelected(district: String) {
        _selectedDistrict.value = district
    }

    fun onSortModeSelected(mode: String) {
        _selectedSortMode.value = mode
    }

    fun toggleNearbyOnly(defaultDistrict: String = "الهفوف") {
        val next = !_nearbyOnly.value
        _nearbyOnly.value = next
        _selectedDistrict.value = if (next) defaultDistrict else "كل الأحياء"
    }

    fun selectListing(listingId: String?) {
        _selectedListingId.value = listingId
        _bidAdviceText.value = ""
        _bidAdviceError.value = null
        if (!listingId.isNullOrBlank()) {
            recordListingView(listingId)
        }
    }

    fun recordListingView(listingId: String) {
        if (listingId.isBlank() || !viewedListingIds.add(listingId)) return
        viewModelScope.launch {
            repository.incrementListingViews(listingId)
                .onFailure { e ->
                    Log.w(TAG, "View count increment ignored: ${e.message}")
                }
        }
    }

    fun selectConversation(convId: String?) {
        _activeConversationId.value = convId
    }

    // --- Actions ---

    fun toggleFavorite(listing: Listing) {
        val isFav = favoriteIds.value.contains(listing.id)
        viewModelScope.launch {
            repository.toggleFavorite(listing, isFav)
                .onSuccess {
                    _events.tryEmit(if (isFav) "تمت الإزالة من المفضلة" else "تمت الإضافة إلى المفضلة")
                }
                .onFailure { e ->
                    _events.tryEmit(e.localizedMessage ?: "تعذر تحديث المفضلة.")
                }
        }
    }

    fun publishListing(
        title: String,
        description: String,
        price: Long,
        category: String,
        district: String,
        imageKey: String,
        contactPhone: String,
        latitude: Double,
        longitude: Double,
        pinListing: Boolean,
        commissionPledged: Boolean,
        verifiedSeller: Boolean = false,
        pinPaidViaCard: Boolean = false,
        imageUrl: String = "",
        imageData: String = "",
        coverPhotoUri: Uri? = null,
        context: Context? = null,
        onPublished: (String) -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val encodedCover = if (imageData.isBlank() && coverPhotoUri != null && context != null) {
                withTimeoutOrNull(10_000L) {
                    withContext(Dispatchers.IO) {
                        ChatMediaHelper.compressImageToBase64(
                            context = context,
                            uri = coverPhotoUri,
                            maxBase64Chars = 320_000,
                            maxDimension = 720
                        ).orEmpty()
                    }
                }.orEmpty()
            } else {
                imageData
            }
            repository.publishListing(
                title = title,
                description = description,
                price = price,
                category = category,
                district = district,
                imageKey = imageKey,
                contactPhone = contactPhone,
                latitude = latitude,
                longitude = longitude,
                pinListing = pinListing,
                commissionPledged = commissionPledged,
                verifiedSeller = verifiedSeller,
                pinPaidViaCard = pinPaidViaCard,
                imageUrl = imageUrl,
                imageData = encodedCover
            ).onSuccess { newId ->
                if (newId != "offline_pending") {
                    val sellerNameVal = profileState.value?.effectiveName()?.takeIf { it.isNotBlank() }
                        ?: "عضو حراج الأحساء"
                    val optimistic = Listing(
                        id = newId,
                        userId = currentUserId,
                        sellerName = sellerNameVal,
                        title = title.trim(),
                        description = description.trim(),
                        price = price,
                        category = category,
                        district = district,
                        imageKey = imageKey,
                        imageUrl = imageUrl,
                        imageData = encodedCover,
                        contactPhone = contactPhone.trim(),
                        latitude = latitude,
                        longitude = longitude,
                        pinned = pinListing || pinPaidViaCard,
                        commissionPledged = commissionPledged,
                        verifiedSeller = verifiedSeller,
                        status = "active",
                        viewsCount = 1L,
                        createdAt = Timestamp.now()
                    )
                    _recentLocalListings.value = listOf(optimistic) +
                        _recentLocalListings.value.filterNot { it.id == newId }.take(9)
                    _searchQuery.value = ""
                    _selectedCategory.value = "الكل"
                    _selectedDistrict.value = "كل الأحياء"
                    _selectedSortMode.value = "default"
                }
                _events.tryEmit(
                    when {
                        pinPaidViaCard -> "تم نشر إعلانك وتثبيته في المقدمة (دفع مباشر بالبطاقة 👑)."
                        pinListing -> "تم نشر إعلانك وتثبيته في المقدمة (خُصم 15 عملة ذهبية 🪙)."
                        else -> "تم نشر إعلانك بنجاح في حراج الأحساء 🎉"
                    }
                )
                onPublished(newId)
            }.onFailure { e ->
                if (isOfflineOrTransientError(e)) {
                    _events.tryEmit("تم حفظ العرض محلياً وسيتم رفعه تلقائياً عند توفر الاتصال.")
                    onPublished("offline_pending")
                } else {
                    _events.tryEmit(toArabicErrorMessage(e, "تعذر نشر الإعلان حالياً، يرجى التحقق من البيانات والمحاولة مجدداً."))
                }
            }
            _isBusy.value = false
        }
    }

    fun postReply(listing: Listing, text: String, bidAmount: Long, onDone: () -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.postReply(listing, text, bidAmount)
                .onSuccess {
                    _events.tryEmit(if (bidAmount > 0) "تم إرسال السوم بنجاح!" else "تم إضافة ردك بنجاح.")
                    onDone()
                }
                .onFailure { e ->
                    _events.tryEmit(e.localizedMessage ?: "تعذر إرسال الرد.")
                }
            _isBusy.value = false
        }
    }

    fun toggleListingSold(listing: Listing) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.toggleListingSold(listing)
                .onSuccess {
                    _events.tryEmit(if (listing.status == "active") "تم تحديث الحالة إلى مباع" else "تمت إعادة تفعيل الإعلان")
                }
                .onFailure { e ->
                    _events.tryEmit(e.localizedMessage ?: "تعذر تحديث الحالة.")
                }
            _isBusy.value = false
        }
    }

    fun deleteListing(listing: Listing, onDeleted: () -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.deleteListing(listing)
                .onSuccess {
                    _events.tryEmit("تم حذف الإعلان بنجاح.")
                    onDeleted()
                }
                .onFailure { e ->
                    _events.tryEmit(e.localizedMessage ?: "تعذر حذف الإعلان.")
                }
            _isBusy.value = false
        }
    }

    fun updateListingDetails(
        listing: Listing,
        title: String,
        description: String,
        price: Long,
        district: String,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateListingDetails(listing, title, description, price, district)
                .onSuccess {
                    _events.tryEmit("تم تحديث الإعلان بنجاح.")
                    onDone()
                }
                .onFailure { e ->
                    _events.tryEmit(e.localizedMessage ?: "تعذر تحديث الإعلان.")
                }
            _isBusy.value = false
        }
    }

    fun pinExistingListing(listing: Listing) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.pinExistingListing(listing)
                .onSuccess {
                    _events.tryEmit("تم تثبيت إعلانك في المقدمة (خُصم 15 عملة ذهبية 🪙).")
                }
                .onFailure { e ->
                    _events.tryEmit(e.localizedMessage ?: "تعذر تثبيت الإعلان.")
                }
            _isBusy.value = false
        }
    }

    fun reportListing(
        listing: Listing,
        reason: String,
        details: String,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.reportListing(listing, reason, details)
                .onSuccess {
                    _events.tryEmit("تم استلام بلاغك بنجاح وسيُراجع من قِبل الإدارة.")
                    onDone()
                }
                .onFailure { e ->
                    _events.tryEmit(e.localizedMessage ?: "تعذر إرسال البلاغ.")
                }
            _isBusy.value = false
        }
    }

    fun topUpWallet(points: Long) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.topUpWalletPoints(points)
                .onSuccess {
                    _events.tryEmit("تم شحن محفظتك بـ $points عملة ذهبية 🪙!")
                }
                .onFailure { e ->
                    _events.tryEmit(e.localizedMessage ?: "تعذر شحن المحفظة.")
                }
            _isBusy.value = false
        }
    }

    fun submitCardPaymentRequest(
        pack: WalletPackage,
        cardHolder: String,
        cardLast4: String,
        userPhone: String,
        onSubmitted: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.submitPaymentRequest(pack, cardHolder, cardLast4, userPhone)
                .onSuccess {
                    onSubmitted()
                    _events.tryEmit("تم استلام طلبك بنجاح ⏳ جاري التحقق من العملية وإضافة العملات لحسابك خلال دقائق")
                }
                .onFailure { e ->
                    _events.tryEmit(e.localizedMessage ?: "تعذر إرسال طلب الشحن. تحقق من الاتصال وحاول مجدداً.")
                }
            _isBusy.value = false
        }
    }

    fun approvePaymentRequest(
        request: PaymentRequest,
        onApproved: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.approvePaymentRequest(request)
                .onSuccess { newBalance ->
                    onApproved()
                    _events.tryEmit("تم اعتماد طلب ${request.userName} وشحن ${request.points} عملة ذهبية ✅ (الرصيد الجديد: $newBalance)")
                }
                .onFailure { e ->
                    _events.tryEmit(e.localizedMessage ?: "تعذر اعتماد طلب الشحن.")
                }
            _isBusy.value = false
        }
    }

    fun rejectPaymentRequest(request: PaymentRequest) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.rejectPaymentRequest(request)
                .onSuccess {
                    _events.tryEmit("تم رفض طلب شحن ${request.userName} وإشعار العميل ❌")
                }
                .onFailure { e ->
                    _events.tryEmit(e.localizedMessage ?: "تعذر رفض طلب الشحن.")
                }
            _isBusy.value = false
        }
    }

    fun markCustomerNotificationRead(notifId: String) {
        if (notifId.isBlank()) return
        viewModelScope.launch {
            repository.markCustomerNotificationRead(currentUserId, notifId)
        }
    }

    fun markAllCustomerNotificationsRead(notifIds: List<String>) {
        if (notifIds.isEmpty()) return
        viewModelScope.launch {
            notifIds.distinct().forEach { id ->
                if (id.isNotBlank()) {
                    repository.markCustomerNotificationRead(currentUserId, id)
                }
            }
        }
    }

    fun bookBannerWithPoints(
        title: String,
        subtitle: String,
        imageKey: String,
        imageUrl: String,
        targetUrl: String,
        themeKey: String,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.bookBannerWithPoints(title, subtitle, imageKey, imageUrl, targetUrl, themeKey)
                .onSuccess {
                    onDone()
                    _events.tryEmit("تم حجز ونشر بنرك الإعلاني في الرئيسية بنجاح 📢🎉")
                }
                .onFailure { e ->
                    _events.tryEmit(e.localizedMessage ?: "تعذر حجز البنر الإعلاني.")
                }
            _isBusy.value = false
        }
    }

    fun payCommissionWithPoints(
        amountSar: Long,
        senderName: String,
        listingSerial: String,
        note: String,
        onCleared: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.payCommissionWithPoints(amountSar, senderName, listingSerial, note)
                .onSuccess {
                    onCleared()
                    _events.tryEmit("تم سداد العمولة ($amountSar ر.س) وتوثيق براءة الذمة في سجلك ✅🎉")
                }
                .onFailure { e ->
                    _events.tryEmit(e.localizedMessage ?: "تعذر سداد العمولة بالعملات الذهبية.")
                }
            _isBusy.value = false
        }
    }

    fun recordGooglePlayPurchase(
        target: PlayPurchaseTarget,
        productId: String,
        orderId: String,
        purchaseToken: String,
        onRecorded: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.recordVerifiedPlayPurchase(target, productId, orderId, purchaseToken)
                .onSuccess { appliedImmediately ->
                    onRecorded(appliedImmediately)
                    val msg = when {
                        !appliedImmediately -> "تم تأكيد الدفع عبر Google Play وحفظ الإيصال. سيتم التفعيل تلقائياً فور التحقق من الخادم ✅"
                        target is PlayPurchaseTarget.WalletCoins -> "تم الدفع بنجاح وتفعيل اشتراكك وشحن عملاتك الذهبية 🎉"
                        target is PlayPurchaseTarget.VipSubscription -> "تم الدفع وتفعيل ${target.tier.titleAr} لمدة 30 يوماً بنجاح 🎉"
                        target is PlayPurchaseTarget.PinListing -> "تم الدفع وتثبيت إعلانك في مقدمة الرئيسية بنجاح 👑"
                        target is PlayPurchaseTarget.BannerBooking -> "تم الدفع ونشر بنرك الإعلاني في الرئيسية بنجاح 📢🎉"
                        target is PlayPurchaseTarget.CommissionSettlement -> "تم سداد العمولة وتوثيق براءة الذمة بنجاح ✅🎉"
                        else -> "تم تأكيد الدفع عبر Google Play بنجاح ✅"
                    }
                    _events.tryEmit(msg)
                }
                .onFailure { e ->
                    _events.tryEmit(e.localizedMessage ?: "تمت عملية الشراء ولكن تعذر حفظ الإيصال، يرجى التواصل مع الدعم.")
                }
            _isBusy.value = false
        }
    }

    fun subscribeToVipTier(
        tier: SubscriptionTier,
        onPendingSubmitted: () -> Unit,
        onInsufficientPoints: (String) -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.subscribeToVipTier(tier)
                .onSuccess {
                    onPendingSubmitted()
                }
                .onFailure { e ->
                    val msg = e.localizedMessage ?: "تعذر إرسال طلب التوثيق والاشتراك."
                    if (msg.contains("غير كاف")) {
                        onInsufficientPoints(msg)
                    } else {
                        _events.tryEmit(msg)
                    }
                }
            _isBusy.value = false
        }
    }

    fun expireCurrentUserSubscription() {
        viewModelScope.launch {
            repository.expireSubscriptionIfNeeded(currentUserId)
        }
    }

    fun updateProfile(
        displayName: String,
        phone: String,
        defaultDistrict: String,
        bio: String? = null,
        email: String? = null,
        avatarData: String? = null,
        coverData: String? = null,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateProfilePreferences(displayName, phone, defaultDistrict, bio, email, avatarData, coverData)
                .onSuccess {
                    _events.tryEmit("تم حفظ تعديلات ملفك الشخصي بنجاح ✅")
                    onDone()
                }
                .onFailure { e ->
                    if (!isOfflineOrTransientError(e)) {
                        _events.tryEmit(e.localizedMessage ?: "تعذر حفظ البيانات.")
                    } else {
                        _events.tryEmit("تم حفظ التعديلات محلياً وستُزامَن عند عودة الاتصال.")
                        onDone()
                    }
                }
            _isBusy.value = false
        }
    }

    fun startChatWithSeller(listing: Listing, onOpened: (Conversation) -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.startOrGetConversation(listing)
                .onSuccess { conv ->
                    _activeConversationId.value = conv.id
                    onOpened(conv)
                }
                .onFailure { e ->
                    _events.tryEmit(toArabicErrorMessage(e, "تعذر بدء المحادثة، حاول مجدداً."))
                }
            _isBusy.value = false
        }
    }

    fun startDirectChatWithSeller(
        receiverId: String,
        receiverName: String,
        onOpened: (Conversation) -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.startDirectChatWithUser(receiverId, receiverName)
                .onSuccess { conv ->
                    _activeConversationId.value = conv.id
                    onOpened(conv)
                }
                .onFailure { e ->
                    _events.tryEmit(toArabicErrorMessage(e, "تعذر بدء المحادثة، حاول مجدداً."))
                }
            _isBusy.value = false
        }
    }

    fun startDirectChatWithCustomer(customer: UserProfile, onOpened: (Conversation) -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.startAdminDirectChat(customer)
                .onSuccess { conv ->
                    _activeConversationId.value = conv.id
                    onOpened(conv)
                }
                .onFailure { e ->
                    _events.tryEmit(toArabicErrorMessage(e, "تعذر فتح المحادثة مع العميل."))
                }
            _isBusy.value = false
        }
    }

    fun sendChatMessage(conversation: Conversation, text: String, onSent: () -> Unit) {
        viewModelScope.launch {
            repository.sendMessage(conversation, text)
                .onSuccess { onSent() }
                .onFailure { e -> _events.tryEmit(toArabicErrorMessage(e, "تعذر إرسال الرسالة، حاول مجدداً.")) }
        }
    }

    fun sendMediaMessage(
        conversation: Conversation,
        text: String,
        messageType: String,
        mediaData: String,
        mediaMime: String,
        localMediaUri: String = "",
        audioDurationSec: Int = 0,
        onSent: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.sendMessage(
                conversation = conversation,
                text = text,
                messageType = messageType,
                mediaData = mediaData,
                mediaMime = mediaMime,
                localMediaUri = localMediaUri,
                audioDurationSec = audioDurationSec
            ).onSuccess {
                onSent()
            }.onFailure { e ->
                _events.tryEmit(toArabicErrorMessage(e, "تعذر إرسال الوسائط، حاول مجدداً."))
            }
        }
    }

    // --- Gemini AI Features ---

    fun generateAiDraft(
        rawTitle: String,
        category: String,
        district: String,
        onResult: (AiListingDraft) -> Unit
    ) {
        if (rawTitle.trim().length < 3) {
            _events.tryEmit("اكتب عنواناً مبدئياً (3 أحرف على الأقل) ليقترح المساعد الوصف والسعر.")
            return
        }
        viewModelScope.launch {
            _draftBusy.value = true
            aiRepository.generateListingDraft(rawTitle.trim(), category, district)
                .onSuccess { draft ->
                    onResult(draft)
                    _events.tryEmit("تم تجهيز الوصف والسعر المقترح بالذكاء الاصطناعي!")
                }
                .onFailure { e ->
                    _events.tryEmit("تعذر تشغيل المساعد الذكي: ${e.localizedMessage ?: "خطأ في الاتصال"}")
                }
            _draftBusy.value = false
        }
    }

    fun requestBidAdvice(listing: Listing) {
        viewModelScope.launch {
            _bidAdviceBusy.value = true
            _bidAdviceError.value = null
            _bidAdviceText.value = ""
            aiRepository.streamBidAdvice(listing, commissionRate.value) { partial ->
                _bidAdviceText.value = partial
            }.onFailure { e ->
                _bidAdviceError.value = toArabicErrorMessage(e, "تعذر تحليل السعر حالياً.")
            }
            _bidAdviceBusy.value = false
        }
    }

    fun sendAiMessage(userText: String) {
        val clean = userText.trim()
        if (clean.isEmpty() || _aiBusy.value) return
        val historySnapshot = _aiMessages.value
        val userMsg = AiChatMessage(UUID.randomUUID().toString(), true, clean)
        _aiMessages.value = historySnapshot + userMsg
        _aiError.value = null
        _aiStreamingText.value = ""
        _aiBusy.value = true

        viewModelScope.launch {
            aiRepository.sendAssistantMessage(historySnapshot, clean, commissionRate.value) { partial ->
                _aiStreamingText.value = partial
            }.onSuccess { fullReply ->
                _aiMessages.value = _aiMessages.value + AiChatMessage(UUID.randomUUID().toString(), false, fullReply)
                _aiStreamingText.value = ""
            }.onFailure { e ->
                _aiStreamingText.value = ""
                _aiError.value = toArabicErrorMessage(e, "تعذر الحصول على رد من المساعد الذكي.")
            }
            _aiBusy.value = false
        }
    }

    // --- Admin Panel Actions ---

    fun addBanner(
        title: String,
        subtitle: String,
        imageKey: String,
        imageUrl: String,
        targetUrl: String,
        themeKey: String,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.addBanner(title, subtitle, imageKey, imageUrl, targetUrl, themeKey)
                .onSuccess {
                    _events.tryEmit("تم إضافة البنر الإعلاني بنجاح.")
                    onDone()
                }
                .onFailure { e ->
                    _events.tryEmit(e.localizedMessage ?: "تعذر إضافة البنر.")
                }
            _isBusy.value = false
        }
    }

    fun toggleBannerActive(banner: PromoBanner) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.toggleBannerActive(banner)
                .onSuccess {
                    _events.tryEmit(if (banner.active) "تم إخفاء البنر مؤقتاً." else "تم تفعيل البنر.")
                }
                .onFailure { e ->
                    _events.tryEmit(e.localizedMessage ?: "تعذر تحديث حالة البنر.")
                }
            _isBusy.value = false
        }
    }

    fun deleteBanner(bannerId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.deleteBanner(bannerId)
                .onSuccess { _events.tryEmit("تم حذف البنر الإعلاني.") }
                .onFailure { e -> _events.tryEmit(e.localizedMessage ?: "تعذر حذف البنر.") }
            _isBusy.value = false
        }
    }

    fun searchUserByEmail(email: String) {
        viewModelScope.launch {
            _isBusy.value = true
            _searchUserMessage.value = null
            _searchedUser.value = null
            repository.findUserByEmail(email)
                .onSuccess { user ->
                    if (user != null) {
                        _searchedUser.value = user
                    } else {
                        _searchUserMessage.value = "لم يتم العثور على مستخدم بهذا البريد الإلكتروني."
                    }
                }
                .onFailure { e ->
                    _searchUserMessage.value = e.localizedMessage ?: "تعذر البحث عن المستخدم."
                }
            _isBusy.value = false
        }
    }

    fun selectUserForTopUp(user: UserProfile) {
        _searchUserMessage.value = null
        _searchedUser.value = user
    }

    fun markAdminNotificationRead(notifId: String) {
        if (!isAdmin || notifId.isBlank()) return
        viewModelScope.launch {
            repository.markAdminNotificationRead(notifId)
        }
    }

    fun markAllAdminNotificationsRead(notifIds: List<String>) {
        if (!isAdmin || notifIds.isEmpty()) return
        viewModelScope.launch {
            notifIds.distinct().forEach { id ->
                if (id.isNotBlank()) {
                    repository.markAdminNotificationRead(id)
                }
            }
        }
    }

    fun refreshAdminCustomers() {
        if (!isAdmin || _isRefreshingUsers.value) return
        viewModelScope.launch {
            _isRefreshingUsers.value = true
            val usersRes = repository.refreshAllUsersFromServer()
            val notifsRes = repository.refreshAdminNotificationsFromServer()
            usersRes.onSuccess { list ->
                _adminUsersLoaded.value = true
                _manualUsers.value = list
                _events.tryEmit("تم تحديث قائمة العملاء (${list.size} عميل) 🔄")
            }.onFailure { e ->
                _events.tryEmit("تعذر التحديث من الخادم: ${e.localizedMessage ?: "تحقق من الاتصال"}")
            }
            notifsRes.onSuccess { list ->
                _manualNotifications.value = list
            }
            _isRefreshingUsers.value = false
        }
    }

    fun adminTopUpUserWallet(targetUser: UserProfile, amount: Long, note: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.adminTopUpUserWallet(targetUser.id.ifBlank { targetUser.userId }, amount, note)
                .onSuccess { newBalance ->
                    _searchedUser.value = targetUser.copy(walletPoints = newBalance)
                    _events.tryEmit("تم شحن $amount عملة ذهبية لـ ${targetUser.displayName}. الرصيد الجديد: $newBalance عملة ذهبية 🪙.")
                    onSuccess()
                }
                .onFailure { e ->
                    _events.tryEmit(e.localizedMessage ?: "تعذر شحن الرصيد.")
                }
            _isBusy.value = false
        }
    }

    fun adminApproveVerification(
        customer: UserProfile,
        tierOverride: SubscriptionTier? = null,
        onApproved: (Long) -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.adminApproveVerification(customer, tierOverride)
                .onSuccess { expiresAt ->
                    _events.tryEmit("تم اعتماد وتفعيل توثيق ${customer.effectiveName()} لمدة 30 يوماً ✅")
                    onApproved(expiresAt)
                }
                .onFailure { e ->
                    _events.tryEmit(e.localizedMessage ?: "تعذر اعتماد التوثيق.")
                }
            _isBusy.value = false
        }
    }

    fun adminRevokeVerification(
        customer: UserProfile,
        onRevoked: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.adminRevokeVerification(customer)
                .onSuccess {
                    _events.tryEmit("تم إيقاف وسحب توثيق ${customer.effectiveName()} 🚫")
                    onRevoked()
                }
                .onFailure { e ->
                    _events.tryEmit(e.localizedMessage ?: "تعذر إيقاف التوثيق.")
                }
            _isBusy.value = false
        }
    }

    fun adminRestoreVerification(
        customer: UserProfile,
        tierOverride: SubscriptionTier? = null,
        onRestored: (Long) -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.adminRestoreVerification(customer, tierOverride)
                .onSuccess { expiresAt ->
                    _events.tryEmit("تم إرجاع وتجديد توثيق ${customer.effectiveName()} لمدة 30 يوماً 🔄")
                    onRestored(expiresAt)
                }
                .onFailure { e ->
                    _events.tryEmit(e.localizedMessage ?: "تعذر إرجاع التوثيق.")
                }
            _isBusy.value = false
        }
    }

    fun adminToggleUserBan(customer: UserProfile, onDone: (Boolean) -> Unit = {}) {
        val nextBanned = !customer.isBanned
        viewModelScope.launch {
            _isBusy.value = true
            repository.adminSetUserBanned(customer, nextBanned)
                .onSuccess {
                    _manualUsers.value = _manualUsers.value?.map { u ->
                        if (u.effectiveUid() == customer.effectiveUid()) u.copy(isBanned = nextBanned) else u
                    }
                    _events.tryEmit(
                        if (nextBanned) "تم حظر حساب ${customer.effectiveName()} 🚫"
                        else "تم فك الحظر عن حساب ${customer.effectiveName()} ✅"
                    )
                    onDone(true)
                }
                .onFailure { e ->
                    _events.tryEmit(e.localizedMessage ?: "تعذر تحديث حالة حظر الحساب.")
                    onDone(false)
                }
            _isBusy.value = false
        }
    }

    suspend fun updateOnlinePresenceSuspend(online: Boolean) {
        repository.updatePresence(online)
    }

    suspend fun markOfflineNow() {
        repository.updatePresence(false)
    }

    suspend fun deleteCurrentAccountData(): Result<List<String>> {
        _isBusy.value = true
        return try {
            repository.deleteCurrentAccountData()
        } finally {
            _isBusy.value = false
        }
    }

    suspend fun submitAccountDeletionRequest(
        email: String,
        contactInfo: String,
        reason: String
    ): Result<String> {
        _isBusy.value = true
        return try {
            repository.submitAccountDeletionRequest(email, contactInfo, reason)
        } finally {
            _isBusy.value = false
        }
    }

    fun adminTogglePinListing(listing: Listing) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.adminTogglePinListing(listing)
                .onSuccess {
                    _events.tryEmit(if (listing.pinned) "تم إلغاء تثبيت الإعلان." else "تم تثبيت الإعلان مجاناً من الإدارة.")
                }
                .onFailure { e ->
                    _events.tryEmit(e.localizedMessage ?: "تعذر تحديث حالة التثبيت.")
                }
            _isBusy.value = false
        }
    }

    fun adminDeleteListing(listing: Listing) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.adminDeleteListing(listing)
                .onSuccess { _events.tryEmit("تم حذف الإعلان المخالف بنجاح.") }
                .onFailure { e -> _events.tryEmit(e.localizedMessage ?: "تعذر حذف الإعلان.") }
            _isBusy.value = false
        }
    }

    fun adminDeleteReport(reportId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.adminDeleteReport(reportId)
                .onSuccess { _events.tryEmit("تم إغلاق البلاغ وحذفه.") }
                .onFailure { e -> _events.tryEmit(e.localizedMessage ?: "تعذر حذف البلاغ.") }
            _isBusy.value = false
        }
    }

    fun saveCommissionRate(rate: Double) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateCommissionRate(rate)
                .onSuccess { saved ->
                    val label = formatCommissionPercent(saved)
                    _events.tryEmit("تم تحديث نسبة عمولة التطبيق إلى $label وتطبيقها مباشرة ✅")
                }
                .onFailure { e ->
                    _events.tryEmit(toArabicErrorMessage(e, "تعذر تحديث نسبة العمولة، تأكد من صلاحية المالك والاتصال."))
                }
            _isBusy.value = false
        }
    }

    fun saveAppSettings(
        minVersion: Long,
        minVersionName: String,
        updateUrl: String,
        updateMessage: String
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateAppSettings(minVersion, minVersionName, updateUrl, updateMessage)
                .onSuccess { _events.tryEmit("تم حفظ إعدادات التحديث الإجباري بنجاح.") }
                .onFailure { e -> _events.tryEmit(toArabicErrorMessage(e, "تعذر حفظ الإعدادات.")) }
            _isBusy.value = false
        }
    }

    fun seedRealisticListings() {
        viewModelScope.launch {
            _isBusy.value = true
            repository.seedRealisticListings()
                .onSuccess { count ->
                    if (count == 0) {
                        _events.tryEmit("الإعلانات الافتراضية الـ 50 منشورة مسبقاً بالفعل ✅")
                    } else {
                        _events.tryEmit("تم نشر $count إعلاناً واقعياً متنوعاً بنجاح (أول 6 مثبتة 👑) ✅")
                    }
                }
                .onFailure { e ->
                    _events.tryEmit(e.localizedMessage ?: "تعذر نشر الإعلانات الافتراضية.")
                }
            _isBusy.value = false
        }
    }

    fun deleteSeedListings() {
        viewModelScope.launch {
            _isBusy.value = true
            repository.deleteSeedListings()
                .onSuccess { count ->
                    if (count == 0) {
                        _events.tryEmit("تم إخفاء جميع الإعلانات الافتراضية من الصفحة الرئيسية بنجاح 🗑️")
                    } else {
                        _events.tryEmit("تم حذف $count إعلاناً افتراضياً وإخفاؤها من الرئيسية بنجاح 🗑️")
                    }
                }
                .onFailure { e ->
                    _events.tryEmit(e.localizedMessage ?: "تعذر حذف الإعلانات الافتراضية.")
                }
            _isBusy.value = false
        }
    }

    fun selectPublicSeller(sellerKey: String?) {
        _selectedSellerKey.value = sellerKey
    }

    fun toggleFollowSeller(sellerKey: String, sellerName: String) {
        if (sellerKey.isBlank()) return
        val currentlyFollowing = isFollowingSelectedSeller.value
        viewModelScope.launch {
            _isBusy.value = true
            repository.toggleFollowSeller(sellerKey, sellerName, currentlyFollowing)
                .onSuccess { nowFollowing ->
                    _events.tryEmit(
                        if (nowFollowing) "تمت متابعة $sellerName ✓"
                        else "تم إلغاء متابعة $sellerName"
                    )
                }
                .onFailure { e ->
                    _events.tryEmit(e.localizedMessage ?: "تعذر تحديث حالة المتابعة.")
                }
            _isBusy.value = false
        }
    }

    fun refreshHomeData() {
        if (_isRefreshingHome.value) return
        viewModelScope.launch {
            _isRefreshingHome.value = true
            repository.refreshListingsAndBannersFromServer()
                .onSuccess { (freshListings, freshBanners) ->
                    _serverRefreshedListings.value = freshListings
                    if (freshBanners.isNotEmpty()) {
                        _serverRefreshedBanners.value = freshBanners
                    }
                    _events.tryEmit("تم تحديث أحدث الإعلانات والبنرات بنجاح ✓")
                }
                .onFailure { e ->
                    _events.tryEmit(toArabicErrorMessage(e, "تم عرض آخر نسخة محفوظة من الإعلانات."))
                }
            _isRefreshingHome.value = false
        }
    }
}

