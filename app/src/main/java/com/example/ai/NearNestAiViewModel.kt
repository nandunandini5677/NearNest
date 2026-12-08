package com.example.ai

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.HouseEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

private const val TAG = "NearNestAiViewModel"

sealed interface AiStreamStatus {
    data object Idle : AiStreamStatus
    data object Loading : AiStreamStatus
    data class Streaming(val partialText: String) : AiStreamStatus
    data class Error(val message: String) : AiStreamStatus
}

data class AiChatUiState(
    val messages: List<AiChatMessage> = emptyList(),
    val status: AiStreamStatus = AiStreamStatus.Idle
)

sealed interface HouseBriefUiState {
    data object Idle : HouseBriefUiState
    data object Loading : HouseBriefUiState
    data class Success(val brief: HouseAiBrief) : HouseBriefUiState
    data class Error(val message: String) : HouseBriefUiState
}

sealed interface LandlordDraftUiState {
    data object Idle : LandlordDraftUiState
    data object Loading : LandlordDraftUiState
    data class Error(val message: String) : LandlordDraftUiState
}

class NearNestAiViewModel : ViewModel() {
    private val aiService = NearNestAiService()

    private val _chatState = MutableStateFlow(AiChatUiState())
    val chatState: StateFlow<AiChatUiState> = _chatState.asStateFlow()

    private val _houseBriefs = MutableStateFlow<Map<String, HouseBriefUiState>>(emptyMap())
    val houseBriefs: StateFlow<Map<String, HouseBriefUiState>> = _houseBriefs.asStateFlow()

    private val _landlordDraftState = MutableStateFlow<LandlordDraftUiState>(LandlordDraftUiState.Idle)
    val landlordDraftState: StateFlow<LandlordDraftUiState> = _landlordDraftState.asStateFlow()

    private var activeChatJob: Job? = null
    private var activeDraftJob: Job? = null

    fun sendChatMessage(prompt: String, cachedHouses: List<HouseEntity>) {
        val cleanPrompt = prompt.trim()
        if (cleanPrompt.isEmpty()) return

        activeChatJob?.cancel()
        val priorHistory = _chatState.value.messages
        val userMsg = AiChatMessage(
            id = "u_${UUID.randomUUID().toString().take(8)}",
            isUser = true,
            text = cleanPrompt
        )
        _chatState.update {
            it.copy(
                messages = it.messages + userMsg,
                status = AiStreamStatus.Loading
            )
        }

        activeChatJob = viewModelScope.launch {
            try {
                val fullReply = aiService.streamChatReply(
                    houses = cachedHouses,
                    history = priorHistory,
                    userMessage = cleanPrompt,
                    onStreamUpdate = { partial ->
                        _chatState.update { state ->
                            state.copy(status = AiStreamStatus.Streaming(partial))
                        }
                    }
                )
                if (fullReply.isNotBlank()) {
                    val modelMsg = AiChatMessage(
                        id = "m_${UUID.randomUUID().toString().take(8)}",
                        isUser = false,
                        text = fullReply.trim()
                    )
                    _chatState.update {
                        it.copy(
                            messages = it.messages + modelMsg,
                            status = AiStreamStatus.Idle
                        )
                    }
                } else {
                    _chatState.update {
                        it.copy(status = AiStreamStatus.Error("Gemini returned an empty response."))
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI chat streaming timed out after fallback", e)
                _chatState.update {
                    it.copy(status = AiStreamStatus.Error("Request timed out. Check your connection and try again."))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI chat generation failed", e)
                _chatState.update {
                    it.copy(status = AiStreamStatus.Error(e.localizedMessage ?: "Gemini request failed."))
                }
            }
        }
    }

    fun clearChat() {
        activeChatJob?.cancel()
        _chatState.value = AiChatUiState()
    }

    fun generateHouseBrief(house: HouseEntity) {
        if (_houseBriefs.value[house.id] is HouseBriefUiState.Loading) return

        _houseBriefs.update { it + (house.id to HouseBriefUiState.Loading) }
        viewModelScope.launch {
            try {
                val brief = aiService.generateHouseBrief(house)
                _houseBriefs.update { it + (house.id to HouseBriefUiState.Success(brief)) }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "House brief generation timed out for ${house.id}", e)
                _houseBriefs.update {
                    it + (house.id to HouseBriefUiState.Error("Brief generation timed out. Please try again."))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to generate house brief for ${house.id}", e)
                _houseBriefs.update {
                    it + (house.id to HouseBriefUiState.Error(e.localizedMessage ?: "Failed to generate AI brief."))
                }
            }
        }
    }

    fun draftLandlordArrivalNotes(
        title: String,
        rent: String,
        bedrooms: String,
        areaName: String,
        coords: String,
        existingNotes: String,
        onNotesUpdated: (String) -> Unit
    ) {
        activeDraftJob?.cancel()
        _landlordDraftState.value = LandlordDraftUiState.Loading

        activeDraftJob = viewModelScope.launch {
            try {
                val finalNotes = aiService.streamLandlordArrivalNotes(
                    title = title,
                    rent = rent,
                    bedrooms = bedrooms,
                    areaName = areaName,
                    coords = coords,
                    existingNotes = existingNotes,
                    onStreamUpdate = { partial ->
                        if (partial.isNotBlank()) {
                            onNotesUpdated(partial)
                        }
                    }
                )
                if (finalNotes.isNotBlank()) {
                    onNotesUpdated(finalNotes)
                    _landlordDraftState.value = LandlordDraftUiState.Idle
                } else {
                    _landlordDraftState.value = LandlordDraftUiState.Error("Gemini returned an empty draft.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Landlord arrival note draft timed out", e)
                _landlordDraftState.value = LandlordDraftUiState.Error("Draft request timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to draft landlord arrival notes", e)
                _landlordDraftState.value = LandlordDraftUiState.Error(
                    e.localizedMessage ?: "Unable to draft notes right now."
                )
            }
        }
    }

    fun clearLandlordDraftError() {
        if (_landlordDraftState.value is LandlordDraftUiState.Error) {
            _landlordDraftState.value = LandlordDraftUiState.Idle
        }
    }
}
