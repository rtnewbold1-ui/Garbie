package com.example.data.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.model.DetectedTreasure
import com.example.data.model.FindCategory
import com.example.data.model.FindCondition
import com.example.data.model.FindRarity
import com.example.data.model.NormalizedBox
import com.example.data.model.PileScanResult
import com.example.data.model.PileVerdict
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
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private const val TAG = "TreasureScannerAI"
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

class TreasureScannerService {

    private val treasureItemSchema = Schema.obj(
        properties = mapOf(
            "name" to Schema.string(description = "Specific name of the valuable item visible in the photo"),
            "category" to Schema.enumeration(
                values = FindCategory.entries.map { it.name },
                description = "Best matching category"
            ),
            "estimatedMinUsd" to Schema.integer(description = "Conservative realistic used resale price in USD"),
            "estimatedMaxUsd" to Schema.integer(description = "Optimistic realistic used resale price in USD"),
            "rarity" to Schema.enumeration(
                values = FindRarity.entries.map { it.name },
                description = "Scarcity/treasure tier"
            ),
            "condition" to Schema.enumeration(
                values = FindCondition.entries.map { it.name },
                description = "Visible condition from the photo"
            ),
            "confidencePercent" to Schema.integer(description = "Confidence score from 1 to 100"),
            "whyValuable" to Schema.string(description = "Short punchy reason this item is worth grabbing"),
            "flipTip" to Schema.string(description = "Actionable tip to test, clean, or sell faster"),
            "brandClue" to Schema.string(description = "Maker mark, stamp, label, or era detail to inspect in person"),
            "safetyNote" to Schema.string(description = "Short caution for handling (sharp edges, wiring, mold, heavy lift) or empty string"),
            "boxTop" to Schema.integer(description = "Normalized bounding box top coordinate (0-1000)"),
            "boxLeft" to Schema.integer(description = "Normalized bounding box left coordinate (0-1000)"),
            "boxBottom" to Schema.integer(description = "Normalized bounding box bottom coordinate (0-1000)"),
            "boxRight" to Schema.integer(description = "Normalized bounding box right coordinate (0-1000)")
        )
    )

    private val pileScanSchema = Schema.obj(
        properties = mapOf(
            "pileHeadline" to Schema.string(description = "Catchy 5-10 word verdict headline for the pile"),
            "summary" to Schema.string(description = "Concise 2-sentence overview of what makes this pile worth checking or skipping"),
            "verdict" to Schema.enumeration(
                values = PileVerdict.entries.map { it.name },
                description = "STOP_NOW for clear valuable finds, WORTH_CHECKING for promising clues, SKIP_IT for pure trash"
            ),
            "safetyWarnings" to Schema.array(
                items = Schema.string(),
                description = "Up to 3 practical safety warnings visible or relevant to this pile"
            ),
            "skipItemsNote" to Schema.string(description = "One brief note on obvious junk/broken items to leave behind"),
            "treasures" to Schema.array(
                items = treasureItemSchema,
                description = "Up to 8 worthwhile items ordered highest value first"
            )
        )
    )

