package com.example.data

import androidx.annotation.Keep
import com.example.R
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

const val PIN_COST_POINTS = 15L
const val COMMISSION_PERCENT = 5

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
        "عقارات الأحساء",
        "أجهزة",
        "مواشي",
        "أثاث",
        "خدمات",
        "نوادر الأحساء"
    )

    val PUBLISH_CATEGORIES = CATEGORIES.filter { it != "الكل" }

    val DISTRICTS = listOf(
        AhsaDistrict("الهفوف", 25.3800, 49.5888, 0.44f, 0.54f, "وسط الأحساء التاريخي والجامعي"),
        AhsaDistrict("المبرز", 25.4211, 49.5819, 0.42f, 0.34f, "شمال المدينة والمحاسن"),
        AhsaDistrict("العيون", 25.6050, 49.5750, 0.38f, 0.14f, "بوابة الأحساء الشمالية"),
        AhsaDistrict("العمران", 25.4150, 49.7180, 0.72f, 0.38f, "القطاع الشرقي والواحة"),
        AhsaDistrict("الجفر", 25.3770, 49.7210, 0.76f, 0.58f, "شرق الأحساء والقرى المجاورة"),
        AhsaDistrict("القرى", 25.3400, 49.6550, 0.60f, 0.74f, "القرى الشرقية والمزارع")
    )

    val DISTRICT_NAMES = listOf("كل الأحياء") + DISTRICTS.map { it.name }

    fun districtByName(name: String): AhsaDistrict =
        DISTRICTS.firstOrNull { it.name == name } ?: DISTRICTS.first()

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
            diffSeconds < 60 -> "قبل لحظات"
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
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val walletPoints: Long = 50L,
    val phone: String = "",
    val defaultDistrict: String = "الهفوف",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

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
    val contactPhone: String = "",
    val latitude: Double = 25.3800,
    val longitude: Double = 49.5888,
    val pinned: Boolean = false,
    val commissionPledged: Boolean = true,
    val status: String = "active",
    val highestBid: Long = 0L,
    val repliesCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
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
