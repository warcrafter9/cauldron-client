package com.volodin.cauldron.client.viewmodel

import com.volodin.cauldron.client.data.model.MessageDto
import com.volodin.cauldron.client.data.model.UserDto
import com.volodin.cauldron.client.data.repository.ChatRepository
import com.volodin.cauldron.client.data.ws.WsEvent
import com.volodin.cauldron.client.navigation.Navigator
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.launch

sealed class ChatUiState {
    data object Loading : ChatUiState()
    data class Ready(val messages: List<MessageDto>, val currentUserId: String) : ChatUiState()
    data class Error(val message: String) : ChatUiState()
}

class ChatViewModel(
    private val chatRepository: ChatRepository,
    private val navigator: Navigator,
    val chatId: String
) : BaseViewModel() {

    private val _uiState = MutableStateFlow<ChatUiState>(ChatUiState.Loading)
    val uiState: StateFlow<ChatUiState> = _uiState

    private val _typingUsers = MutableStateFlow<Set<String>>(emptySet())
    val typingUsers: StateFlow<Set<String>> = _typingUsers

    private val _editingMessage = MutableStateFlow<MessageDto?>(null)
    val editingMessage: StateFlow<MessageDto?> = _editingMessage

    private var currentUserId: String = ""

    init {
        init()
    }

    private fun init() {
        scope.launch {
            try {
                val me = chatRepository.getMe()
                currentUserId = me.id

                chatRepository.subscribeToChat(chatId)
                chatRepository.observeWsEvents(scope)
                chatRepository.loadMessages(chatId)

                // Observe typing events
                launch {
                    chatRepository.messagesFlow(chatId).collect { messages ->
                        _uiState.value = ChatUiState.Ready(messages, currentUserId)
                    }
                }

                // Observe typing via WsClient events through repository
                observeTypingEvents()
            } catch (e: Exception) {
                _uiState.value = ChatUiState.Error(e.message ?: "Ошибка загрузки чата")
            }
        }
    }

    private fun observeTypingEvents() {
        scope.launch {
            chatRepository.wsEvents()
                .filterIsInstance<WsEvent.Typing>()
                .collect { event ->
                    if (event.chatId == chatId && event.userId != currentUserId) {
                        _typingUsers.value = _typingUsers.value + event.userId
                        launch {
                            delay(3000)
                            _typingUsers.value = _typingUsers.value - event.userId
                        }
                    }
                }
        }
    }

    fun sendMessage(content: String) {
        if (content.isBlank()) return
        scope.launch {
            try {
                chatRepository.sendMessage(chatId, content.trim())
            } catch (e: Exception) {
                // TODO: show toast
            }
        }
    }

    fun startEditing(message: MessageDto) {
        _editingMessage.value = message
    }

    fun cancelEditing() {
        _editingMessage.value = null
    }

    fun submitEdit(content: String) {
        val msg = _editingMessage.value ?: return
        if (content.isBlank()) return
        scope.launch {
            try {
                val updated = chatRepository.editMessage(chatId, msg.id, content.trim())
                _editingMessage.value = null
                // Update in local cache
                val state = _uiState.value
                if (state is ChatUiState.Ready) {
                    _uiState.value = state.copy(
                        messages = state.messages.map { if (it.id == updated.id) updated else it }
                    )
                }
            } catch (e: Exception) {
                // TODO: show toast
            }
        }
    }

    fun deleteMessage(messageId: String) {
        scope.launch {
            try {
                chatRepository.deleteMessage(chatId, messageId)
            } catch (e: Exception) {
                // TODO: show toast
            }
        }
    }

    fun sendTyping() {
        scope.launch {
            try {
                chatRepository.sendTyping(chatId)
            } catch (_: Exception) {}
        }
    }

    fun loadMoreMessages(currentSize: Int) {
        val page = currentSize / 50
        scope.launch {
            try {
                chatRepository.loadMessages(chatId, page)
            } catch (_: Exception) {}
        }
    }

    fun navigateBack() = navigator.navigateBack()

    override fun clear() {
        scope.launch {
            try { chatRepository.unsubscribeFromChat(chatId) } catch (_: Exception) {}
        }
        super.clear()
    }
}
