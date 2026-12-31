package com.example.data

import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class HarajRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("يجب تسجيل الدخول بحساب Google أولاً.")

    private fun currentDisplayName(): String =
        auth.currentUser?.displayName?.takeIf { it.isNotBlank() }?.take(80)
            ?: "عضو حراج الأحساء"

    // --- Real-time Streams ---

    fun observeListings(): Flow<List<Listing>> =
        db.collection("listings")
            .whereIn("status", listOf("active", "sold"))
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(Listing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(
                        compareByDescending<Listing> { it.pinned }
                            .thenByDescending { it.createdAt ?: Timestamp(0, 0) }
                    )
            }

    fun observeUserProfile(userId: String): Flow<UserProfile?> =
        db.collection("users").document(userId)
            .snapshots()
            .map { snap ->
                snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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

    fun observeReplies(listingId: String): Flow<List<Reply>> =
        db.collection("listings").document(listingId)
            .collection("replies")
            .whereEqualTo("listingId", listingId)
            .snapshots()
            .map { snap ->
                snap.toObjects(Reply::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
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

    suspend fun ensureProfileAndSeedMarketplace(): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            path = userRef.path
            val userSnap = userRef.get().await()
            if (!userSnap.exists()) {
                val profilePayload = mapOf(
                    "userId" to uid,
                    "displayName" to currentDisplayName(),
                    "walletPoints" to 50L,
                    "defaultDistrict" to "الهفوف",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                val logRef = userRef.collection("wallet_logs").document("welcome_${uid.take(12)}")
                val batch = db.batch()
                batch.set(userRef, profilePayload)
                batch.set(
                    logRef,
                    mapOf(
                        "userId" to uid,
                        "title" to "رصيد ترحيبي عند انضمامك لحراج الأحساء",
                        "delta" to 50L,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.commit().await()
            }

            // Seed realistic Al-Ahsa listings once if marketplace is empty
            val existingListings = db.collection("listings")
                .whereIn("status", listOf("active", "sold"))
                .limit(1)
                .get()
                .await()
            if (existingListings.isEmpty) {
                seedInitialAhsaListings(uid, currentDisplayName())
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private suspend fun seedInitialAhsaListings(ownerUid: String, sellerName: String) {
        val seeds = listOf(
            "seed_ahsa_landcruiser" to mapOf(
                "userId" to ownerUid,
                "sellerName" to sellerName,
                "title" to "تويوتا شاص لاندكروزر نظيف جداً - وكالة",
                "description" to "سيارة بحالة ممتازة وممشى خفيف جداً، استخدام شخصي في الأحساء. بودي وكالة بدون رش، كفرات جديدة، ومكيف ثلاجة. الفحص والاستمارة سارية.",
                "price" to 138000L,
                "category" to "سيارات",
                "district" to "الهفوف",
                "imageKey" to "img_ahsa_car",
                "contactPhone" to "0501234567",
                "latitude" to 25.3800,
                "longitude" to 49.5888,
                "pinned" to true,
                "commissionPledged" to true,
                "status" to "active",
                "highestBid" to 132000L,
                "repliesCount" to 1L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            "seed_ahsa_villa" to mapOf(
                "userId" to ownerUid,
                "sellerName" to sellerName,
                "title" to "فيلا مودرن فاخرة حي المحاسن بالمبرز",
                "description" to "فيلا دورين وملحق بمساحة 450 متر مربع على شارع 20، تشطيب راقي بحجر الرياض ونوافذ مشربية عصرية، حديقة أمامية ونخيل، قريبة من الخدمات والمدارس.",
                "price" to 1450000L,
                "category" to "عقارات الأحساء",
                "district" to "المبرز",
                "imageKey" to "img_ahsa_villa",
                "contactPhone" to "0552345678",
                "latitude" to 25.4211,
                "longitude" to 49.5819,
                "pinned" to true,
                "commissionPledged" to true,
                "status" to "active",
                "highestBid" to 0L,
                "repliesCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            "seed_ahsa_dates" to mapOf(
                "userId" to ownerUid,
                "sellerName" to sellerName,
                "title" to "تمر خلاص الأحساء فاخر حبة كبيرة - إنتاج المزرعة",
                "description" to "خلاص أحسائي صافي ومفرز يدوياً من مزارع العيون، مضغوط طبيعي بدون أي إضافات. متوفر بالكرتون والسلة التراثية مع توصيل داخل الأحساء.",
                "price" to 180L,
                "category" to "نوادر الأحساء",
                "district" to "العيون",
                "imageKey" to "img_ahsa_dates",
                "contactPhone" to "0543456789",
                "latitude" to 25.6050,
                "longitude" to 49.5750,
                "pinned" to false,
                "commissionPledged" to true,
                "status" to "active",
                "highestBid" to 160L,
                "repliesCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            "seed_ahsa_tech" to mapOf(
                "userId" to ownerUid,
                "sellerName" to sellerName,
                "title" to "جوال تيتانيوم ولابتوب ألمنيوم أخو الجديد",
                "description" to "طقم عمل متكامل استخدام خفيف مع كامل الكراتين والشواحن الأصلية والضمان الساري. التسليم يد بيد في العمران أو الهفوف بعد المعاينة.",
                "price" to 6400L,
                "category" to "أجهزة",
                "district" to "العمران",
                "imageKey" to "img_ahsa_electronics",
                "contactPhone" to "0564567890",
                "latitude" to 25.4150,
                "longitude" to 49.7180,
                "pinned" to false,
                "commissionPledged" to true,
                "status" to "active",
                "highestBid" to 5900L,
                "repliesCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            "seed_ahsa_majlis" to mapOf(
                "userId" to ownerUid,
                "sellerName" to sellerName,
                "title" to "خدمة تنسيق وتأثيث مجالس أحسائية تراثية",
                "description" to "تفصيل وتنجيد مجالس شعبية ومودرن بلمسات أحسائية أصيلة، خشب ممتاز وإسفنج ضغط عالي مع سرعة في الإنجاز والتوصيل للجفر والقرى الشرقية.",
                "price" to 0L,
                "category" to "خدمات",
                "district" to "الجفر",
                "imageKey" to "img_ahsa_villa",
                "contactPhone" to "0535678901",
                "latitude" to 25.3770,
                "longitude" to 49.7210,
                "pinned" to false,
                "commissionPledged" to true,
                "status" to "active",
                "highestBid" to 0L,
                "repliesCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            "seed_ahsa_farm_dates" to mapOf(
                "userId" to ownerUid,
                "sellerName" to sellerName,
                "title" to "سلال خوص أحسائي تراثية مع تمر خلاص وشيشي",
                "description" to "صناعة يدوية متقنة من خوص نخيل القرى الشرقية، هدية فاخرة للمناسبات والضيافة مع تعبئة طازجة من خلاص وشيشي الأحساء الفاخر.",
                "price" to 260L,
                "category" to "نوادر الأحساء",
                "district" to "القرى",
                "imageKey" to "img_ahsa_dates",
                "contactPhone" to "0596789012",
                "latitude" to 25.3400,
                "longitude" to 49.6550,
                "pinned" to false,
                "commissionPledged" to true,
                "status" to "active",
                "highestBid" to 0L,
                "repliesCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )

        val batch = db.batch()
        seeds.forEach { (id, payload) ->
            batch.set(db.collection("listings").document(id), payload)
        }
        batch.set(
            db.collection("listings").document("seed_ahsa_landcruiser")
                .collection("replies").document("seed_reply_1"),
            mapOf(
                "listingId" to "seed_ahsa_landcruiser",
                "listingOwnerId" to ownerUid,
                "userId" to ownerUid,
                "authorName" to "أبو عبدالله الأحسائي",
                "text" to "ما شاء الله تبارك الله، أسوم بـ 132 ألف ريال وصامل بعد الفحص.",
                "bidAmount" to 132000L,
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()
    }

    // --- Listing Creation (with mandatory 5% commission pledge & optional 15-point pin deduction) ---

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
        commissionPledged: Boolean
    ): Result<String> {
        var path = "listings"
        return try {
            val uid = requireUserId()
            require(commissionPledged) { "يجب الموافقة على تعهد دفع عمولة 5% قبل نشر الإعلان." }
            require(title.trim().length in 3..120) { "عنوان الإعلان يجب أن يكون بين 3 و120 حرفاً." }
            require(description.trim().length in 5..2500) { "وصف الإعلان يجب أن يكون بين 5 و2500 حرف." }
            require(price in 0..100000000) { "السعر المدخل غير صالح." }
            require(category in HarajConstants.PUBLISH_CATEGORIES) { "التصنيف غير صالح." }
            require(district in HarajConstants.DISTRICTS.map { it.name }) { "الحي غير صالح." }

            val listingId = "ad_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val listingRef = db.collection("listings").document(listingId)
            val userRef = db.collection("users").document(uid)
            path = listingRef.path

            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "sellerName" to currentDisplayName(),
                "title" to title.trim(),
                "description" to description.trim(),
                "price" to price,
                "category" to category,
                "district" to district,
                "imageKey" to imageKey.ifBlank { defaultImageForCategory(category) },
                "latitude" to latitude,
                "longitude" to longitude,
                "pinned" to pinListing,
                "commissionPledged" to true,
                "status" to "active",
                "highestBid" to 0L,
                "repliesCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (contactPhone.isNotBlank()) {
                payload["contactPhone"] = contactPhone.trim().take(24)
            }

            if (pinListing) {
                db.runTransaction { tx ->
                    val userSnap = tx.get(userRef)
                    val currentPoints = userSnap.getLong("walletPoints") ?: 0L
                    if (currentPoints < PIN_COST_POINTS) {
                        throw IllegalStateException("رصيد محفظتك غير كافٍ لتثبيت الإعلان (المطلوب 15 نقطة).")
                    }
                    tx.update(
                        userRef,
                        mapOf(
                            "walletPoints" to (currentPoints - PIN_COST_POINTS),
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
            } else {
                listingRef.set(payload).await()
            }
            Result.success(listingId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    private fun defaultImageForCategory(category: String): String = when (category) {
        "سيارات" -> "img_ahsa_car"
        "عقارات الأحساء" -> "img_ahsa_villa"
        "أجهزة" -> "img_ahsa_electronics"
        else -> "img_ahsa_dates"
    }

    suspend fun toggleListingSold(listing: Listing): Result<Unit> {
        val path = "listings/${listing.id}"
        return try {
            val uid = requireUserId()
            check(listing.userId == uid) { "يمكن للمعلن فقط تحديث حالة الإعلان." }
            val nextStatus = if (listing.status == "active") "sold" else "active"
            db.collection("listings").document(listing.id)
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
        val path = "listings/${listing.id}"
        return try {
            val uid = requireUserId()
            check(listing.userId == uid) { "يمكن للمعلن فقط حذف الإعلان." }
            db.collection("listings").document(listing.id).delete().await()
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
        val path = "listings/${listing.id}/replies/$replyId"
        return try {
            val uid = requireUserId()
            require(text.trim().length in 1..600) { "اكتب نص الرد أو السوم." }
            require(bidAmount in 0..100000000) { "قيمة السوم غير صالحة." }

            val listingRef = db.collection("listings").document(listing.id)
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

    // --- Wallet Top-Up ---

    suspend fun topUpWalletPoints(amount: Long): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            require(amount in 1L..500L) { "قيمة الشحن غير صالحة." }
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
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                val logRef = userRef.collection("wallet_logs")
                    .document("top_${UUID.randomUUID().toString().replace("-", "").take(12)}")
                tx.set(
                    logRef,
                    mapOf(
                        "userId" to uid,
                        "title" to "شحن نقاط محفظة حراج الأحساء (+$amount)",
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

    suspend fun updateProfilePreferences(displayName: String, phone: String, defaultDistrict: String): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            path = userRef.path
            val update = mutableMapOf<String, Any>(
                "displayName" to displayName.trim().ifBlank { currentDisplayName() }.take(80),
                "defaultDistrict" to defaultDistrict.take(40),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (phone.isNotBlank()) {
                update["phone"] = phone.trim().take(20)
            }
            userRef.update(update).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Conversations & Direct Messaging ---

    suspend fun startOrGetConversation(listing: Listing): Result<String> {
        var path = "conversations"
        return try {
            val uid = requireUserId()
            val convId = "conv_${listing.id}_${uid.take(8)}"
            val convRef = db.collection("conversations").document(convId)
            path = convRef.path
            val snap = convRef.get().await()
            if (!snap.exists()) {
                val otherUid = if (listing.userId == uid) uid else listing.userId
                val participants = listOf(uid, otherUid)
                convRef.set(
                    mapOf(
                        "listingId" to listing.id,
                        "listingTitle" to listing.title.take(120),
                        "buyerId" to uid,
                        "buyerName" to currentDisplayName(),
                        "sellerId" to listing.userId,
                        "sellerName" to listing.sellerName.take(80),
                        "participantUids" to participants,
                        "lastMessage" to "مرحباً، بخصوص إعلان: ${listing.title.take(60)}",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(convId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun sendMessage(conversation: Conversation, text: String): Result<Unit> {
        val msgId = "msg_${UUID.randomUUID().toString().replace("-", "").take(14)}"
        val convRef = db.collection("conversations").document(conversation.id)
        val msgRef = convRef.collection("messages").document(msgId)
        return try {
            val uid = requireUserId()
            require(text.trim().length in 1..1000) { "الرسالة فارغة." }
            val batch = db.batch()
            batch.set(
                msgRef,
                mapOf(
                    "senderId" to uid,
                    "senderName" to currentDisplayName(),
                    "text" to text.trim(),
                    "participantUids" to conversation.participantUids,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                convRef,
                mapOf(
                    "lastMessage" to text.trim().take(380),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, msgRef.path)
            Result.failure(e)
        }
    }
}