    private val systemPrompt = content {
        text(
            "You are Garbie, an expert urban salvage appraiser and vintage reseller. " +
                "Analyze photos of dumpster dives, alley finds, move-out piles, and curbside castoffs. " +
                "Spot genuinely worthwhile, resalable, or collectible treasures while ignoring plain cardboard, trash bags, and worthless debris. " +
                "Be realistic about used resale prices in USD (do not inflate junk). " +
                "Provide accurate normalized bounding box coordinates [0..1000] relative to image height/width: " +
                "boxTop, boxLeft, boxBottom, boxRight tightly framing each item. " +
                "Always include concise, practical safety notes when glass, rusty metal, wiring, upholstery, or sharp edges appear. " +
                "If nothing looks worth taking, return an empty treasures list and verdict SKIP_IT."
        )
    }

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = pileScanSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt
        )
    }

    private val fallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt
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

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun scanPile(bitmap: Bitmap): PileScanResult {
        val scaledBitmap = scaleBitmapForVision(bitmap, maxDimension = 1280)
        val prompt = content {
            image(scaledBitmap)
            text(
                "Identify every hidden treasure worth grabbing in this dumpster diving or curbside photo. " +
                    "Return accurate bounding boxes (0 to 1000), realistic resale ranges in USD, " +
                    "maker marks to verify in person, quick-flip tips, and safety notes."
            )
        }

        val jsonText = runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (jsonText.isBlank()) {
            throw IllegalStateException("AI returned an empty scan result. Please try again.")
        }

        return parseScanResult(jsonText)
    }

    private fun parseScanResult(jsonText: String): PileScanResult {
        val root = JSONObject(jsonText)
        val headline = root.optString("pileHeadline", "Curbside Pile Scan").trim()
            .ifBlank { "Curbside Pile Scan" }
        val summary = root.optString("summary", "").trim()
        val verdict = PileVerdict.fromRaw(root.optString("verdict"))
        val skipNote = root.optString("skipItemsNote", "").trim()

        val warningsJson = root.optJSONArray("safetyWarnings") ?: JSONArray()
        val warnings = (0 until warningsJson.length())
            .mapNotNull { idx -> warningsJson.optString(idx)?.trim()?.takeIf { it.isNotEmpty() } }

        val treasuresJson = root.optJSONArray("treasures") ?: JSONArray()
        val treasures = (0 until treasuresJson.length()).mapNotNull { idx ->
            val obj = treasuresJson.optJSONObject(idx) ?: return@mapNotNull null
            val minUsd = obj.optLong("estimatedMinUsd", 0L).coerceIn(0L, 50_000L)
            val maxUsd = obj.optLong("estimatedMaxUsd", minUsd).coerceIn(minUsd, 50_000L)
            val rawTop = obj.optInt("boxTop", 200).coerceIn(0, 950)
            val rawLeft = obj.optInt("boxLeft", 200).coerceIn(0, 950)
            val rawBottom = obj.optInt("boxBottom", rawTop + 180).coerceIn(rawTop + 30, 1000)
            val rawRight = obj.optInt("boxRight", rawLeft + 180).coerceIn(rawLeft + 30, 1000)

            DetectedTreasure(
                id = UUID.randomUUID().toString(),
                name = obj.optString("name", "Spotted Item").trim().ifBlank { "Spotted Item" },
                category = FindCategory.fromRaw(obj.optString("category")),
                estimatedMinUsd = minUsd,
                estimatedMaxUsd = maxUsd,
                rarity = FindRarity.fromRaw(obj.optString("rarity")),
                condition = FindCondition.fromRaw(obj.optString("condition")),
                confidencePercent = obj.optInt("confidencePercent", 70).coerceIn(1, 100),
                whyValuable = obj.optString("whyValuable", "").trim(),
                flipTip = obj.optString("flipTip", "").trim(),
                brandClue = obj.optString("brandClue", "").trim(),
                safetyNote = obj.optString("safetyNote", "").trim(),
                box = NormalizedBox(
                    top = rawTop,
                    left = rawLeft,
                    bottom = rawBottom,
                    right = rawRight
                )
            )
        }

        val totalMin = treasures.sumOf { it.estimatedMinUsd }
        val totalMax = treasures.sumOf { it.estimatedMaxUsd }

        return PileScanResult(
            pileHeadline = headline,
            summary = summary,
            verdict = verdict,
            safetyWarnings = warnings,
            skipItemsNote = skipNote,
            treasures = treasures,
            totalMinUsd = totalMin,
            totalMaxUsd = totalMax
        )
    }

    private fun scaleBitmapForVision(source: Bitmap, maxDimension: Int): Bitmap {
        val width = source.width
        val height = source.height
        val longest = maxOf(width, height)
        if (longest <= maxDimension) return source
        val scale = maxDimension.toFloat() / longest.toFloat()
        val targetW = (width * scale).toInt().coerceAtLeast(1)
        val targetH = (height * scale).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, targetW, targetH, true)
    }
}
