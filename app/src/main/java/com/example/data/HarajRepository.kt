package com.example.data

import com.example.core.OperationType
import com.example.core.PlayPurchaseTarget
import com.example.core.SUBSCRIPTION_DURATION_MS
import com.example.core.SubscriptionTier
import com.example.core.handleFirestoreError
import com.example.core.isOfflineOrTransientError
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class HarajRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    companion object {
        const val BANNED_ACCOUNT_MESSAGE = "تم حظر حسابك لمخالفة شروط استخدام حراج الأحساء"
        private const val ADMIN_NOTIF_DEDUPE_MS = 5_000L
        private val lastNotifiedByUid = mutableMapOf<String, Long>()

        private fun canEmitAdminNotification(uid: String): Boolean {
            synchronized(lastNotifiedByUid) {
                val now = System.currentTimeMillis()
                val prev = lastNotifiedByUid[uid] ?: 0L
                return (now - prev >= ADMIN_NOTIF_DEDUPE_MS)
            }
        }

        private fun markAdminNotificationEmitted(uid: String) {
            synchronized(lastNotifiedByUid) {
                lastNotifiedByUid[uid] = System.currentTimeMillis()
            }
        }
    }
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("يجب تسجيل الدخول بحساب Google أولاً.")

    private fun currentDisplayName(): String =
        auth.currentUser?.displayName?.takeIf { it.isNotBlank() }?.take(80)
            ?: "عضو حراج الأحساء"

    private val listingCollectionById = ConcurrentHashMap<String, String>()

    private suspend fun resolveListingRef(listingId: String): DocumentReference {
        val known = listingCollectionById[listingId]
        if (known == "ads") return db.collection("ads").document(listingId)
        if (known == "listings") return db.collection("listings").document(listingId)
        val existsInAds = runCatching {
            db.collection("ads").document(listingId).get().await().exists()
        }.getOrDefault(false)
        return if (existsInAds) {
            listingCollectionById[listingId] = "ads"
            db.collection("ads").document(listingId)
        } else {
            db.collection("listings").document(listingId)
        }
    }

    // --- Real-time Streams ---

    fun observeListings(): Flow<List<Listing>> = combine(
        db.collection("ads")
            .whereIn("status", listOf("active", "sold"))
            .snapshots(),
        db.collection("listings")
            .whereIn("status", listOf("active", "sold"))
            .snapshots()
    ) { adsSnap, legacySnap ->
        val merged = linkedMapOf<String, Listing>()
        adsSnap.toObjects(Listing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE).forEach { item ->
            if (item.id.isNotBlank()) {
                listingCollectionById[item.id] = "ads"
                merged[item.id] = item
            }
        }
        legacySnap.toObjects(Listing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE).forEach { item ->
            if (item.id.isNotBlank() && !merged.containsKey(item.id)) {
                listingCollectionById[item.id] = "listings"
                merged[item.id] = item
            }
        }
        merged.values.sortedWith(
            compareByDescending<Listing> { it.pinned }
                .thenByDescending { it.createdAt ?: Timestamp(253402300799L, 0) }
        )
    }

    fun observeCommissionRate(): Flow<Double> =
        db.collection("app_settings").document("general")
            .snapshots()
            .map { snap ->
                val raw = (snap.get("commission_rate") as? Number)?.toDouble()
                if (raw != null && raw.isFinite()) raw.coerceIn(0.0, 50.0) else DEFAULT_COMMISSION_RATE
            }

    suspend fun updateCommissionRate(rate: Double): Result<Double> {
        val path = "app_settings/general"
        return try {
            requireAdmin()
            require(rate.isFinite() && rate in 0.0..50.0) { "يرجى إدخال نسبة عمولة صالحة بين 0% و 50%." }
            val safeRate = kotlin.math.round(rate * 100.0) / 100.0
            val adminEmail = auth.currentUser?.email?.trim()?.lowercase().orEmpty()
            db.collection("app_settings").document("general")
                .set(
                    mapOf(
                        "commission_rate" to safeRate,
                        "updatedBy" to adminEmail,
                        "updatedAt" to FieldValue.serverTimestamp()
                    ),
                    SetOptions.merge()
                ).await()
            Result.success(safeRate)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> =
        db.collection("users").document(userId)
            .snapshots()
            .map { snap ->
                if (snap.exists()) UserProfile.fromSnapshot(snap) else null
            }

    fun observeWalletLogs(userId: String): Flow<List<WalletLog>> =
        db.collection("users").document(userId)
            .collection("wallet_logs")
            .snapshots()
            .map { snap ->
                snap.toObjects(WalletLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    fun observeFavorites(userId: String): Flow<List<FavoriteItem>> =
        db.collection("users").document(userId)
            .collection("favorites")
            .snapshots()
            .map { snap ->
                snap.toObjects(FavoriteItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    fun observeReplies(listingId: String): Flow<List<Reply>> = combine(
        db.collection("ads").document(listingId)
            .collection("replies")
            .whereEqualTo("listingId", listingId)
            .snapshots(),
        db.collection("listings").document(listingId)
            .collection("replies")
            .whereEqualTo("listingId", listingId)
            .snapshots()
    ) { adsReplies, legacyReplies ->
        val merged = linkedMapOf<String, Reply>()
        adsReplies.toObjects(Reply::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE).forEach {
            if (it.id.isNotBlank()) merged[it.id] = it
        }
        legacyReplies.toObjects(Reply::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE).forEach {
            if (it.id.isNotBlank() && !merged.containsKey(it.id)) merged[it.id] = it
        }
        merged.values.sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
    }

    fun observeConversations(userId: String): Flow<List<Conversation>> =
        db.collection("conversations")
            .whereArrayContains("participantUids", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(Conversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
            }

    fun observeMessages(conversationId: String, userId: String): Flow<List<ChatMessage>> =
        db.collection("conversations").document(conversationId)
            .collection("messages")
            .whereArrayContains("participantUids", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.createdAt ?: Timestamp(0, 0) }
            }

    // --- Initial Profile & Marketplace Seed ---

    suspend fun ensureProfileAndSeedMarketplace(
        pendingDraft: PendingProfileDraft = PendingProfileDraft(),
        emitNotification: Boolean = true
    ): Result<Boolean> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val userEmail = auth.currentUser?.email?.trim()?.lowercase().orEmpty()
            val userRef = db.collection("users").document(uid)
            path = userRef.path
            val userSnap = try {
                userRef.get().await()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (isOfflineOrTransientError(e)) {
                    runCatching { userRef.get(Source.CACHE).await() }.getOrNull()
                } else {
                    null
                }
            }

            val isNewUser = userSnap == null || !userSnap.exists()
            val existingName = userSnap?.let {
                it.getString("name").orEmpty().ifBlank { it.getString("displayName").orEmpty() }
            }.orEmpty()
            val existingPhone = userSnap?.getString("phone").orEmpty()
            val existingPoints = userSnap?.let {
                (it.data?.get("walletPoints") as? Number)?.toLong()
                    ?: (it.data?.get("points") as? Number)?.toLong()
            } ?: 50L
            val existingIsVerified = userSnap?.let {
                (it.data?.get("isVerified") as? Boolean)
                    ?: (it.data?.get("verified") as? Boolean)
            } ?: false
            val existingIsBanned = userSnap?.let {
                (it.data?.get("isBanned") as? Boolean)
                    ?: (it.data?.get("banned") as? Boolean)
            } ?: false
            if (existingIsBanned && !HarajAdminConfig.isAdminEmail(userEmail)) {
                return Result.failure(IllegalStateException(BANNED_ACCOUNT_MESSAGE))
            }

            val chosenName = pendingDraft.displayName.trim()
                .ifBlank { existingName }
                .ifBlank { currentDisplayName() }
                .take(80)
            val chosenPhone = pendingDraft.phone.trim()
                .ifBlank { existingPhone }
                .take(24)
            val nowMs = System.currentTimeMillis()

            val userData = mutableMapOf<String, Any>(
                "uid" to uid,
                "userId" to uid,
                "name" to chosenName,
                "displayName" to chosenName,
                "points" to existingPoints,
                "walletPoints" to existingPoints,
                "isVerified" to existingIsVerified,
                "isOnline" to true,
                "lastActiveAt" to nowMs,
                "lastLoginAt" to nowMs,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (userEmail.isNotBlank()) {
                userData["email"] = userEmail.take(160)
            }
            if (chosenPhone.isNotBlank()) {
                userData["phone"] = chosenPhone
            }
            if (isNewUser) {
                userData["defaultDistrict"] = "الهفوف"
                userData["createdAt"] = FieldValue.serverTimestamp()
            }

            try {
                userRef.set(userData, SetOptions.merge()).await()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!isOfflineOrTransientError(e)) throw e
            }

            if (isNewUser && userSnap != null && !userSnap.exists()) {
                runCatching {
                    userRef.collection("wallet_logs").document("welcome_${uid.take(12)}").set(
                        mapOf(
                            "userId" to uid,
                            "title" to "رصيد ترحيبي عند انضمامك لحراج الأحساء",
                            "delta" to 50L,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            // Always record a live admin notification document on every signup/login (no exclusions)
            if (emitNotification && canEmitAdminNotification(uid)) {
                emitAdminNotification(
                    uid = uid,
                    userName = chosenName,
                    userPhone = chosenPhone,
                    userEmail = userEmail,
                    nowMs = nowMs
                )
            }

            // Seed realistic Al-Ahsa listings once if marketplace is empty
            val existingListings = try {
                db.collection("listings")
                    .whereIn("status", listOf("active", "sold"))
                    .limit(1)
                    .get()
                    .await()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (isOfflineOrTransientError(e)) null else throw e
            }
            if (existingListings != null && existingListings.isEmpty) {
                seedInitialAhsaListings(uid, currentDisplayName())
            }
            Result.success(isNewUser)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (e.message == BANNED_ACCOUNT_MESSAGE) {
                return Result.failure(e)
            }
            if (isOfflineOrTransientError(e)) {
                return Result.success(false)
            }
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private suspend fun seedInitialAhsaListings(ownerUid: String, sellerName: String) {
        val demoEnabled = runCatching {
            val doc = db.collection("app_settings").document("demo_ads").get().await()
            !doc.exists() || (doc.getBoolean("enabled") ?: true)
        }.getOrDefault(true)
        if (!demoEnabled) return

        val batch = db.batch()
        SeedCatalog.ITEMS.forEach { spec ->
            val district = HarajConstants.districtByName(spec.district)
            val payload = mapOf<String, Any>(
                "userId" to ownerUid,
                "sellerName" to spec.sellerName.take(80),
                "title" to spec.title.take(120),
                "description" to spec.description.take(2500),
                "price" to spec.price,
                "category" to spec.category,
                "district" to spec.district,
                "imageKey" to spec.imageKey,
                "contactPhone" to "",
                "serialNumber" to spec.serialNumber,
                "viewsCount" to spec.viewsCount,
                "latitude" to district.latitude,
                "longitude" to district.longitude,
                "pinned" to spec.pinned,
                "commissionPledged" to true,
                "verifiedSeller" to spec.verifiedSeller,
                "isDemoAd" to true,
                "status" to "active",
                "highestBid" to 0L,
                "repliesCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            batch.set(db.collection("listings").document(spec.id), payload)
        }
        batch.commit().await()
    }

    // --- Listing Creation (saved to 'ads' collection with mandatory commission pledge & optional pin deduction) ---

    suspend fun publishListing(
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
        imageData: String = ""
    ): Result<String> {
        var path = "ads"
        return try {
            val uid = requireUserId()
            require(commissionPledged) { "يجب الموافقة على تعهد دفع عمولة التطبيق قبل نشر الإعلان." }
            val cleanTitle = title.trim().take(120)
            val cleanDesc = description.trim().take(2500)
            require(cleanTitle.length in 3..120) { "عنوان الإعلان يجب أن يكون بين 3 و120 حرفاً." }
            require(cleanDesc.length in 5..2500) { "وصف الإعلان يجب أن يكون بين 5 و2500 حرف." }
            require(price in 0..100000000) { "السعر المدخل غير صالح." }
            val safeCategory = if (category in HarajConstants.PUBLISH_CATEGORIES) category else "أخرى"
            val safeDistrict = if (district in HarajConstants.DISTRICTS.map { it.name }) district else "الهفوف"
            val fallbackDistrictObj = HarajConstants.districtByName(safeDistrict)
            val safeLat = if (latitude.isFinite() && latitude in -90.0..90.0) latitude else fallbackDistrictObj.latitude
            val safeLng = if (longitude.isFinite() && longitude in -180.0..180.0) longitude else fallbackDistrictObj.longitude
            val safeImageKey = imageKey.trim().ifBlank { defaultImageForCategory(safeCategory) }.take(80)

            val listingId = "ad_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val serialNum = 1050000L + (kotlin.math.abs(listingId.hashCode().toLong()) % 899999L)
            val listingRef = db.collection("ads").document(listingId)
            val userRef = db.collection("users").document(uid)
            path = listingRef.path
            listingCollectionById[listingId] = "ads"

            val callerEmail = auth.currentUser?.email?.trim()?.lowercase().orEmpty()
            val callerSnap = withTimeoutOrNull(10_000L) {
                runCatching { userRef.get().await() }.getOrNull()
            } ?: runCatching { userRef.get(Source.CACHE).await() }.getOrNull()
            if (!HarajAdminConfig.isAdminEmail(callerEmail)) {
                val isBanned = callerSnap?.let {
                    (it.data?.get("isBanned") as? Boolean)
                        ?: (it.data?.get("banned") as? Boolean)
                } ?: false
                if (isBanned) {
                    return Result.failure(IllegalStateException(BANNED_ACCOUNT_MESSAGE))
                }
            }

            val profileSellerName = callerSnap?.let {
                (it.getString("displayName") ?: it.getString("name")).orEmpty().trim()
            }.orEmpty()
            val safeSellerName = profileSellerName.ifBlank { currentDisplayName() }.ifBlank { "عضو حراج الأحساء" }.take(80)

            val shouldPin = pinListing || pinPaidViaCard
            val shouldDeductPointsForPin = pinListing && !pinPaidViaCard

            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "sellerName" to safeSellerName,
                "title" to cleanTitle,
                "description" to cleanDesc,
                "price" to price,
                "category" to safeCategory,
                "district" to safeDistrict,
                "imageKey" to safeImageKey,
                "serialNumber" to serialNum,
                "viewsCount" to 1L,
                "latitude" to safeLat,
                "longitude" to safeLng,
                "pinned" to shouldPin,
                "commissionPledged" to true,
                "verifiedSeller" to verifiedSeller,
                "status" to "active",
                "highestBid" to 0L,
                "repliesCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (contactPhone.isNotBlank()) {
                payload["contactPhone"] = contactPhone.trim().take(24)
            }
            val cleanImageUrl = imageUrl.trim()
            if (cleanImageUrl.isNotEmpty() && HarajAdminConfig.isSafeHttpUrl(cleanImageUrl)) {
                payload["imageUrl"] = cleanImageUrl.take(500)
            }
            val cleanImageData = imageData.trim()
            if (cleanImageData.isNotEmpty() && cleanImageData.length <= 340_000) {
                payload["imageData"] = cleanImageData
            }

            if (shouldDeductPointsForPin) {
                try {
                    withTimeout(10_000L) {
                        db.runTransaction { tx ->
                            val userSnap = tx.get(userRef)
                            val currentPoints = userSnap.getLong("walletPoints") ?: userSnap.getLong("points") ?: 0L
                            if (currentPoints < PIN_COST_POINTS) {
                                throw IllegalStateException("رصيد محفظتك غير كافٍ لتثبيت الإعلان (المطلوب 15 عملة ذهبية).")
                            }
                            tx.update(
                                userRef,
                                mapOf(
                                    "walletPoints" to (currentPoints - PIN_COST_POINTS),
                                    "points" to (currentPoints - PIN_COST_POINTS),
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                            val logRef = userRef.collection("wallet_logs").document("pin_$listingId")
                            tx.set(
                                logRef,
                                mapOf(
                                    "userId" to uid,
                                    "title" to "تثبيت إعلان: ${cleanTitle.take(40)}",
                                    "delta" to -PIN_COST_POINTS,
                                    "createdAt" to FieldValue.serverTimestamp()
                                )
                            )
                            tx.set(listingRef, payload)
                        }.await()
                    }
                } catch (e: TimeoutCancellationException) {
                    val batch = db.batch()
                    batch.set(listingRef, payload)
                    batch.update(userRef, "walletPoints", FieldValue.increment(-PIN_COST_POINTS))
                    batch.commit()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    val isPerm = e is FirebaseFirestoreException && e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED
                    if (isPerm && payload.containsKey("verifiedSeller")) {
                        payload.remove("verifiedSeller")
                        withTimeout(10_000L) {
                            db.runTransaction { tx ->
                                val userSnap = tx.get(userRef)
                                val currentPoints = userSnap.getLong("walletPoints") ?: userSnap.getLong("points") ?: 0L
                                if (currentPoints < PIN_COST_POINTS) {
                                    throw IllegalStateException("رصيد محفظتك غير كافٍ لتثبيت الإعلان (المطلوب 15 عملة ذهبية).")
                                }
                                tx.update(
                                    userRef,
                                    mapOf(
                                        "walletPoints" to (currentPoints - PIN_COST_POINTS),
                                        "points" to (currentPoints - PIN_COST_POINTS),
                                        "updatedAt" to FieldValue.serverTimestamp()
                                    )
                                )
                                val logRef = userRef.collection("wallet_logs").document("pin_$listingId")
                                tx.set(
                                    logRef,
                                    mapOf(
                                        "userId" to uid,
                                        "title" to "تثبيت إعلان: ${title.trim().take(40)}",
                                        "delta" to -PIN_COST_POINTS,
                                        "createdAt" to FieldValue.serverTimestamp()
                                    )
                                )
                                tx.set(listingRef, payload)
                            }.await()
                        }
                    } else if (isOfflineOrTransientError(e)) {
                        // Queue offline write locally without blocking or showing an offline error
                        val batch = db.batch()
                        batch.set(listingRef, payload)
                        batch.update(userRef, "walletPoints", FieldValue.increment(-PIN_COST_POINTS))
                        batch.commit()
                    } else {
                        throw e
                    }
                }
            } else {
                try {
                    withTimeout(10_000L) {
                        listingRef.set(payload).await()
                    }
                } catch (e: TimeoutCancellationException) {
                    // Leave write queued in Firestore local persistence so publishing completes instantaneously
                    listingRef.set(payload)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    val isPerm = e is FirebaseFirestoreException && e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED
                    if (isPerm && payload.containsKey("verifiedSeller")) {
                        payload.remove("verifiedSeller")
                        withTimeout(10_000L) {
                            listingRef.set(payload).await()
                        }
                    } else if (!isOfflineOrTransientError(e)) {
                        throw e
                    }
                }
            }
            Result.success(listingId)
        } catch (e: TimeoutCancellationException) {
            Result.success("offline_pending")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (isOfflineOrTransientError(e)) {
                return Result.success("offline_pending")
            }
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    private fun defaultImageForCategory(category: String): String = when (category) {
        "سيارات", "معدات ثقيلة" -> "img_ahsa_car"
        "عقارات", "عقارات الأحساء", "أثاث ومفروشات", "أثاث" -> "img_ahsa_villa"
        "أجهزة وإلكترونيات", "أجهزة" -> "img_ahsa_electronics"
        else -> "img_ahsa_dates"
    }

    suspend fun updateListingDetails(
        listing: Listing,
        title: String,
        description: String,
        price: Long,
        district: String
    ): Result<Unit> {
        val path = "ads/${listing.id}"
        return try {
            val uid = requireUserId()
            check(listing.userId == uid) { "يمكن للمعلن فقط تعديل الإعلان." }
            require(title.trim().length in 3..120) { "عنوان الإعلان يجب أن يكون بين 3 و120 حرفاً." }
            require(description.trim().length in 5..2500) { "وصف الإعلان يجب أن يكون بين 5 و2500 حرف." }
            require(price in 0..100000000) { "السعر غير صالح." }
            require(district in HarajConstants.DISTRICTS.map { it.name }) { "الحي غير صالح." }
            val dist = HarajConstants.districtByName(district)
            resolveListingRef(listing.id)
                .update(
                    mapOf(
                        "title" to title.trim(),
                        "description" to description.trim(),
                        "price" to price,
                        "district" to district,
                        "latitude" to dist.latitude,
                        "longitude" to dist.longitude,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun pinExistingListing(listing: Listing): Result<Unit> {
        val path = "ads/${listing.id}"
        return try {
            val uid = requireUserId()
            check(listing.userId == uid) { "يمكن للمعلن فقط تثبيت إعلانه." }
            check(!listing.pinned) { "هذا الإعلان مثبّت بالفعل." }
            val userRef = db.collection("users").document(uid)
            val listingRef = resolveListingRef(listing.id)
            db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                val currentPoints = userSnap.getLong("walletPoints") ?: userSnap.getLong("points") ?: 0L
                if (currentPoints < PIN_COST_POINTS) {
                    throw IllegalStateException("رصيدك غير كافٍ لتثبيت الإعلان (المطلوب 15 عملة ذهبية).")
                }
                tx.update(
                    userRef,
                    mapOf(
                        "walletPoints" to (currentPoints - PIN_COST_POINTS),
                        "points" to (currentPoints - PIN_COST_POINTS),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    listingRef,
                    mapOf(
                        "pinned" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                val logRef = userRef.collection("wallet_logs")
                    .document("pin_${listing.id}_${System.currentTimeMillis().toString().takeLast(5)}")
                tx.set(
                    logRef,
                    mapOf(
                        "userId" to uid,
                        "title" to "تثبيت إعلان: ${listing.title.take(40)}",
                        "delta" to -PIN_COST_POINTS,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun incrementListingViews(listingId: String): Result<Unit> {
        val path = "ads/$listingId"
        return try {
            requireUserId()
            resolveListingRef(listingId)
                .update("viewsCount", FieldValue.increment(1L))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun reportListing(listing: Listing, reason: String, details: String): Result<Unit> {
        val reportId = "rpt_${UUID.randomUUID().toString().replace("-", "").take(14)}"
        val path = "reports/$reportId"
        return try {
            val uid = requireUserId()
            require(reason.trim().length in 2..100) { "اختر سبب البلاغ." }
            val payload = mutableMapOf<String, Any>(
                "listingId" to listing.id,
                "listingTitle" to listing.title.take(120),
                "reporterId" to uid,
                "reason" to reason.trim().take(100),
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (details.isNotBlank()) {
                payload["details"] = details.trim().take(500)
            }
            db.collection("reports").document(reportId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleListingSold(listing: Listing): Result<Unit> {
        val path = "ads/${listing.id}"
        return try {
            val uid = requireUserId()
            check(listing.userId == uid) { "يمكن للمعلن فقط تحديث حالة الإعلان." }
            val nextStatus = if (listing.status == "active") "sold" else "active"
            resolveListingRef(listing.id)
                .update(
                    mapOf(
                        "status" to nextStatus,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteListing(listing: Listing): Result<Unit> {
        val path = "ads/${listing.id}"
        return try {
            val uid = requireUserId()
            check(listing.userId == uid) { "يمكن للمعلن فقط حذف الإعلان." }
            resolveListingRef(listing.id).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Replies & Bids (السوم) ---

    suspend fun postReply(listing: Listing, text: String, bidAmount: Long): Result<Unit> {
        val replyId = "rep_${UUID.randomUUID().toString().replace("-", "").take(14)}"
        val path = "ads/${listing.id}/replies/$replyId"
        return try {
            val uid = requireUserId()
            require(text.trim().length in 1..600) { "اكتب نص الرد أو السوم." }
            require(bidAmount in 0..100000000) { "قيمة السوم غير صالحة." }

            val listingRef = resolveListingRef(listing.id)
            val replyRef = listingRef.collection("replies").document(replyId)

            val newHighest = maxOf(listing.highestBid, bidAmount)
            val batch = db.batch()
            batch.set(
                replyRef,
                mapOf(
                    "listingId" to listing.id,
                    "listingOwnerId" to listing.userId,
                    "userId" to uid,
                    "authorName" to currentDisplayName(),
                    "text" to text.trim(),
                    "bidAmount" to bidAmount,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                listingRef,
                mapOf(
                    "highestBid" to newHighest,
                    "repliesCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Favorites ---

    suspend fun toggleFavorite(listing: Listing, isCurrentlyFavorite: Boolean): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val favRef = db.collection("users").document(uid)
                .collection("favorites").document(listing.id)
            path = favRef.path
            if (isCurrentlyFavorite) {
                favRef.delete().await()
            } else {
                favRef.set(
                    mapOf(
                        "listingId" to listing.id,
                        "title" to listing.title.take(120),
                        "price" to listing.price,
                        "district" to listing.district,
                        "category" to listing.category,
                        "imageKey" to listing.imageKey,
                        "pinned" to listing.pinned,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Wallet Top-Up (Rewarded Ads Only; Card payments use pending payment_requests) ---

    suspend fun topUpWalletPoints(amount: Long): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            require(amount in 1L..5L) { "شحن العملات عبر البطاقة يخضع لمراجعة الإدارة." }
            val userRef = db.collection("users").document(uid)
            path = userRef.path
            db.runTransaction { tx ->
                val snap = tx.get(userRef)
                val current = snap.getLong("walletPoints") ?: 0L
                val next = (current + amount).coerceAtMost(100000L)
                tx.update(
                    userRef,
                    mapOf(
                        "walletPoints" to next,
                        "points" to next,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                val logRef = userRef.collection("wallet_logs")
                    .document("top_${UUID.randomUUID().toString().replace("-", "").take(12)}")
                tx.set(
                    logRef,
                    mapOf(
                        "userId" to uid,
                        "title" to "شحن عملات ذهبية لمحفظة حراج الأحساء (+$amount 🪙)",
                        "delta" to amount,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Verification & Monthly VIP Subscription Requests (Instant Points Deduction + Owner Approval) ---

    suspend fun subscribeToVipTier(tier: SubscriptionTier): Result<Long> {
        var path = "users"
        return try {
            val uid = requireUserId()
            require(tier != SubscriptionTier.NONE && tier.pointsCost > 0L) {
                "اختر باقة اشتراك صالحة."
            }
            val userRef = db.collection("users").document(uid)
            path = userRef.path
            val nowMs = System.currentTimeMillis()
            val logId = "vip_${tier.storageKey}_${nowMs.toString().takeLast(7)}"

            var customerDisplayName = currentDisplayName()
            var customerPhone = ""
            var customerEmail = auth.currentUser?.email?.trim()?.lowercase().orEmpty()

            suspend fun runPendingRequestTx(includeVerificationFields: Boolean) {
                db.runTransaction { tx ->
                    val snap = tx.get(userRef)
                    if (!snap.exists()) {
                        throw IllegalStateException("بيانات حسابك غير مكتملة بعد.")
                    }
                    val currentPoints = snap.getLong("walletPoints") ?: snap.getLong("points") ?: 50L
                    if (currentPoints < tier.pointsCost) {
                        throw IllegalStateException(
                            "رصيد عملاتك الذهبية غير كافٍ (${currentPoints} عملة). المطلوب ${tier.pointsCost} عملة ذهبية لطلب التوثيق والاشتراك في ${tier.titleAr}."
                        )
                    }
                    val snapName = snap.getString("name").orEmpty()
                        .ifBlank { snap.getString("displayName").orEmpty() }
                    if (snapName.isNotBlank()) customerDisplayName = snapName.take(80)
                    customerPhone = snap.getString("phone").orEmpty().take(24)
                    val snapEmail = snap.getString("email").orEmpty()
                    if (snapEmail.isNotBlank()) customerEmail = snapEmail.trim().lowercase().take(160)

                    val nextPoints = currentPoints - tier.pointsCost
                    val updateMap = mutableMapOf<String, Any>(
                        "walletPoints" to nextPoints,
                        "points" to nextPoints,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    if (includeVerificationFields) {
                        updateMap["isVerified"] = false
                        updateMap["verificationStatus"] = "pending"
                        updateMap["verificationPaidPoints"] = tier.pointsCost
                        updateMap["verificationRequestedAt"] = nowMs
                        updateMap["subscriptionTier"] = tier.storageKey
                        updateMap["expiresAt"] = 0L
                        updateMap["subscriptionExpiresAt"] = 0L
                    }
                    tx.update(userRef, updateMap)
                    val logRef = userRef.collection("wallet_logs").document(logId)
                    tx.set(
                        logRef,
                        mapOf(
                            "userId" to uid,
                            "title" to "طلب توثيق واشتراك ${tier.titleAr} (قيد المراجعة ⏳)",
                            "delta" to -tier.pointsCost,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }.await()
            }

            try {
                runPendingRequestTx(includeVerificationFields = true)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val isPermDenied = e is FirebaseFirestoreException &&
                    e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED
                if (isPermDenied) {
                    // Fallback if legacy Firestore rules haven't been redeployed yet
                    runPendingRequestTx(includeVerificationFields = false)
                } else {
                    throw e
                }
            }

            // Ensure badge stays unverified until Owner approves
            syncUserListingsVerifiedFlag(uid = uid, verified = false)

            // Instant Owner Alert in admin_notifications (Bell badge + Sound Heads-up)
            emitVerificationRequestAdminNotification(
                uid = uid,
                customerName = customerDisplayName,
                customerPhone = customerPhone,
                customerEmail = customerEmail,
                paidPoints = tier.pointsCost,
                nowMs = nowMs
            )

            Result.success(nowMs)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminApproveVerification(
        customer: UserProfile,
        tierOverride: SubscriptionTier? = null
    ): Result<Long> {
        val targetUid = customer.effectiveUid()
        val path = "users/$targetUid"
        return try {
            requireAdmin()
            require(targetUid.isNotBlank()) { "معرّف العميل غير محدد." }
            val chosenTier = tierOverride?.takeIf { it != SubscriptionTier.NONE }
                ?: customer.requestedSubscriptionTier().takeIf { it != SubscriptionTier.NONE }
                ?: SubscriptionTier.SILVER
            val expiresAtMs = System.currentTimeMillis() + SUBSCRIPTION_DURATION_MS
            val userRef = db.collection("users").document(targetUid)
            try {
                userRef.update(
                    mapOf(
                        "isVerified" to true,
                        "verificationStatus" to "approved",
                        "subscriptionTier" to chosenTier.storageKey,
                        "expiresAt" to expiresAtMs,
                        "subscriptionExpiresAt" to expiresAtMs,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val isPermDenied = e is FirebaseFirestoreException &&
                    e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED
                if (isPermDenied) {
                    userRef.update(
                        mapOf(
                            "isVerified" to true,
                            "subscriptionTier" to chosenTier.storageKey,
                            "expiresAt" to expiresAtMs,
                            "subscriptionExpiresAt" to expiresAtMs,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else if (!isOfflineOrTransientError(e)) {
                    throw e
                }
            }
            syncUserListingsVerifiedFlag(uid = targetUid, verified = true)
            Result.success(expiresAtMs)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminRevokeVerification(customer: UserProfile): Result<Unit> {
        val targetUid = customer.effectiveUid()
        val path = "users/$targetUid"
        return try {
            requireAdmin()
            require(targetUid.isNotBlank()) { "معرّف العميل غير محدد." }
            val userRef = db.collection("users").document(targetUid)
            try {
                userRef.update(
                    mapOf(
                        "isVerified" to false,
                        "verificationStatus" to "revoked",
                        "expiresAt" to 0L,
                        "subscriptionExpiresAt" to 0L,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val isPermDenied = e is FirebaseFirestoreException &&
                    e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED
                if (isPermDenied) {
                    userRef.update(
                        mapOf(
                            "isVerified" to false,
                            "expiresAt" to 0L,
                            "subscriptionExpiresAt" to 0L,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else if (!isOfflineOrTransientError(e)) {
                    throw e
                }
            }
            syncUserListingsVerifiedFlag(uid = targetUid, verified = false)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminRestoreVerification(
        customer: UserProfile,
        tierOverride: SubscriptionTier? = null
    ): Result<Long> = adminApproveVerification(customer = customer, tierOverride = tierOverride)

    suspend fun adminSetUserBanned(customer: UserProfile, banned: Boolean): Result<Unit> {
        val targetUid = customer.effectiveUid()
        val path = "users/$targetUid"
        return try {
            requireAdmin()
            require(targetUid.isNotBlank()) { "معرّف العميل غير محدد." }
            check(!HarajAdminConfig.isAdminEmail(customer.email)) {
                "لا يمكن حظر حساب مالك التطبيق."
            }
            db.collection("users").document(targetUid)
                .update(
                    mapOf(
                        "isBanned" to banned,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePresence(online: Boolean) {
        val uid = auth.currentUser?.uid ?: return
        runCatching {
            db.collection("users").document(uid)
                .update(
                    mapOf(
                        "isOnline" to online,
                        "lastActiveAt" to System.currentTimeMillis()
                    )
                )
                .await()
        }
    }

    suspend fun expireSubscriptionIfNeeded(uid: String) {
        if (uid.isBlank()) return
        runCatching {
            val userRef = db.collection("users").document(uid)
            userRef.update(
                mapOf(
                    "isVerified" to false,
                    "verificationStatus" to "none",
                    "subscriptionTier" to "none",
                    "expiresAt" to 0L,
                    "subscriptionExpiresAt" to 0L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }.onFailure {
            runCatching {
                db.collection("users").document(uid).update(
                    mapOf(
                        "isVerified" to false,
                        "subscriptionTier" to "none",
                        "expiresAt" to 0L,
                        "subscriptionExpiresAt" to 0L,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }
        syncUserListingsVerifiedFlag(uid = uid, verified = false)
    }

    private suspend fun syncUserListingsVerifiedFlag(uid: String, verified: Boolean) {
        runCatching {
            val allDocs = buildList {
                runCatching {
                    addAll(db.collection("ads").whereEqualTo("userId", uid).get().await().documents)
                }
                runCatching {
                    addAll(db.collection("listings").whereEqualTo("userId", uid).get().await().documents)
                }
            }
            allDocs.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { doc ->
                    batch.update(
                        doc.reference,
                        mapOf(
                            "verifiedSeller" to verified,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }
        }
    }

    suspend fun updateProfilePreferences(
        displayName: String,
        phone: String,
        defaultDistrict: String,
        bio: String? = null,
        email: String? = null,
        avatarData: String? = null,
        coverData: String? = null
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            path = userRef.path
            val cleanName = displayName.trim().ifBlank { currentDisplayName() }.take(80)
            val update = mutableMapOf<String, Any>(
                "displayName" to cleanName,
                "name" to cleanName,
                "defaultDistrict" to defaultDistrict.take(40),
                "phone" to phone.trim().take(24),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (bio != null) update["bio"] = bio.trim().take(400)
            if (email != null && email.isNotBlank()) update["email"] = email.trim().lowercase().take(160)
            if (avatarData != null) update["avatarData"] = avatarData.take(249000)
            if (coverData != null) update["coverData"] = coverData.take(349000)
            userRef.update(update).await()
            // Sync public-only seller card (NO email, phone, or walletPoints)
            val publicUpdate = mutableMapOf<String, Any>(
                "sellerKey" to uid,
                "displayName" to cleanName,
                "district" to defaultDistrict.take(40),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (bio != null) publicUpdate["bio"] = bio.trim().take(400)
            if (avatarData != null) publicUpdate["avatarData"] = avatarData.take(249000)
            if (coverData != null) publicUpdate["coverData"] = coverData.take(349000)
            runCatching {
                db.collection("seller_profiles").document(uid)
                    .set(publicUpdate, SetOptions.merge()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (isOfflineOrTransientError(e)) return Result.success(Unit)
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Conversations & Direct Messaging ---

    suspend fun startOrGetConversation(listing: Listing): Result<Conversation> {
        var path = "conversations"
        return try {
            val uid = requireUserId()
            val receiverId = listing.userId.trim()
                .ifBlank { HarajConstants.sellerProfileKey(listing) }
                .take(128)
            require(receiverId != uid) { "هذا إعلانك الشخصي، لا يمكنك مراسلة نفسك." }

            val safeListingId = listing.id.trim()
                .replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
                .take(80)
                .ifBlank { "listing_chat" }
            val convId = "conv_${safeListingId}_${uid.take(8)}"
            val convRef = db.collection("conversations").document(convId)
            path = convRef.path

            val senderName = currentDisplayName()
            val receiverName = listing.sellerName.trim().ifBlank { "معلن حراج الأحساء" }.take(80)
            val cleanTitle = listing.title.trim().ifBlank { "إعلان في حراج الأحساء" }.take(120)
            val participants = listOf(uid, receiverId)
            val welcomeText = "مرحباً، بخصوص إعلان: ${cleanTitle.take(60)}"

            val snap = try {
                withTimeoutOrNull(10_000L) {
                    convRef.get().await()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val isPerm = e is FirebaseFirestoreException && e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED
                if (isOfflineOrTransientError(e) || isPerm) null else throw e
            }

            if (snap == null || !snap.exists()) {
                val payload = mapOf(
                    "listingId" to safeListingId,
                    "listingTitle" to cleanTitle,
                    "buyerId" to uid,
                    "buyerName" to senderName,
                    "sellerId" to receiverId,
                    "sellerName" to receiverName,
                    "participantUids" to participants,
                    "lastMessage" to welcomeText,
                    "lastSenderId" to uid,
                    "lastSenderName" to senderName,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                try {
                    withTimeoutOrNull(10_000L) {
                        convRef.set(payload).await()
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    if (!isOfflineOrTransientError(e)) throw e
                }
            }

            val existing = snap?.takeIf { it.exists() }
                ?.toObject(Conversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)

            Result.success(
                existing ?: Conversation(
                    id = convId,
                    listingId = safeListingId,
                    listingTitle = cleanTitle,
                    buyerId = uid,
                    buyerName = senderName,
                    sellerId = receiverId,
                    sellerName = receiverName,
                    participantUids = participants,
                    lastMessage = welcomeText,
                    lastSenderId = uid,
                    lastSenderName = senderName
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun startDirectChatWithUser(
        receiverId: String,
        receiverName: String
    ): Result<Conversation> {
        var path = "conversations"
        return try {
            val uid = requireUserId()
            val cleanReceiverId = receiverId.trim().take(128)
            require(cleanReceiverId.isNotBlank()) { "بيانات المعلن غير مكتملة للمراسلة." }
            require(cleanReceiverId != uid) { "هذا حسابك الشخصي، لا يمكنك مراسلة نفسك." }

            val safeReceiverPart = cleanReceiverId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(36)
            val safeSenderPart = uid.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(24)
            val orderedPair = listOf(safeSenderPart, safeReceiverPart).sorted()
            val convId = "direct_${orderedPair[0]}_${orderedPair[1]}"
            val convRef = db.collection("conversations").document(convId)
            path = convRef.path

            val senderName = currentDisplayName()
            val cleanReceiverName = receiverName.trim().ifBlank { "عضو حراج الأحساء" }.take(80)
            val listingIdVal = "profile_$safeReceiverPart".take(128)
            val listingTitleVal = "محادثة مباشرة مع $cleanReceiverName".take(120)
            val participants = listOf(uid, cleanReceiverId)
            val welcomeText = "السلام عليكم $cleanReceiverName"

            val snap = try {
                convRef.get().await()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (isOfflineOrTransientError(e)) null else throw e
            }

            if (snap == null || !snap.exists()) {
                val payload = mapOf(
                    "listingId" to listingIdVal,
                    "listingTitle" to listingTitleVal,
                    "buyerId" to uid,
                    "buyerName" to senderName,
                    "sellerId" to cleanReceiverId,
                    "sellerName" to cleanReceiverName,
                    "participantUids" to participants,
                    "lastMessage" to welcomeText,
                    "lastSenderId" to uid,
                    "lastSenderName" to senderName,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                try {
                    convRef.set(payload).await()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    if (!isOfflineOrTransientError(e)) throw e
                }
            }

            val existing = snap?.takeIf { it.exists() }
                ?.toObject(Conversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)

            Result.success(
                existing ?: Conversation(
                    id = convId,
                    listingId = listingIdVal,
                    listingTitle = listingTitleVal,
                    buyerId = uid,
                    buyerName = senderName,
                    sellerId = cleanReceiverId,
                    sellerName = cleanReceiverName,
                    participantUids = participants,
                    lastMessage = welcomeText,
                    lastSenderId = uid,
                    lastSenderName = senderName
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun startAdminDirectChat(customer: UserProfile): Result<Conversation> {
        var path = "conversations"
        return try {
            val adminUid = requireAdmin()
            val customerUid = customer.effectiveUid().trim()
            require(customerUid.isNotBlank()) { "بيانات العميل غير مكتملة للمراسلة." }
            require(customerUid != adminUid) { "هذا حسابك الحالي كمدير." }

            val safeCustomerPart = customerUid.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(24)
            val safeAdminPart = adminUid.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(12)
            val convId = "adm_chat_${safeCustomerPart}_${safeAdminPart}"
            val convRef = db.collection("conversations").document(convId)
            path = convRef.path
            val customerName = customer.effectiveName().trim().ifBlank { "عميل حراج الأحساء" }.take(80)
            val adminName = "إدارة حراج الأحساء"
            val listingId = "admin_support_$safeCustomerPart".take(128)
            val listingTitle = "رسالة من إدارة حراج الأحساء".take(120)
            val participants = listOf(adminUid, customerUid)
            val welcomeMsg = "مرحباً $customerName، معك إدارة حراج الأحساء."

            val snap = try {
                convRef.get().await()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (isOfflineOrTransientError(e)) null else throw e
            }

            if (snap == null || !snap.exists()) {
                val payload = mapOf(
                    "listingId" to listingId,
                    "listingTitle" to listingTitle,
                    "buyerId" to customerUid,
                    "buyerName" to customerName,
                    "sellerId" to adminUid,
                    "sellerName" to adminName,
                    "participantUids" to participants,
                    "lastMessage" to welcomeMsg,
                    "lastSenderId" to adminUid,
                    "lastSenderName" to adminName,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                try {
                    convRef.set(payload).await()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    if (!isOfflineOrTransientError(e)) throw e
                }
            }

            val existing = snap?.takeIf { it.exists() }
                ?.toObject(Conversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)

            Result.success(
                existing ?: Conversation(
                    id = convId,
                    listingId = listingId,
                    listingTitle = listingTitle,
                    buyerId = customerUid,
                    buyerName = customerName,
                    sellerId = adminUid,
                    sellerName = adminName,
                    participantUids = participants,
                    lastMessage = welcomeMsg,
                    lastSenderId = adminUid,
                    lastSenderName = adminName
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun sendMessage(
        conversation: Conversation,
        text: String,
        messageType: String = "text",
        mediaData: String = "",
        mediaMime: String = "",
        localMediaUri: String = "",
        audioDurationSec: Int = 0
    ): Result<Unit> {
        val msgId = "msg_${UUID.randomUUID().toString().replace("-", "").take(14)}"
        val convRef = db.collection("conversations").document(conversation.id)
        val msgRef = convRef.collection("messages").document(msgId)
        return try {
            val uid = requireUserId()
            val cleanText = text.trim()
            require(cleanText.length in 1..1000) { "الرسالة فارغة." }
            val senderName = currentDisplayName()
            val msgPayload = mutableMapOf<String, Any>(
                "senderId" to uid,
                "senderName" to senderName,
                "text" to cleanText,
                "messageType" to messageType,
                "participantUids" to conversation.participantUids,
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (mediaData.isNotBlank()) {
                msgPayload["mediaData"] = mediaData.take(540_000)
            }
            if (mediaMime.isNotBlank()) {
                msgPayload["mediaMime"] = mediaMime.take(60)
            }
            if (localMediaUri.isNotBlank()) {
                msgPayload["localMediaUri"] = localMediaUri.take(580)
            }
            if (audioDurationSec > 0) {
                msgPayload["audioDurationSec"] = audioDurationSec.coerceIn(0, 300)
            }

            val batch = db.batch()
            batch.set(msgRef, msgPayload)
            batch.update(
                convRef,
                mapOf(
                    "lastMessage" to cleanText.take(380),
                    "lastSenderId" to uid,
                    "lastSenderName" to senderName,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            try {
                withTimeout(10_000L) {
                    batch.commit().await()
                }
            } catch (e: TimeoutCancellationException) {
                return Result.success(Unit)
            } catch (e: FirebaseFirestoreException) {
                if (e.code == FirebaseFirestoreException.Code.NOT_FOUND) {
                    val convPayload = mapOf(
                        "listingId" to conversation.listingId.ifBlank { "listing_chat" },
                        "listingTitle" to conversation.listingTitle.ifBlank { "محادثة حراج الأحساء" },
                        "buyerId" to conversation.buyerId.ifBlank { uid },
                        "buyerName" to conversation.buyerName.ifBlank { senderName },
                        "sellerId" to conversation.sellerId,
                        "sellerName" to conversation.sellerName.ifBlank { "معلن حراج الأحساء" },
                        "participantUids" to conversation.participantUids,
                        "lastMessage" to cleanText.take(380),
                        "lastSenderId" to uid,
                        "lastSenderName" to senderName,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    val retryBatch = db.batch()
                    retryBatch.set(convRef, convPayload, SetOptions.merge())
                    retryBatch.set(msgRef, msgPayload)
                    withTimeoutOrNull(10_000L) { retryBatch.commit().await() }
                } else {
                    throw e
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (isOfflineOrTransientError(e)) return Result.success(Unit)
            handleFirestoreError(e, OperationType.WRITE, msgRef.path)
            Result.failure(e)
        }
    }

    // --- Public Banners & App Force-Update Config ---

    fun observeBanners(): Flow<List<PromoBanner>> =
        db.collection("banners")
            .snapshots()
            .map { snap ->
                snap.toObjects(PromoBanner::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    suspend fun refreshListingsAndBannersFromServer(): Result<Pair<List<Listing>, List<PromoBanner>>> {
        return try {
            val result = withTimeoutOrNull(10_000L) {
                val adsSnap = runCatching {
                    db.collection("ads")
                        .whereIn("status", listOf("active", "sold"))
                        .get(Source.SERVER)
                        .await()
                }.getOrNull()
                val legacySnap = runCatching {
                    db.collection("listings")
                        .whereIn("status", listOf("active", "sold"))
                        .get(Source.SERVER)
                        .await()
                }.getOrNull()
                val bannersSnap = runCatching {
                    db.collection("banners")
                        .get(Source.SERVER)
                        .await()
                }.getOrNull()

                if (adsSnap == null && legacySnap == null && bannersSnap == null) {
                    return@withTimeoutOrNull null
                }

                val merged = linkedMapOf<String, Listing>()
                adsSnap?.toObjects(Listing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?.forEach { item ->
                        if (item.id.isNotBlank()) {
                            listingCollectionById[item.id] = "ads"
                            merged[item.id] = item
                        }
                    }
                legacySnap?.toObjects(Listing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?.forEach { item ->
                        if (item.id.isNotBlank() && !merged.containsKey(item.id)) {
                            listingCollectionById[item.id] = "listings"
                            merged[item.id] = item
                        }
                    }
                val sortedListings = merged.values.sortedWith(
                    compareByDescending<Listing> { it.pinned }
                        .thenByDescending { it.createdAt ?: Timestamp(253402300799L, 0) }
                )
                val sortedBanners = bannersSnap
                    ?.toObjects(PromoBanner::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?.sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                    .orEmpty()

                sortedListings to sortedBanners
            }

            if (result != null) {
                Result.success(result)
            } else {
                Result.failure(IllegalStateException("تعذر الاتصال بالخادم حالياً، تم عرض النسخة المحفوظة."))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun observeAppSettings(): Flow<AppSettings?> =
        db.collection("app_config").document("settings")
            .snapshots()
            .map { snap ->
                snap.toObject(AppSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    // --- Admin Panel Operations ---

    private fun requireAdmin(): String {
        val user = auth.currentUser
            ?: throw IllegalStateException("يجب تسجيل الدخول أولاً.")
        if (!HarajAdminConfig.isAdminEmail(user.email)) {
            throw SecurityException("هذه الصلاحية مخصصة لمدير التطبيق فقط.")
        }
        return user.uid
    }

    fun observeReports(): Flow<List<ListingReport>> =
        db.collection("reports")
            .snapshots()
            .map { snap ->
                snap.toObjects(ListingReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    private suspend fun emitAdminNotification(
        uid: String,
        userName: String,
        userPhone: String,
        userEmail: String,
        nowMs: Long = System.currentTimeMillis()
    ) {
        val notifId = "notif_${nowMs}_${UUID.randomUUID().toString().replace("-", "").take(8)}"
        val safeName = userName.trim().ifBlank { userEmail.ifBlank { "عميل جديد" } }.take(80)
        val safePhone = userPhone.trim().take(24)
        val safeEmail = userEmail.trim().lowercase().take(160)
        val displayPhone = safePhone.ifBlank { "غير مسجل" }
        val body = "العميل: $safeName - الجوال: $displayPhone".take(500)
        val payload = mapOf(
            "userId" to uid,
            "title" to "دخول عميل في حراج الأحساء 🔔",
            "body" to body,
            "userName" to safeName,
            "userPhone" to safePhone,
            "userEmail" to safeEmail,
            "timestamp" to nowMs,
            "isRead" to false
        )
        try {
            db.collection("admin_notifications").document(notifId).set(payload).await()
            markAdminNotificationEmitted(uid)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isOfflineOrTransientError(e)) {
                handleFirestoreError(e, OperationType.CREATE, "admin_notifications/$notifId")
            }
        }
    }

    private suspend fun emitVerificationRequestAdminNotification(
        uid: String,
        customerName: String,
        customerPhone: String,
        customerEmail: String,
        paidPoints: Long,
        nowMs: Long = System.currentTimeMillis()
    ) {
        val notifId = "verif_${nowMs}_${UUID.randomUUID().toString().replace("-", "").take(8)}"
        val safeName = customerName.trim().ifBlank { customerEmail.ifBlank { "عميل" } }.take(80)
        val safePhone = customerPhone.trim().take(24)
        val safeEmail = customerEmail.trim().lowercase().take(160)
        val body = "طلب توثيق واشتراك جديد من $safeName - تم خصم $paidPoints عملة ذهبية ✅".take(500)
        val payload = mapOf(
            "userId" to uid,
            "title" to "طلب توثيق واشتراك جديد 🔔",
            "body" to body,
            "userName" to safeName,
            "userPhone" to safePhone,
            "userEmail" to safeEmail,
            "timestamp" to nowMs,
            "isRead" to false
        )
        try {
            db.collection("admin_notifications").document(notifId).set(payload).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isOfflineOrTransientError(e)) {
                handleFirestoreError(e, OperationType.CREATE, "admin_notifications/$notifId")
            }
        }
    }

    fun observeAllUsers(): Flow<List<UserProfile>> =
        db.collection("users")
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    runCatching { UserProfile.fromSnapshot(doc) }.getOrNull()
                }.sortedByDescending { it.effectiveLastLoginMs() }
            }

    suspend fun refreshAllUsersFromServer(): Result<List<UserProfile>> {
        val path = "users"
        return try {
            requireAdmin()
            val snap = db.collection("users").get(Source.SERVER).await()
            val users = snap.documents.mapNotNull { doc ->
                runCatching { UserProfile.fromSnapshot(doc) }.getOrNull()
            }.sortedByDescending { it.effectiveLastLoginMs() }
            Result.success(users)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    fun observeAdminNotifications(): Flow<List<AdminNotification>> =
        db.collection("admin_notifications")
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    runCatching { AdminNotification.fromSnapshot(doc) }.getOrNull()
                }.sortedByDescending { it.effectiveTimestampMs() }
            }

    suspend fun refreshAdminNotificationsFromServer(): Result<List<AdminNotification>> {
        val path = "admin_notifications"
        return try {
            requireAdmin()
            val snap = db.collection("admin_notifications").get(Source.SERVER).await()
            val list = snap.documents.mapNotNull { doc ->
                runCatching { AdminNotification.fromSnapshot(doc) }.getOrNull()
            }.sortedByDescending { it.effectiveTimestampMs() }
            Result.success(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun markAdminNotificationRead(notifId: String): Result<Unit> {
        val path = "admin_notifications/$notifId"
        return try {
            requireAdmin()
            require(notifId.isNotBlank()) { "معرّف الإشعار غير صالح." }
            db.collection("admin_notifications").document(notifId)
                .update("isRead", true)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (isOfflineOrTransientError(e)) return Result.success(Unit)
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addBanner(
        title: String,
        subtitle: String,
        imageKey: String,
        imageUrl: String,
        targetUrl: String,
        themeKey: String
    ): Result<Unit> {
        val bannerId = "bnr_${UUID.randomUUID().toString().replace("-", "").take(14)}"
        val path = "banners/$bannerId"
        return try {
            val adminUid = requireAdmin()
            val cleanTitle = title.trim()
            require(cleanTitle.length in 2..100) { "عنوان البنر يجب أن يكون بين حرفين و100 حرف." }
            val cleanImgUrl = imageUrl.trim()
            val cleanTargetUrl = targetUrl.trim()
            require(cleanImgUrl.isEmpty() || HarajAdminConfig.isSafeHttpUrl(cleanImgUrl)) {
                "رابط الصورة يجب أن يبدأ بـ https:// أو http://"
            }
            require(cleanTargetUrl.isEmpty() || HarajAdminConfig.isSafeHttpUrl(cleanTargetUrl)) {
                "رابط التوجيه يجب أن يبدأ بـ https:// أو http://"
            }
            val safeTheme = if (themeKey in listOf("blue", "green", "amber", "navy")) themeKey else "blue"
            val payload = mutableMapOf<String, Any>(
                "title" to cleanTitle,
                "subtitle" to subtitle.trim().take(200),
                "imageKey" to imageKey.ifBlank { "img_ahsa_villa" }.take(80),
                "themeKey" to safeTheme,
                "active" to true,
                "createdBy" to adminUid,
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (cleanImgUrl.isNotEmpty()) payload["imageUrl"] = cleanImgUrl.take(500)
            if (cleanTargetUrl.isNotEmpty()) payload["targetUrl"] = cleanTargetUrl.take(500)
            db.collection("banners").document(bannerId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleBannerActive(banner: PromoBanner): Result<Unit> {
        val path = "banners/${banner.id}"
        return try {
            requireAdmin()
            db.collection("banners").document(banner.id)
                .update("active", !banner.active)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteBanner(bannerId: String): Result<Unit> {
        val path = "banners/$bannerId"
        return try {
            requireAdmin()
            db.collection("banners").document(bannerId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun findUserByEmail(rawEmail: String): Result<UserProfile?> {
        val path = "users"
        return try {
            requireAdmin()
            val emailLower = rawEmail.trim().lowercase()
            require(emailLower.contains("@")) { "أدخل بريداً إلكترونياً صحيحاً للبحث." }
            val querySnap = db.collection("users")
                .whereEqualTo("email", emailLower)
                .limit(1)
                .get()
                .await()
            val user = querySnap.documents.firstOrNull()
                ?.let { UserProfile.fromSnapshot(it) }
            Result.success(user)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun adminTopUpUserWallet(targetUserId: String, amount: Long, note: String = ""): Result<Long> {
        val path = "users/$targetUserId"
        return try {
            requireAdmin()
            require(targetUserId.isNotBlank()) { "المستخدم غير محدد." }
            require(amount in 1L..100000L) { "أدخل عدداً صحيحاً من العملات الذهبية (1 إلى 100,000)." }
            val userRef = db.collection("users").document(targetUserId)
            val newBalance = db.runTransaction { tx ->
                val snap = tx.get(userRef)
                if (!snap.exists()) {
                    throw IllegalStateException("حساب المستخدم غير موجود.")
                }
                val current = snap.getLong("walletPoints") ?: 0L
                val updated = (current + amount).coerceAtMost(1000000L)
                tx.update(
                    userRef,
                    mapOf(
                        "walletPoints" to updated,
                        "points" to updated,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                val logTitle = note.trim().ifBlank { "شحن رصيد من إدارة حراج الأحساء (+$amount عملة ذهبية)" }.take(140)
                val logRef = userRef.collection("wallet_logs")
                    .document("adm_${UUID.randomUUID().toString().replace("-", "").take(12)}")
                tx.set(
                    logRef,
                    mapOf(
                        "userId" to targetUserId,
                        "title" to logTitle,
                        "delta" to amount,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                updated
            }.await()
            Result.success(newBalance)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminTogglePinListing(listing: Listing): Result<Unit> {
        val path = "ads/${listing.id}"
        return try {
            requireAdmin()
            resolveListingRef(listing.id)
                .update(
                    mapOf(
                        "pinned" to !listing.pinned,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminDeleteListing(listing: Listing): Result<Unit> {
        val path = "ads/${listing.id}"
        return try {
            requireAdmin()
            resolveListingRef(listing.id).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun adminDeleteReport(reportId: String): Result<Unit> {
        val path = "reports/$reportId"
        return try {
            requireAdmin()
            db.collection("reports").document(reportId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun updateAppSettings(
        minVersion: Long,
        minVersionName: String,
        updateUrl: String,
        updateMessage: String
    ): Result<Unit> {
        val path = "app_config/settings"
        return try {
            val adminUid = requireAdmin()
            require(minVersion in 1L..10000L) { "رقم الإصدار المطلوب يجب أن يكون بين 1 و 10000." }
            val cleanUrl = updateUrl.trim()
            require(cleanUrl.isEmpty() || HarajAdminConfig.isSafeHttpUrl(cleanUrl)) {
                "رابط التحديث يجب أن يبدأ بـ https:// أو http://"
            }
            val payload = mutableMapOf<String, Any>(
                "minVersion" to minVersion,
                "minVersionName" to minVersionName.trim().ifBlank { "$minVersion.0" }.take(40),
                "updateUrl" to cleanUrl.take(500),
                "updateMessage" to updateMessage.trim().take(400),
                "updatedBy" to adminUid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("app_config").document("settings").set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Pending Card Payment Requests (Zero Fake Auto-Crediting) ---

    suspend fun submitPaymentRequest(
        pack: WalletPackage,
        cardHolder: String,
        cardLast4: String,
        userPhone: String
    ): Result<String> {
        val requestId = "pay_${System.currentTimeMillis()}_${UUID.randomUUID().toString().replace("-", "").take(8)}"
        val path = "payment_requests/$requestId"
        return try {
            val uid = requireUserId()
            val cleanLast4 = cardLast4.filter { it.isDigit() }.takeLast(4)
            require(cleanLast4.length == 4) { "رقم البطاقة غير مكتمل." }
            require(pack.points in 1L..100000L && pack.priceSar in 1..100000) { "بيانات الباقة غير صالحة." }

            val userSnap = runCatching { db.collection("users").document(uid).get().await() }.getOrNull()
            val safeName = userSnap?.getString("name")?.takeIf { it.isNotBlank() }
                ?: userSnap?.getString("displayName")?.takeIf { it.isNotBlank() }
                ?: cardHolder.trim().takeIf { it.isNotBlank() }
                ?: currentDisplayName()
            val safeEmail = (userSnap?.getString("email")?.takeIf { it.isNotBlank() }
                ?: auth.currentUser?.email.orEmpty()).trim().lowercase().take(160)
            val safePhone = (userPhone.trim().ifBlank { userSnap?.getString("phone").orEmpty().trim() }).take(24)
            val finalName = safeName.trim().take(80).ifBlank { "عضو حراج الأحساء" }
            val safePackageLabel = pack.label.trim().take(80).ifBlank { "باقة عملات ذهبية" }
            val nowMs = System.currentTimeMillis()

            // IMPORTANT: Only last 4 digits are ever persisted — never full card number, expiry, or CVV.
            val payload = mapOf(
                "uid" to uid,
                "userName" to finalName,
                "email" to safeEmail,
                "phone" to safePhone,
                "packageLabel" to safePackageLabel,
                "points" to pack.points,
                "priceSar" to pack.priceSar.toLong(),
                "cardLast4" to cleanLast4,
                "status" to "pending",
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("payment_requests").document(requestId).set(payload).await()

            emitPaymentRequestAdminNotification(
                uid = uid,
                customerName = finalName,
                customerPhone = safePhone,
                customerEmail = safeEmail,
                packageLabel = safePackageLabel,
                points = pack.points,
                priceSar = pack.priceSar.toLong(),
                cardLast4 = cleanLast4,
                nowMs = nowMs
            )
            Result.success(requestId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    private suspend fun emitPaymentRequestAdminNotification(
        uid: String,
        customerName: String,
        customerPhone: String,
        customerEmail: String,
        packageLabel: String,
        points: Long,
        priceSar: Long,
        cardLast4: String,
        nowMs: Long = System.currentTimeMillis()
    ) {
        val notifId = "payreq_${nowMs}_${UUID.randomUUID().toString().replace("-", "").take(8)}"
        val safeName = customerName.trim().ifBlank { customerEmail.ifBlank { "عميل" } }.take(80)
        val safePhone = customerPhone.trim().take(24)
        val safeEmail = customerEmail.trim().lowercase().take(160)
        val body = "طلب شحن معلق من $safeName - $packageLabel ($points عملة ذهبية / $priceSar ر.س) - بطاقة •••• $cardLast4".take(500)
        val payload = mapOf(
            "userId" to uid,
            "title" to "طلب شحن عملات ذهبية جديد 💳",
            "body" to body,
            "userName" to safeName,
            "userPhone" to safePhone,
            "userEmail" to safeEmail,
            "timestamp" to nowMs,
            "isRead" to false
        )
        try {
            db.collection("admin_notifications").document(notifId).set(payload).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isOfflineOrTransientError(e)) {
                handleFirestoreError(e, OperationType.CREATE, "admin_notifications/$notifId")
            }
        }
    }

    fun observePaymentRequests(): Flow<List<PaymentRequest>> =
        db.collection("payment_requests")
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    runCatching { PaymentRequest.fromSnapshot(doc) }.getOrNull()
                }.sortedWith(
                    compareByDescending<PaymentRequest> { it.isPending() }
                        .thenByDescending { it.effectiveCreatedAtMs() }
                )
            }

    suspend fun approvePaymentRequest(request: PaymentRequest): Result<Long> {
        val path = "payment_requests/${request.id}"
        return try {
            val adminUid = requireAdmin()
            require(request.id.isNotBlank() && request.uid.isNotBlank()) { "بيانات الطلب غير مكتملة." }
            require(request.points > 0L) { "عدد العملات غير صالح." }
            val reqRef = db.collection("payment_requests").document(request.id)
            val userRef = db.collection("users").document(request.uid)
            val logRef = userRef.collection("wallet_logs")
                .document("payok_${UUID.randomUUID().toString().replace("-", "").take(12)}")
            val notifRef = userRef.collection("notifications")
                .document("payok_${UUID.randomUUID().toString().replace("-", "").take(12)}")

            val newBalance = db.runTransaction { tx ->
                val reqSnap = tx.get(reqRef)
                if (!reqSnap.exists()) {
                    throw IllegalStateException("الطلب غير موجود.")
                }
                val currentStatus = reqSnap.getString("status").orEmpty()
                if (currentStatus != "pending") {
                    throw IllegalStateException("تمت معالجة هذا الطلب مسبقاً.")
                }
                val userSnap = tx.get(userRef)
                if (!userSnap.exists()) {
                    throw IllegalStateException("حساب العميل غير موجود.")
                }
                val currentPoints = userSnap.getLong("walletPoints") ?: userSnap.getLong("points") ?: 0L
                val updatedPoints = (currentPoints + request.points).coerceAtMost(1000000L)

                tx.update(
                    userRef,
                    mapOf(
                        "walletPoints" to updatedPoints,
                        "points" to updatedPoints,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    logRef,
                    mapOf(
                        "userId" to request.uid,
                        "title" to "اعتماد شحن ${request.packageLabel.ifBlank { "باقة عملات" }} (+${request.points} عملة ذهبية 🪙)".take(140),
                        "delta" to request.points,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    reqRef,
                    mapOf(
                        "status" to "approved",
                        "processedAt" to FieldValue.serverTimestamp(),
                        "processedBy" to adminUid
                    )
                )
                tx.set(
                    notifRef,
                    mapOf(
                        "userId" to request.uid,
                        "title" to "تم اعتماد طلب الشحن بنجاح 🎉",
                        "body" to "تم اعتماد طلبك وشحن ${request.points} عملة ذهبية في محفظتك 🎉".take(500),
                        "type" to "payment_approved",
                        "isRead" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                updatedPoints
            }.await()
            Result.success(newBalance)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun rejectPaymentRequest(request: PaymentRequest): Result<Unit> {
        val path = "payment_requests/${request.id}"
        return try {
            val adminUid = requireAdmin()
            require(request.id.isNotBlank() && request.uid.isNotBlank()) { "بيانات الطلب غير مكتملة." }
            val reqRef = db.collection("payment_requests").document(request.id)
            val userRef = db.collection("users").document(request.uid)
            val notifRef = userRef.collection("notifications")
                .document("payrej_${UUID.randomUUID().toString().replace("-", "").take(12)}")

            db.runTransaction { tx ->
                val reqSnap = tx.get(reqRef)
                if (!reqSnap.exists()) {
                    throw IllegalStateException("الطلب غير موجود.")
                }
                val currentStatus = reqSnap.getString("status").orEmpty()
                if (currentStatus != "pending") {
                    throw IllegalStateException("تمت معالجة هذا الطلب مسبقاً.")
                }
                tx.update(
                    reqRef,
                    mapOf(
                        "status" to "rejected",
                        "processedAt" to FieldValue.serverTimestamp(),
                        "processedBy" to adminUid
                    )
                )
                tx.set(
                    notifRef,
                    mapOf(
                        "userId" to request.uid,
                        "title" to "تعذر اعتماد طلب الشحن ❌",
                        "body" to "تم رفض طلب شحن ${request.packageLabel.ifBlank { "باقة العملات" }} (${request.points} عملة ذهبية / ${request.priceSar} ر.س). يمكنك التواصل معنا عبر واتساب للمساعدة.".take(500),
                        "type" to "payment_rejected",
                        "isRead" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Customer Notifications ---

    fun observeCustomerNotifications(userId: String): Flow<List<CustomerNotification>> =
        db.collection("users").document(userId)
            .collection("notifications")
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    runCatching { CustomerNotification.fromSnapshot(doc) }.getOrNull()
                }.sortedByDescending { it.effectiveCreatedAtMs() }
            }

    suspend fun markCustomerNotificationRead(userId: String, notifId: String): Result<Unit> {
        val path = "users/$userId/notifications/$notifId"
        return try {
            val uid = requireUserId()
            if (uid != userId || notifId.isBlank()) return Result.success(Unit)
            db.collection("users").document(userId)
                .collection("notifications").document(notifId)
                .update("isRead", true)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (isOfflineOrTransientError(e)) return Result.success(Unit)
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Merchant Banner Booking (Coins or Google Play Billing) ---

    suspend fun bookBannerWithPoints(
        title: String,
        subtitle: String,
        imageKey: String,
        imageUrl: String,
        targetUrl: String,
        themeKey: String
    ): Result<String> {
        val bannerId = "bnr_${System.currentTimeMillis()}_${UUID.randomUUID().toString().replace("-", "").take(6)}"
        val path = "banners/$bannerId"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim()
            require(cleanTitle.length in 2..100) { "عنوان البنر يجب أن يكون بين حرفين و100 حرف." }
            val cleanImgUrl = imageUrl.trim()
            val cleanTargetUrl = targetUrl.trim()
            require(cleanImgUrl.isEmpty() || HarajAdminConfig.isSafeHttpUrl(cleanImgUrl)) {
                "رابط الصورة يجب أن يبدأ بـ https:// أو http://"
            }
            require(cleanTargetUrl.isEmpty() || HarajAdminConfig.isSafeHttpUrl(cleanTargetUrl)) {
                "رابط التوجيه يجب أن يبدأ بـ https:// أو http://"
            }
            val safeTheme = if (themeKey in listOf("blue", "green", "amber", "navy")) themeKey else "green"
            val userRef = db.collection("users").document(uid)
            val bannerRef = db.collection("banners").document(bannerId)
            val logRef = userRef.collection("wallet_logs")
                .document("bnr_${UUID.randomUUID().toString().replace("-", "").take(10)}")

            var customerName = currentDisplayName()
            var customerPhone = ""
            var customerEmail = auth.currentUser?.email?.trim()?.lowercase().orEmpty()

            db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                val current = userSnap.getLong("walletPoints") ?: userSnap.getLong("points") ?: 0L
                if (current < BANNER_COST_POINTS) {
                    throw IllegalStateException("رصيدك غير كافٍ ($current عملة ذهبية). المطلوب $BANNER_COST_POINTS عملة ذهبية لحجز البنر.")
                }
                val snapName = userSnap.getString("name").orEmpty().ifBlank { userSnap.getString("displayName").orEmpty() }
                if (snapName.isNotBlank()) customerName = snapName.take(80)
                customerPhone = userSnap.getString("phone").orEmpty().take(24)
                val snapEmail = userSnap.getString("email").orEmpty()
                if (snapEmail.isNotBlank()) customerEmail = snapEmail.trim().lowercase().take(160)

                val updated = current - BANNER_COST_POINTS
                tx.update(
                    userRef,
                    mapOf(
                        "walletPoints" to updated,
                        "points" to updated,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    logRef,
                    mapOf(
                        "userId" to uid,
                        "title" to "حجز بنر إعلاني في الرئيسية: ${cleanTitle.take(45)}".take(140),
                        "delta" to -BANNER_COST_POINTS,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                val bannerPayload = mutableMapOf<String, Any>(
                    "title" to cleanTitle,
                    "subtitle" to subtitle.trim().take(200),
                    "imageKey" to imageKey.ifBlank { "img_ahsa_villa" }.take(80),
                    "themeKey" to safeTheme,
                    "active" to true,
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                if (cleanImgUrl.isNotEmpty()) bannerPayload["imageUrl"] = cleanImgUrl.take(500)
                if (cleanTargetUrl.isNotEmpty()) bannerPayload["targetUrl"] = cleanTargetUrl.take(500)
                tx.set(bannerRef, bannerPayload)
            }.await()

            emitGenericAdminSaleNotification(
                uid = uid,
                title = "حجز بنر إعلاني جديد بالعملات 📢",
                body = "قام $customerName بحجز بنر «$cleanTitle» في الرئيسية بخصم $BANNER_COST_POINTS عملة ذهبية ✅",
                customerName = customerName,
                customerPhone = customerPhone,
                customerEmail = customerEmail
            )
            Result.success(bannerId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Commission Settlement with Gold Coins ---

    suspend fun payCommissionWithPoints(
        amountSar: Long,
        senderName: String,
        listingSerial: String,
        note: String
    ): Result<Long> {
        var path = "users"
        return try {
            val uid = requireUserId()
            require(amountSar >= 1L) { "أدخل مبلغ عمولة صحيح." }
            val requiredPoints = amountSar * COMMISSION_POINTS_PER_SAR
            val userRef = db.collection("users").document(uid)
            path = userRef.path
            val logRef = userRef.collection("wallet_logs")
                .document("com_${UUID.randomUUID().toString().replace("-", "").take(10)}")

            var customerName = senderName.trim().ifBlank { currentDisplayName() }.take(80)
            var customerPhone = ""
            var customerEmail = auth.currentUser?.email?.trim()?.lowercase().orEmpty()

            val newBalance = db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                val current = userSnap.getLong("walletPoints") ?: userSnap.getLong("points") ?: 0L
                if (current < requiredPoints) {
                    throw IllegalStateException("رصيدك غير كافٍ ($current عملة ذهبية). المطلوب $requiredPoints عملة ذهبية لسداد عمولة $amountSar ر.س.")
                }
                val snapName = userSnap.getString("name").orEmpty().ifBlank { userSnap.getString("displayName").orEmpty() }
                if (customerName.isBlank() && snapName.isNotBlank()) customerName = snapName.take(80)
                customerPhone = userSnap.getString("phone").orEmpty().take(24)
                val snapEmail = userSnap.getString("email").orEmpty()
                if (snapEmail.isNotBlank()) customerEmail = snapEmail.trim().lowercase().take(160)

                val updated = current - requiredPoints
                tx.update(
                    userRef,
                    mapOf(
                        "walletPoints" to updated,
                        "points" to updated,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                val serialPart = if (listingSerial.isNotBlank()) " - إعلان #$listingSerial" else ""
                tx.set(
                    logRef,
                    mapOf(
                        "userId" to uid,
                        "title" to "براءة ذمة: سداد عمولة التطبيق ($amountSar ر.س)$serialPart".take(140),
                        "delta" to -requiredPoints,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                updated
            }.await()

            val serialText = if (listingSerial.isNotBlank()) " (إعلان #$listingSerial)" else ""
            emitGenericAdminSaleNotification(
                uid = uid,
                title = "سداد عمولة التطبيق بالعملات الذهبية ✅",
                body = "سدد $customerName عمولة $amountSar ر.س$serialText بخصم $requiredPoints عملة ذهبية (براءة ذمة). ${note.take(120)}",
                customerName = customerName,
                customerPhone = customerPhone,
                customerEmail = customerEmail
            )
            Result.success(newBalance)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private suspend fun emitGenericAdminSaleNotification(
        uid: String,
        title: String,
        body: String,
        customerName: String,
        customerPhone: String,
        customerEmail: String
    ) {
        val nowMs = System.currentTimeMillis()
        val notifId = "sale_${nowMs}_${UUID.randomUUID().toString().replace("-", "").take(8)}"
        val payload = mapOf(
            "userId" to uid,
            "title" to title.take(140),
            "body" to body.take(500),
            "userName" to customerName.trim().ifBlank { "عميل" }.take(80),
            "userPhone" to customerPhone.trim().take(24),
            "userEmail" to customerEmail.trim().lowercase().take(160),
            "timestamp" to nowMs,
            "isRead" to false
        )
        runCatching {
            db.collection("admin_notifications").document(notifId).set(payload).await()
        }
    }

    // --- Official Google Play Billing Purchase Recording (All Products) ---

    suspend fun recordVerifiedPlayPurchase(
        target: PlayPurchaseTarget,
        productId: String,
        orderId: String,
        purchaseToken: String
    ): Result<Boolean> {
        val safeTokenHash = purchaseToken.hashCode().toUInt().toString(16)
        val purchaseId = "gp_$safeTokenHash"
        val path = "play_purchases/$purchaseId"
        return try {
            val uid = requireUserId()
            val userSnap = runCatching { db.collection("users").document(uid).get().await() }.getOrNull()
            val safeName = (userSnap?.getString("name")?.takeIf { it.isNotBlank() }
                ?: userSnap?.getString("displayName")?.takeIf { it.isNotBlank() }
                ?: currentDisplayName()).trim().take(80)
            val safeEmail = (userSnap?.getString("email")?.takeIf { it.isNotBlank() }
                ?: auth.currentUser?.email.orEmpty()).trim().lowercase().take(160)
            val safePhone = userSnap?.getString("phone").orEmpty().trim().take(24)
            val safeLabel = target.label.trim().take(80).ifBlank { "شراء عبر Google Play" }

            val receiptPayload = mapOf(
                "uid" to uid,
                "userName" to safeName,
                "email" to safeEmail,
                "productId" to productId.take(80),
                "orderId" to orderId.take(128),
                "purchaseToken" to purchaseToken.take(512),
                "packageLabel" to safeLabel,
                "points" to target.pointsAwarded,
                "priceSar" to target.priceSar,
                "status" to "pending_server_verification",
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("play_purchases").document(purchaseId).set(receiptPayload).await()

            emitGenericAdminSaleNotification(
                uid = uid,
                title = "عملية شراء ناجحة عبر Google Play 🎉",
                body = "شراء مؤكد من $safeName - $safeLabel (${target.priceSar} ر.س)",
                customerName = safeName,
                customerPhone = safePhone,
                customerEmail = safeEmail
            )

            val userRef = db.collection("users").document(uid)
            val appliedImmediately = when (target) {
                is PlayPurchaseTarget.WalletCoins -> {
                    runCatching {
                        db.runTransaction { tx ->
                            val snap = tx.get(userRef)
                            val current = snap.getLong("walletPoints") ?: snap.getLong("points") ?: 0L
                            val next = (current + target.pack.points).coerceAtMost(1000000L)
                            tx.update(
                                userRef,
                                mapOf(
                                    "walletPoints" to next,
                                    "points" to next,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                            val logRef = userRef.collection("wallet_logs").document("gp_$safeTokenHash")
                            tx.set(
                                logRef,
                                mapOf(
                                    "userId" to uid,
                                    "title" to "شحن عبر Google Play: $safeLabel (+${target.pack.points} عملة ذهبية 🪙)".take(140),
                                    "delta" to target.pack.points,
                                    "createdAt" to FieldValue.serverTimestamp()
                                )
                            )
                        }.await()
                        true
                    }.getOrDefault(false)
                }

                is PlayPurchaseTarget.VipSubscription -> {
                    val exp = System.currentTimeMillis() + SUBSCRIPTION_DURATION_MS
                    runCatching {
                        userRef.update(
                            mapOf(
                                "isVerified" to true,
                                "verificationStatus" to "approved",
                                "subscriptionTier" to target.tier.storageKey,
                                "expiresAt" to exp,
                                "subscriptionExpiresAt" to exp,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                        syncUserListingsVerifiedFlag(uid = uid, verified = true)
                        true
                    }.getOrDefault(false)
                }

                is PlayPurchaseTarget.PinListing -> {
                    val targetId = target.listingId
                    if (!targetId.isNullOrBlank()) {
                        runCatching {
                            resolveListingRef(targetId)
                                .update(
                                    mapOf(
                                        "pinned" to true,
                                        "updatedAt" to FieldValue.serverTimestamp()
                                    )
                                ).await()
                            true
                        }.getOrDefault(false)
                    } else {
                        true
                    }
                }

                is PlayPurchaseTarget.BannerBooking -> {
                    val bannerId = "bnr_${System.currentTimeMillis()}_${UUID.randomUUID().toString().replace("-", "").take(6)}"
                    val safeTheme = if (target.themeKey in listOf("blue", "green", "amber", "navy")) target.themeKey else "green"
                    val payload = mutableMapOf<String, Any>(
                        "title" to target.title.trim().take(100),
                        "subtitle" to target.subtitle.trim().take(200),
                        "imageKey" to target.imageKey.ifBlank { "img_ahsa_villa" }.take(80),
                        "themeKey" to safeTheme,
                        "active" to true,
                        "createdBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                    val cleanImgUrl = target.imageUrl.trim()
                    val cleanTargetUrl = target.targetUrl.trim()
                    if (cleanImgUrl.isNotEmpty() && HarajAdminConfig.isSafeHttpUrl(cleanImgUrl)) {
                        payload["imageUrl"] = cleanImgUrl.take(500)
                    }
                    if (cleanTargetUrl.isNotEmpty() && HarajAdminConfig.isSafeHttpUrl(cleanTargetUrl)) {
                        payload["targetUrl"] = cleanTargetUrl.take(500)
                    }
                    runCatching {
                        db.collection("banners").document(bannerId).set(payload).await()
                        true
                    }.getOrDefault(false)
                }

                is PlayPurchaseTarget.CommissionSettlement -> {
                    val serialPart = if (target.listingSerial.isNotBlank()) " - إعلان #${target.listingSerial}" else ""
                    runCatching {
                        userRef.collection("wallet_logs").document("gpcom_$safeTokenHash")
                            .set(
                                mapOf(
                                    "userId" to uid,
                                    "title" to "براءة ذمة (Google Play): عمولة ${target.amountSar} ر.س$serialPart".take(140),
                                    "delta" to 0L,
                                    "createdAt" to FieldValue.serverTimestamp()
                                )
                            ).await()
                        true
                    }.getOrDefault(false)
                }
            }

            Result.success(appliedImmediately)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Owner Seed & Cleanup Controls (50 Realistic Phone-Free Listings) ---

    fun observeDemoAdsEnabled(): Flow<Boolean> =
        db.collection("app_settings").document("demo_ads")
            .snapshots()
            .map { snap -> !snap.exists() || (snap.getBoolean("enabled") ?: true) }

    suspend fun seedRealisticListings(): Result<Int> {
        val path = "listings"
        return try {
            val uid = requireUserId()
            val email = auth.currentUser?.email
            check(HarajAdminConfig.isAdminEmail(email)) { "هذه الصلاحية مخصصة لمالك التطبيق فقط." }

            val existingSeedIds = db.collection("listings")
                .get()
                .await()
                .documents
                .map { it.id }
                .filter { it.startsWith(SEED_LISTING_PREFIX) }
                .toSet()

            val toCreate = SeedCatalog.ITEMS.filter { it.id !in existingSeedIds }
            val batch = db.batch()
            toCreate.forEach { spec ->
                val district = HarajConstants.districtByName(spec.district)
                val payload = mapOf<String, Any>(
                    "userId" to uid,
                    "sellerName" to spec.sellerName.take(80),
                    "title" to spec.title.take(120),
                    "description" to spec.description.take(2500),
                    "price" to spec.price,
                    "category" to spec.category,
                    "district" to spec.district,
                    "imageKey" to spec.imageKey,
                    "contactPhone" to "",
                    "serialNumber" to spec.serialNumber,
                    "viewsCount" to spec.viewsCount,
                    "latitude" to district.latitude,
                    "longitude" to district.longitude,
                    "pinned" to spec.pinned,
                    "commissionPledged" to true,
                    "verifiedSeller" to spec.verifiedSeller,
                    "isDemoAd" to true,
                    "status" to "active",
                    "highestBid" to 0L,
                    "repliesCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                batch.set(db.collection("listings").document(spec.id), payload)
            }
            batch.set(
                db.collection("app_settings").document("demo_ads"),
                mapOf("enabled" to true, "updatedAt" to FieldValue.serverTimestamp()),
                SetOptions.merge()
            )
            batch.commit().await()
            Result.success(toCreate.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSeedListings(): Result<Int> {
        val path = "listings"
        return try {
            requireUserId()
            val email = auth.currentUser?.email
            check(HarajAdminConfig.isAdminEmail(email)) { "هذه الصلاحية مخصصة لمالك التطبيق فقط." }

            val docsToDelete = db.collection("listings")
                .get()
                .await()
                .documents
                .filter { it.id.startsWith(SEED_LISTING_PREFIX) || it.getBoolean("isDemoAd") == true }

            val toggleRef = db.collection("app_settings").document("demo_ads")
            if (docsToDelete.isEmpty()) {
                toggleRef.set(
                    mapOf("enabled" to false, "updatedAt" to FieldValue.serverTimestamp()),
                    SetOptions.merge()
                ).await()
                return Result.success(0)
            }

            docsToDelete.chunked(450).forEachIndexed { idx, chunk ->
                val batch = db.batch()
                chunk.forEach { doc ->
                    batch.delete(doc.reference)
                }
                if (idx == 0) {
                    batch.set(
                        toggleRef,
                        mapOf("enabled" to false, "updatedAt" to FieldValue.serverTimestamp()),
                        SetOptions.merge()
                    )
                }
                batch.commit().await()
            }
            Result.success(docsToDelete.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Public Seller Profile & Follow System ---

    fun observePublicSellerProfile(sellerKey: String): Flow<PublicSellerProfile?> =
        db.collection("seller_profiles").document(sellerKey)
            .snapshots()
            .map { snap ->
                if (snap.exists()) snap.toObject(PublicSellerProfile::class.java) else null
            }

    fun observeSellerFollowersCount(sellerKey: String): Flow<Int> =
        db.collection("seller_profiles").document(sellerKey)
            .collection("followers")
            .snapshots()
            .map { snap -> snap.size() }

    fun observeIsFollowingSeller(currentUid: String, sellerKey: String): Flow<Boolean> =
        db.collection("seller_profiles").document(sellerKey)
            .collection("followers").document(currentUid)
            .snapshots()
            .map { snap -> snap.exists() }

    suspend fun toggleFollowSeller(
        sellerKey: String,
        sellerName: String,
        currentlyFollowing: Boolean
    ): Result<Boolean> {
        val path = "seller_profiles/$sellerKey/followers"
        return try {
            val uid = requireUserId()
            val followerRef = db.collection("seller_profiles").document(sellerKey)
                .collection("followers").document(uid)
            val followingRef = db.collection("users").document(uid)
                .collection("following").document(sellerKey)

            val batch = db.batch()
            if (currentlyFollowing) {
                batch.delete(followerRef)
                batch.delete(followingRef)
            } else {
                batch.set(
                    followerRef,
                    mapOf(
                        "followerUid" to uid,
                        "sellerKey" to sellerKey,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(
                    followingRef,
                    mapOf(
                        "sellerKey" to sellerKey,
                        "sellerName" to sellerName.ifBlank { "عضو حراج الأحساء" }.take(80),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(!currentlyFollowing)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCurrentAccountData(): Result<List<String>> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("لا يوجد حساب مسجل حالياً."))
        val path = "users/$uid"
        return try {
            val refsToDelete = mutableListOf<com.google.firebase.firestore.DocumentReference>()
            val deletedListingIds = mutableListOf<String>()

            // 1. Delete all listings authored by this user across both 'ads' and 'listings'
            listOf("ads", "listings").forEach { col ->
                val snap = runCatching {
                    db.collection(col).whereEqualTo("userId", uid).get().await()
                }.getOrNull()
                snap?.documents?.forEach { doc ->
                    deletedListingIds.add(doc.id)
                    refsToDelete.add(doc.reference)
                }
            }

            // 2. Delete user's following links (both private and public follower record)
            val userRef = db.collection("users").document(uid)
            val followingSnap = runCatching { userRef.collection("following").get().await() }.getOrNull()
            followingSnap?.documents?.forEach { doc ->
                val sellerKey = doc.getString("sellerKey").orEmpty().ifBlank { doc.id }
                if (sellerKey.isNotBlank()) {
                    refsToDelete.add(
                        db.collection("seller_profiles").document(sellerKey)
                            .collection("followers").document(uid)
                    )
                }
                refsToDelete.add(doc.reference)
            }

            // 3. Delete remaining user subcollections
            listOf("favorites", "notifications", "wallet_logs").forEach { sub ->
                val subSnap = runCatching { userRef.collection(sub).get().await() }.getOrNull()
                subSnap?.documents?.forEach { doc ->
                    refsToDelete.add(doc.reference)
                }
            }

            // 4. Delete public seller profile & main users/{uid} document
            refsToDelete.add(db.collection("seller_profiles").document(uid))
            refsToDelete.add(userRef)

            refsToDelete.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { ref -> batch.delete(ref) }
                batch.commit().await()
            }

            Result.success(deletedListingIds)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun submitAccountDeletionRequest(
        email: String,
        contactInfo: String,
        reason: String
    ): Result<String> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("يجب تسجيل الدخول لحفظ الطلب داخل النظام، أو يمكنك الإرسال عبر البريد الإلكتروني للدعم."))
        val cleanEmail = email.trim().take(160)
        require(cleanEmail.contains("@") && cleanEmail.length in 3..160) {
            "يرجى إدخال بريد إلكتروني صحيح مرتبط بالحساب."
        }
        val requestId = "del_${UUID.randomUUID().toString().replace("-", "").take(14)}"
        val ref = db.collection("deletion_requests").document(requestId)
        return try {
            val payload = mapOf(
                "uid" to uid,
                "email" to cleanEmail,
                "contactInfo" to contactInfo.trim().take(120),
                "reason" to reason.trim().take(500),
                "status" to "pending",
                "createdAt" to FieldValue.serverTimestamp()
            )
            withTimeout(10_000L) {
                ref.set(payload).await()
            }
            Result.success(requestId)
        } catch (e: TimeoutCancellationException) {
            ref.set(
                mapOf(
                    "uid" to uid,
                    "email" to cleanEmail,
                    "contactInfo" to contactInfo.trim().take(120),
                    "reason" to reason.trim().take(500),
                    "status" to "pending",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            Result.success(requestId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }
}
