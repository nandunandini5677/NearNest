package com.example.ai

import android.util.Log
import com.example.data.HouseEntity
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

private const val TAG = "NearNestAiService"
private const val PRIMARY_MODEL_NAME = "gemini-4-hydrogen"
private const val FALLBACK_MODEL_NAME = "gemini-3.5-flash-lite"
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
    "deadline exceeded"
)

data class AiChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String
)

data class HouseAiBrief(
    val summary: String,
    val idealFor: String,
    val walkthroughChecklist: List<String>,
    val suggestedSms: String
)

class NearNestAiService {

    private val conciergeSystemInstruction: Content = content {
        text(
            "You are NearNest AI, a practical rental-house guide helping renters and landlords " +
                "compare cached offline houses, walking distances, off-grid amenities, and arrival logistics. " +
                "Ground every answer strictly in the provided cached house catalog when discussing listings. " +
                "Keep answers concise, clear, and scannable in plain text (avoid heavy markdown tables)."
        )
    }

    private val briefSchema: Schema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string(
                description = "A concise 2-sentence overview highlighting value, off-grid readiness, and location."
            ),
            "idealFor" to Schema.string(
                description = "A short 2-4 word renter profile tag, e.g. 'Quiet remote workers' or 'Small families'."
            ),
            "walkthroughChecklist" to Schema.array(
                items = Schema.string(),
                description = "3 to 4 practical on-site inspection checks tailored to this house's amenities and notes."
            ),
            "suggestedSms" to Schema.string(
                description = "A polite, ready-to-send SMS inquiry (under 180 chars) addressed to the landlord by name."
            )
        )
    )

    private fun createChatModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = conciergeSystemInstruction,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private fun createBriefModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = briefSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    // Lazy initialization so Firebase.ai is only evaluated after configureAppCheck() runs
    private val primaryChatModel: GenerativeModel by lazy {
        createChatModel(PRIMARY_MODEL_NAME, ThinkingLevel.LOW)
    }

    private val fallbackChatModel: GenerativeModel by lazy {
        createChatModel(FALLBACK_MODEL_NAME, ThinkingLevel.MINIMAL)
    }

    private val primaryBriefModel: GenerativeModel by lazy {
        createBriefModel(PRIMARY_MODEL_NAME, ThinkingLevel.LOW)
    }

    private val fallbackBriefModel: GenerativeModel by lazy {
        createBriefModel(FALLBACK_MODEL_NAME, ThinkingLevel.MINIMAL)
    }

    private val quickDraftModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL_NAME,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            }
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
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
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
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun streamChatReply(
        houses: List<HouseEntity>,
        history: List<AiChatMessage>,
        userMessage: String,
        onStreamUpdate: (String) -> Unit
    ): String {
        val catalogContext = buildCatalogContext(houses)
        val sdkHistory = buildList {
            add(content("user") { text(catalogContext) })
            add(content("model") { text("Understood. I have reviewed the cached NearNest listings and am ready to help.") })
            history.forEach { msg ->
                add(content(if (msg.isUser) "user" else "model") { text(msg.text) })
            }
        }

        return runWithFallback(primaryChatModel, fallbackChatModel) { model ->
            val chat = model.startChat(history = sdkHistory)
            val accumulated = StringBuilder()
            chat.sendMessageStream(userMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onStreamUpdate(accumulated.toString())
                }
            }
            accumulated.toString()
        }
    }

    suspend fun generateHouseBrief(house: HouseEntity): HouseAiBrief {
        val prompt = buildString {
            appendLine("Create a practical renter inspection brief for this cached NearNest rental house:")
            appendLine("Name: ${house.title}")
            appendLine("Monthly rent: ${house.formattedRentPerMonth}")
            appendLine("Specs: ${house.detailSpecs}")
            appendLine("Distance & walk: ${house.formattedDistanceWithWalk} (GPS ${house.formattedCoords})")
            appendLine("Amenities: ${house.amenities.joinToString(", ")}")
            appendLine("Arrival note: ${house.arrivalNote}")
            appendLine("Landlord: ${house.landlordName}")
        }

        val jsonString = runWithFallback(primaryBriefModel, fallbackBriefModel) { model ->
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
            throw IllegalStateException("Model returned an empty JSON brief.")
        }

        // Parse directly without regex or markdown fence stripping
        val json = JSONObject(jsonString)
        val summary = json.getString("summary")
        val idealFor = json.getString("idealFor")
        val checklistArray = json.getJSONArray("walkthroughChecklist")
        val checklist = (0 until checklistArray.length()).map { checklistArray.getString(it) }
        val suggestedSms = json.getString("suggestedSms")

        return HouseAiBrief(
            summary = summary,
            idealFor = idealFor,
            walkthroughChecklist = checklist,
            suggestedSms = suggestedSms
        )
    }

    suspend fun streamLandlordArrivalNotes(
        title: String,
        rent: String,
        bedrooms: String,
        areaName: String,
        coords: String,
        existingNotes: String,
        onStreamUpdate: (String) -> Unit
    ): String {
        val prompt = buildString {
            appendLine("Write a single concise, practical offline arrival note (maximum 140 characters, plain text, no quotes) for a landlord listing on NearNest.")
            appendLine("House: ${title.ifBlank { "Rental house" }} ($bedrooms, $${rent.ifBlank { "1,350" }}/mo)")
            appendLine("Area: $areaName | GPS Pin: $coords")
            if (existingNotes.isNotBlank()) {
                appendLine("Refine and tighten this draft note: $existingNotes")
            } else {
                appendLine("Mention clear offline navigation cue (gate/landmark) and key utility feature.")
            }
        }

        return withTimeout(FALLBACK_TIMEOUT_MS) {
            val accumulated = StringBuilder()
            quickDraftModel.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onStreamUpdate(accumulated.toString().replace("\n", " ").trim())
                }
            }
            accumulated.toString().replace("\n", " ").trim()
        }
    }

    private fun buildCatalogContext(houses: List<HouseEntity>): String {
        if (houses.isEmpty()) {
            return "Cached NearNest catalog is currently empty."
        }
        return buildString {
            appendLine("Here are the currently cached NearNest rental houses on the user's device:")
            houses.forEachIndexed { index, house ->
                appendLine(
                    "${index + 1}. ${house.title} — ${house.formattedRentPerMonth}, " +
                        "${house.detailSpecs}, ${house.formattedDistanceWithWalk}, " +
                        "Pin: ${house.formattedCoords}, Amenities: ${house.amenities.joinToString(", ")}, " +
                        "Note: ${house.arrivalNote}, Landlord: ${house.landlordName} (${house.landlordPhone})"
                )
            }
        }
    }
}
