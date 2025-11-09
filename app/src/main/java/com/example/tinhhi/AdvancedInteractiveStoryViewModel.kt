package com.example.tinhhi

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.tinhhi.engine.AdvancedGameEngine
import com.example.tinhhi.engine.ActionResult
import com.example.tinhhi.models.ActionType
import com.example.tinhhi.models.AdvancedGameState
import com.example.tinhhi.models.PlayerAction
import com.example.tinhhi.utils.AdvancedPromptFactory
import com.example.tinhhi.utils.GameSaveManager
import com.google.ai.client.generativeai.GenerativeModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

data class TurnData(
    val storyTurn: StoryTurn,
    val actionResult: ActionResult? = null
)

class AdvancedInteractiveStoryViewModel(application: Application) : AndroidViewModel(application) {

    private val generativeModel = GenerativeModel(
        modelName = "gemini-2.5-flash-lite",
        apiKey = BuildConfig.GEMINI_API_KEY
    )
    private val gameEngine = AdvancedGameEngine()
    private val jsonParser = Json { isLenient = true; ignoreUnknownKeys = true }

    private val _isLoading = MutableLiveData(false)
    val isLoading: LiveData<Boolean> = _isLoading

    private val _gameState = MutableLiveData<AdvancedGameState>()
    val gameState: LiveData<AdvancedGameState> = _gameState

    private val _currentTurnData = MutableLiveData<TurnData?>()
    val currentTurnData: LiveData<TurnData?> = _currentTurnData

    private val _notification = MutableLiveData<Event<String>>()
    val notification: LiveData<Event<String>> = _notification

    fun startNewGame(characterName: String, background: String = "Một người bình thường vô tình bước vào con đường tu tiên.") {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val newState = AdvancedGameState.createNew().apply {
                    this.characterName = characterName
                }
                _gameState.value = newState

                val initialPrompt = AdvancedPromptFactory.createInitialPrompt(characterName, background)
                val aiResponse = generativeModel.generateContent(initialPrompt)
                val storyTurn = parseNarrativeResponse(aiResponse.text, newState)

                _currentTurnData.value = TurnData(storyTurn = storyTurn)

                saveGame()
            } catch (e: Exception) {
                handleError("startNewGame", e)
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun loadGame() {
        viewModelScope.launch {
            _isLoading.value = true
            val loadedState = GameSaveManager.loadGame(getApplication())
            if (loadedState != null) {
                _gameState.value = loadedState
                val welcomeTurn = createWelcomeBackTurn(loadedState)
                _currentTurnData.value = TurnData(storyTurn = welcomeTurn)
                _notification.value = Event("Đã tải lại cuộc phiêu lưu!")
            } else {
                _currentTurnData.value = null
            }
            _isLoading.value = false
        }
    }

    fun processAction(playerAction: PlayerAction) {
        if (_isLoading.value == true) return

        viewModelScope.launch {
            _isLoading.value = true
            val currentState = _gameState.value ?: return@launch

            try {
                val nextState = currentState.deepCopy()
                val actionResult = withContext(Dispatchers.Default) {
                    gameEngine.resolveAction(nextState, playerAction)
                }
                actionResult.stateChanges.forEach { it.apply(nextState) }
                nextState.recalculateCombatStats()
                _gameState.value = nextState

                val availableActions = gameEngine.getAvailableActions(nextState)

                val prompt = if (nextState.isInCombat) {
                    AdvancedPromptFactory.createCombatPrompt(nextState, playerAction.description, actionResult, availableActions)
                } else {
                    AdvancedPromptFactory.createDynamicPrompt(nextState, playerAction.description, actionResult, availableActions)
                }

                val aiResponse = generativeModel.generateContent(prompt)
                val storyTurn = parseNarrativeResponse(aiResponse.text, nextState)
                _currentTurnData.value = TurnData(storyTurn = storyTurn, actionResult = actionResult)
                saveGame()
            } catch (e: Exception) {
                handleError("processAction", e)
            } finally {
                _isLoading.value = false
            }
        }
    }

    private fun parseNarrativeResponse(responseText: String?, gameState: AdvancedGameState): StoryTurn {
        if (responseText.isNullOrBlank()) {
            return createFallbackTurn("AI không phản hồi.")
        }
        return try {
            val jsonString = extractJsonFromResponse(responseText) ?: return createFallbackTurn(responseText)
            val aiTurnResponse = jsonParser.decodeFromString<AITurnResponse>(jsonString)
            aiTurnResponse.toStoryTurn()
        } catch (e: Exception) {
            Log.e("ParseError", "Lỗi phân tích JSON từ AI: $responseText", e)
            createFallbackTurn("AI đã trả về một phản hồi không hợp lệ.")
        }
    }

    private fun extractJsonFromResponse(responseText: String): String? {
        val regex = "```json\\s*\\n([\\s\\S]*?)\\n\\s*```".toRegex()
        val match = regex.find(responseText)
        if (match != null && match.groupValues.size > 1) {
            return match.groupValues[1]
        }
        val startIndex = responseText.indexOf('{')
        val endIndex = responseText.lastIndexOf('}')
        if (startIndex != -1 && endIndex != -1 && endIndex > startIndex) {
            return responseText.substring(startIndex, endIndex + 1)
        }
        return null
    }

    private fun saveGame() {
        viewModelScope.launch(Dispatchers.IO) {
            _gameState.value?.let { GameSaveManager.saveGame(getApplication(), it) }
        }
    }

    private fun createWelcomeBackTurn(gameState: AdvancedGameState): StoryTurn {
        val scene = "Chào mừng trở lại, ${gameState.characterName}! Bạn đang ở ${gameState.currentLocation}. Tu vi hiện tại: ${gameState.cultivationRealm.title}."
        val choices = listOf(
            Choice("Tiếp tục khám phá", ActionType.EXPLORE.name),
            Choice("Kiểm tra hành trang", ActionType.INVENTORY.name)
        )
        return StoryTurn(scene, choices, "Sẵn sàng tiếp tục.")
    }

    private fun createFallbackTurn(message: String): StoryTurn {
        return StoryTurn(
            scene = "Đã xảy ra sự cố.\nChi tiết: $message",
            choices = listOf(Choice("Thử lại hành động trước đó", "RETRY_LAST")),
            analysis = "Lỗi hệ thống"
        )
    }

    private fun handleError(functionName: String, e: Exception) {
        Log.e("ViewModelError", "Lỗi trong hàm $functionName", e)
        _currentTurnData.value = TurnData(createFallbackTurn("Hệ thống gặp lỗi: ${e.message?.take(50)}"))
    }
}

@Serializable
data class Choice(
    val text: String,
    val action_type: String,
    val target_id: String? = null,
    val intensity: String? = "normal",
    val extra_param: String? = null
)

@Serializable
data class AITurnResponse(
    val scene: String,
    val choices: List<Choice>,
    val analysis: String
) {
    fun toStoryTurn() = StoryTurn(scene, choices, analysis)
}

data class StoryTurn(
    val scene: String,
    val choices: List<Choice>,
    val analysis: String
)

class Event<T>(private val content: T) {
    private var hasBeenHandled = false
    fun getContentIfNotHandled(): T? = if (hasBeenHandled) null else {
        hasBeenHandled = true
        content
    }
}