package com.example.data.util

import android.graphics.Bitmap
import android.util.Log
import com.example.data.model.Category
import com.example.data.model.Product
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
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

private const val TAG = "VisualSearchAI"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

enum class VisualMatchStatus {
    EXACT_OR_CLOSE_MATCH,
    SIMILAR_ONLY,
    NOT_IN_STORE
}

data class VisualSearchResult(
    val detectedProductNameEn: String,
    val detectedProductNameTe: String,
    val detectedCategory: String,
    val visualSummaryEn: String,
    val visualSummaryTe: String,
    val status: VisualMatchStatus,
    val matchedProductIds: List<String>,
    val searchKeywords: List<String>
)

class VisualProductSearchHelper {

    private val visualSearchSchema = Schema.obj(
        properties = mapOf(
            "detectedProductNameEn" to Schema.string("Short English name of the main product visible in the photo"),
            "detectedProductNameTe" to Schema.string("Short natural Telugu name of the main product visible in the photo"),
            "detectedCategory" to Schema.string("Best matching store category name in English"),
            "visualSummaryEn" to Schema.string("One concise English sentence describing product type, color, and style"),
            "visualSummaryTe" to Schema.string("One concise Telugu sentence describing product type, color, and style"),
            "inStoreStatus" to Schema.enumeration(
                values = listOf("EXACT_OR_CLOSE_MATCH", "SIMILAR_ONLY", "NOT_IN_STORE"),
                description = "EXACT_OR_CLOSE_MATCH if the store catalog has this item or close variants, SIMILAR_ONLY if only related items in the same category exist, NOT_IN_STORE if this store does not carry this type of product"
            ),
            "matchedProductIds" to Schema.array(
                items = Schema.string(),
                description = "Up to 15 exact product IDs from the provided store catalog list, ordered best match first. Empty array if NOT_IN_STORE."
            ),
            "searchKeywords" to Schema.array(
                items = Schema.string(),
                description = "5 to 8 concise lowercase English search keywords describing the product"
            )
        )
    )

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = visualSearchSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL)
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary visual search model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary visual search model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun searchProductByImage(
        bitmap: Bitmap,
        products: List<Product>,
        categories: List<Category>
    ): VisualSearchResult {
        val scaledBitmap = ImageProcessor.scaleDownForAi(bitmap, maxDim = 800)
        val catNames = categories.filter { it.isActive }.joinToString(", ") { it.nameEn }
        val catalogLines = buildString {
            products.asSequence()
                .filter { !it.isDeleted }
                .take(450)
                .forEach { p ->
                    append(p.id)
                    append('|')
                    append(p.nameEn.replace('|', ' ').take(60))
                    append('|')
                    append(p.categoryNameEn.replace('|', ' ').take(32))
                    append("|₹")
                    append(p.sellingPrice.toInt())
                    append('\n')
                }
        }

        val promptText = """
            You are the visual product search engine for "BIG BAZER BEJJUR", a local family variety store (selling toys, gifts, ladies accessories, hair clips, bangles, beauty items, men's accessories, bottles, kitchenware, plastic household items, school stationery, decor, etc.).
            A customer uploaded or captured a photo to find whether this product (or similar items) is available in our store.

            Inspect the main product shown in the photo (focus on the object itself, ignoring background surfaces or hands).
            Compare it carefully against our STORE CATALOG below (format: id|name|category|price):

            ACTIVE CATEGORIES: $catNames

            STORE CATALOG (${products.size} items):
            $catalogLines

            Instructions:
            1. Identify the product clearly in English and Telugu.
            2. Select up to 15 exact `id` values from STORE CATALOG that best match the product visually or functionally, ordered best match first.
            3. Set `inStoreStatus`:
               - EXACT_OR_CLOSE_MATCH: if the catalog clearly sells this same item or close variants (e.g., hair clip, teddy bear, bangles, mug, water bottle, gift box).
               - SIMILAR_ONLY: if the exact item isn't listed, but related items in the same category/purpose exist in the catalog.
               - NOT_IN_STORE: if this store does not carry that type of item at all (e.g., smartphones, laptops, vehicles, fresh produce, medicines). In that case, set `matchedProductIds` to an empty array `[]`.
            4. Never invent product IDs — only include exact IDs copied from STORE CATALOG.
        """.trimIndent()

        val prompt = content {
            image(scaledBitmap)
            text(promptText)
        }

        val jsonString = runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("AI returned an empty visual search response.")
        }

        val obj = JSONObject(jsonString)
        val statusStr = obj.optString("inStoreStatus", "NOT_IN_STORE")
        val status = when (statusStr) {
            "EXACT_OR_CLOSE_MATCH" -> VisualMatchStatus.EXACT_OR_CLOSE_MATCH
            "SIMILAR_ONLY" -> VisualMatchStatus.SIMILAR_ONLY
            else -> VisualMatchStatus.NOT_IN_STORE
        }
        val idsJson = obj.optJSONArray("matchedProductIds")
        val ids = buildList {
            if (idsJson != null) {
                for (i in 0 until idsJson.length()) {
                    val v = idsJson.optString(i).trim()
                    if (v.isNotBlank()) add(v)
                }
            }
        }
        val kwJson = obj.optJSONArray("searchKeywords")
        val keywords = buildList {
            if (kwJson != null) {
                for (i in 0 until kwJson.length()) {
                    val v = kwJson.optString(i).trim()
                    if (v.isNotBlank()) add(v)
                }
            }
        }

        return VisualSearchResult(
            detectedProductNameEn = obj.optString("detectedProductNameEn", "Product"),
            detectedProductNameTe = obj.optString("detectedProductNameTe", "వస్తువు"),
            detectedCategory = obj.optString("detectedCategory", ""),
            visualSummaryEn = obj.optString("visualSummaryEn", ""),
            visualSummaryTe = obj.optString("visualSummaryTe", ""),
            status = status,
            matchedProductIds = ids.distinct(),
            searchKeywords = keywords.distinct()
        )
    }
}
