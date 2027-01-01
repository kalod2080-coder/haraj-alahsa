package com.example.core

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

fun handleFirestoreError(exception: Throwable, operationType: OperationType, path: String?): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val currentUser = try {
        Firebase.auth.currentUser
    } catch (_: Exception) {
        null
    }

    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

fun toArabicErrorMessage(error: Throwable, fallback: String): String {
    val arabicRegex = Regex("[\\u0600-\\u06FF]")
    val directMsg = error.message?.trim().orEmpty()
    if ((error is IllegalArgumentException || error is IllegalStateException) &&
        directMsg.isNotEmpty() &&
        arabicRegex.containsMatchIn(directMsg)
    ) {
        return directMsg
    }

    val fsError = generateSequence(error) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()

    if (fsError != null) {
        return when (fsError.code) {
            FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                "تعذر تنفيذ العملية لعدم توفر الصلاحية المطلوبة، تأكد من تسجيل الدخول واكتمال الحقول."
            FirebaseFirestoreException.Code.UNAVAILABLE,
            FirebaseFirestoreException.Code.DEADLINE_EXCEEDED ->
                "تعذر الاتصال بالخادم حالياً، تحقق من اتصال الإنترنت وحاول مرة أخرى."
            FirebaseFirestoreException.Code.UNAUTHENTICATED ->
                "يرجى تسجيل الدخول بحساب Google أولاً للمتابعة."
            FirebaseFirestoreException.Code.INVALID_ARGUMENT ->
                "بعض البيانات المدخلة غير صالحة أو حجم الصورة كبير، يرجى المراجعة والمحاولة مجدداً."
            FirebaseFirestoreException.Code.ABORTED,
            FirebaseFirestoreException.Code.FAILED_PRECONDITION ->
                "حدث تعارض مؤقت أثناء حفظ البيانات، يرجى المحاولة مرة أخرى."
            FirebaseFirestoreException.Code.NOT_FOUND ->
                "العنصر المطلوب غير موجود أو تم حذفه مسبقاً."
            FirebaseFirestoreException.Code.RESOURCE_EXHAUSTED ->
                "تم تجاوز الحد المسموح مؤقتاً، يرجى المحاولة بعد قليل."
            else -> fallback
        }
    }

    return fallback
}

