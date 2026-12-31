package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "HarajAiRepository"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

class HarajAiRepository {

    private val systemPrompt = content("system") {
        text(
            "أنت مساعد ذكي رسمي لتطبيق حراج الأحساء في المنطقة الشرقية بالمملكة العربية السعودية. " +
                "أجب دائماً باللغة العربية الواضحة واللبقة بلهجة خليجية/سعودية قريبة واحترافية. " +
                "تخصصك مساعدة البائعين والمشترين في أحياء الأحساء (الهفوف، المبرز، العيون، العمران، الجفر، القرى) " +
                "في تسعير السلع، حساب عمولة 5%، صياغة الإعلانات، ونصائح البيع والشراء الآمن."
        )
    }

    private fun createChatModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = systemPrompt,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryChatModel by lazy {
        createChatModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackChatModel by lazy {
        createChatModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val draftSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "عنوان جذاب ومختصر للإعلان بالعربية"),
            "description" to Schema.string(description = "وصف واضح ومرتب للإعلان يتضمن أهم التفاصيل"),
            "suggestedPriceSar" to Schema.integer(description = "سعر مقترح تقريبي بالريال السعودي كعدد صحيح"),
            "tip" to Schema.string(description = "نصيحة سريعة لبيع أسرع في حراج الأحساء")
        )
    )

    private fun createDraftModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = systemPrompt,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = draftSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryDraftModel by lazy {
        createDraftModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackDraftModel by lazy {
        createDraftModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun generateListingDraft(
        rawTitle: String,
        category: String,
        district: String
    ): Result<AiListingDraft> = try {
        val prompt = """
            حسّن هذا الإعلان لتطبيق حراج الأحساء واقترح سعراً مناسباً للسوق المحلي:
            - العنوان المبدئي: $rawTitle
            - التصنيف: $category
            - الحي: $district
        """.trimIndent()

        val jsonText = runWithFallback(primaryDraftModel, fallbackDraftModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (jsonText.isBlank()) {
            Result.failure(IllegalStateException("لم يُرجِع المساعد الذكي نتيجة."))
        } else {
            val json = JSONObject(jsonText)
            Result.success(
                AiListingDraft(
                    title = json.optString("title", rawTitle).ifBlank { rawTitle },
                    description = json.optString("description", ""),
                    suggestedPriceSar = json.optLong("suggestedPriceSar", 0L).coerceAtLeast(0L),
                    tip = json.optString("tip", "")
                )
            )
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "Failed to generate listing draft", e)
        Result.failure(e)
    }

    suspend fun streamBidAdvice(
        listing: Listing,
        onPartial: (String) -> Unit
    ): Result<String> = try {
        val prompt = """
            أعطني تقييماً مختصراً (3-4 نقاط واضحة) لهذا الإعلان في حراج الأحساء ونصيحة للسوم العادل:
            - العنوان: ${listing.title}
            - التصنيف: ${listing.category}
            - الحي: ${listing.district}
            - السعر المطلوب: ${HarajConstants.formatPriceSar(listing.price)}
            - أعلى سوم حالي: ${if (listing.highestBid > 0) HarajConstants.formatPriceSar(listing.highestBid) else "لا يوجد سوم بعد"}
            - الوصف: ${listing.description}
        """.trimIndent()

        val full = runWithFallback(primaryChatModel, fallbackChatModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onPartial(buffer.toString())
                }
            }
            buffer.toString()
        }
        if (full.isBlank()) Result.failure(IllegalStateException("تعذر الحصول على تحليل السعر."))
        else Result.success(full)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "Failed to generate bid advice", e)
        Result.failure(e)
    }

    suspend fun sendAssistantMessage(
        history: List<AiChatMessage>,
        userMessage: String,
        onPartial: (String) -> Unit
    ): Result<String> = try {
        val geminiHistory: List<Content> = history.takeLast(10).map { msg ->
            content(if (msg.isUser) "user" else "model") { text(msg.text) }
        }
        val full = runWithFallback(primaryChatModel, fallbackChatModel) { model ->
            val chat = model.startChat(history = geminiHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(userMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onPartial(buffer.toString())
                }
            }
            buffer.toString()
        }
        if (full.isBlank()) Result.failure(IllegalStateException("الرد فارغ من المساعد الذكي."))
        else Result.success(full)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "Assistant chat failed", e)
        Result.failure(e)
    }
}
