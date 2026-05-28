package com.example.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.Task
import com.example.data.TaskRepository
import com.example.network.GeminiClient
import com.example.speech.SpeechToTextHelper
import com.example.speech.TextToSpeechHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val isUser: Boolean,
    val isVoice: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

class ToDoViewModel(application: Application) : AndroidViewModel(application) {
    private val taskRepository: TaskRepository
    val allTasks: StateFlow<List<Task>>

    private val _chatMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

    private val _isAiThinking = MutableStateFlow(false)
    val isAiThinking: StateFlow<Boolean> = _isAiThinking.asStateFlow()

    private val speechToTextHelper = SpeechToTextHelper(application)
    val sttListeningState: StateFlow<Boolean> = speechToTextHelper.isListening
    val sttErrorState: StateFlow<String?> = speechToTextHelper.errorState

    private val textToSpeechHelper = TextToSpeechHelper(application)

    init {
        val database = AppDatabase.getDatabase(application)
        taskRepository = TaskRepository(database.taskDao())
        
        allTasks = taskRepository.allTasks.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        // Initial onboarding greeting message from the AI Assistant
        _chatMessages.value = listOf(
            ChatMessage(
                text = "Hello! I'm your AI To-Do Assistant. You can speak to me or type your commands. Try saying 'Add task to play guitar at 8 PM'!",
                isUser = false
            )
        )
    }

    // Direct Database Actions (User Finger Actions)
    fun addTask(title: String, priority: String = "Medium", deadline: String? = null) {
        viewModelScope.launch {
            val task = Task(title = title, priority = priority, deadline = deadline)
            taskRepository.insert(task)
        }
    }

    fun toggleTaskCompletion(task: Task) {
        viewModelScope.launch {
            taskRepository.update(task.copy(isCompleted = !task.isCompleted))
        }
    }

    fun deleteTask(taskId: Int) {
        viewModelScope.launch {
            taskRepository.deleteById(taskId)
        }
    }

    fun clearAllTasks() {
        viewModelScope.launch {
            taskRepository.clearAll()
        }
    }

    // --- Voice Assistant Flow ---

    fun startListeningVoice() {
        textToSpeechHelper.stop() // Interrupt speech if currently dictating
        speechToTextHelper.startListening { spokenText ->
            processUserQuery(spokenText, isVoiceInput = true)
        }
    }

    fun stopListeningVoice() {
        speechToTextHelper.stopListening()
    }

    // Main query orchestrator
    fun processUserQuery(queryText: String, isVoiceInput: Boolean = false) {
        if (queryText.trim().isBlank()) return

        // Append user prompt to Chat List
        val userMessage = ChatMessage(text = queryText, isUser = true, isVoice = isVoiceInput)
        _chatMessages.value = _chatMessages.value + userMessage

        _isAiThinking.value = true

        viewModelScope.launch {
            try {
                // Get snapshots of current tasks to supply Gemini as index framework
                val currentTasks = allTasks.value
                val contextBuilder = StringBuilder()
                currentTasks.forEachIndexed { idx, task ->
                    contextBuilder.append("${idx + 1}. [ID: ${task.id}] (Title: ${task.title}, Priority: ${task.priority}, Deadline: ${task.deadline ?: "none"}, Completed: ${task.isCompleted})\n")
                }
                val tasksContext = if (contextBuilder.isEmpty()) "No active tasks in database." else contextBuilder.toString()

                // Execute Gemini call
                val aiCommand = GeminiClient.parseCommand(queryText, tasksContext)

                // Execute corresponding database action
                when (aiCommand.action.lowercase()) {
                    "add" -> {
                        val title = aiCommand.taskTitle ?: queryText
                        val priority = aiCommand.priority ?: "Medium"
                        val deadline = aiCommand.deadline
                        taskRepository.insert(Task(title = title, priority = priority, deadline = deadline))
                    }
                    "delete" -> {
                        val targetIndex = aiCommand.taskIndex
                        if (targetIndex != null && targetIndex >= 1 && targetIndex <= currentTasks.size) {
                            val targetTask = currentTasks[targetIndex - 1]
                            taskRepository.deleteById(targetTask.id)
                        } else {
                            Log.w("ToDoViewModel", "Parsed action delete with invalid index: $targetIndex")
                        }
                    }
                    "clear" -> {
                        taskRepository.clearAll()
                    }
                    "view" -> {
                        // Displaying AI summary or list is handled inside replyText
                    }
                }

                // Add response to the chat feed
                val assistantMessage = ChatMessage(text = aiCommand.replyText, isUser = false)
                _chatMessages.value = _chatMessages.value + assistantMessage

                // Dictate response out loud using TTS fallback
                textToSpeechHelper.speak(aiCommand.replyText)

            } catch (e: Exception) {
                Log.e("ToDoViewModel", "Error processing command", e)
                val errorMessage = ChatMessage(
                    text = "Sorry, I had trouble parsing that command: ${e.localizedMessage}",
                    isUser = false
                )
                _chatMessages.value = _chatMessages.value + errorMessage
            } finally {
                _isAiThinking.value = false
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        speechToTextHelper.destroy()
        textToSpeechHelper.shutdown()
    }
}
