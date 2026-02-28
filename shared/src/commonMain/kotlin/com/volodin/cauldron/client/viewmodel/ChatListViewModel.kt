package com.volodin.cauldron.client.viewmodel

import com.volodin.cauldron.client.data.model.ChatDto
import com.volodin.cauldron.client.data.model.UserDto
import com.volodin.cauldron.client.data.repository.AuthRepository
import com.volodin.cauldron.client.data.repository.ChatRepository
import com.volodin.cauldron.client.navigation.Navigator
import com.volodin.cauldron.client.navigation.Screen
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * Состояние UI экрана списка чатов.
 */
sealed class ChatListUiState {
    /** Идёт загрузка данных. */
    data object Loading : ChatListUiState()

    /**
     * Данные успешно загружены.
     *
     * @property chats       Список чатов текущего пользователя.
     * @property currentUser Профиль текущего пользователя (используется для фильтрации
     *                       и отображения имён в личных чатах).
     */
    data class Success(val chats: List<ChatDto>, val currentUser: UserDto?) : ChatListUiState()

    /**
     * Произошла ошибка загрузки.
     *
     * @property message Текст ошибки.
     */
    data class Error(val message: String) : ChatListUiState()
}

/**
 * Состояние диалога создания нового чата.
 */
sealed class CreateChatDialog {
    /** Диалог закрыт. */
    data object None : CreateChatDialog()

    /**
     * Открыт диалог создания личного чата.
     *
     * @property users Список доступных пользователей (текущий исключён).
     */
    data class DirectChat(val users: List<UserDto>) : CreateChatDialog()

    /**
     * Открыт диалог создания группового чата.
     *
     * @property users Список доступных пользователей (текущий исключён).
     */
    data class GroupChat(val users: List<UserDto>) : CreateChatDialog()
}

/**
 * ViewModel экрана списка чатов.
 *
 * При инициализации автоматически загружает профиль текущего пользователя
 * и список его чатов. Результат отображается через [uiState].
 *
 * @param chatRepository  Репозиторий чатов.
 * @param authRepository  Репозиторий аутентификации (для logout).
 * @param navigator       Навигатор для перехода в чат или на экран входа.
 */
class ChatListViewModel(
    private val chatRepository: ChatRepository,
    private val authRepository: AuthRepository,
    private val navigator: Navigator
) : BaseViewModel() {

    private val _uiState = MutableStateFlow<ChatListUiState>(ChatListUiState.Loading)

    /** Текущее состояние UI списка чатов. */
    val uiState: StateFlow<ChatListUiState> = _uiState

    private val _createDialog = MutableStateFlow<CreateChatDialog>(CreateChatDialog.None)

    /** Состояние диалога создания нового чата. */
    val createDialog: StateFlow<CreateChatDialog> = _createDialog

    /** Профиль текущего пользователя, кешируется для фильтрации списков. */
    private var currentUser: UserDto? = null

    init {
        load()
    }

    /**
     * Загружает профиль пользователя и список чатов.
     *
     * Вызывается автоматически при создании ViewModel и доступен для
     * кнопки "Повторить" при ошибке.
     */
    fun load() {
        scope.launch {
            try {
                currentUser = chatRepository.getMe()
                chatRepository.loadChats()
                collectChats()
            } catch (e: Exception) {
                _uiState.value = ChatListUiState.Error(e.message ?: "Ошибка загрузки")
            }
        }
    }

    /**
     * Подписывается на [ChatRepository.chats] и обновляет [uiState] при каждом изменении.
     */
    private fun collectChats() {
        scope.launch {
            chatRepository.chats.collect { chats ->
                _uiState.value = ChatListUiState.Success(chats, currentUser)
            }
        }
    }

    /**
     * Открывает экран выбранного чата.
     *
     * Определяет отображаемое имя: явное название чата → "Чат" для личных → "Групповой чат".
     *
     * @param chat Выбранный чат.
     */
    fun openChat(chat: ChatDto) {
        val name = when {
            chat.name != null -> chat.name
            chat.type.name == "DIRECT" -> "Чат"
            else -> "Групповой чат"
        }
        navigator.navigateTo(Screen.Chat(chat.id, name))
    }

    /**
     * Открывает диалог создания личного чата, предварительно загружая список пользователей.
     *
     * Текущий пользователь исключается из списка.
     */
    fun showDirectChatDialog() {
        scope.launch {
            try {
                val users = chatRepository.getAllUsers()
                    .filter { it.id != currentUser?.id }
                _createDialog.value = CreateChatDialog.DirectChat(users)
            } catch (e: Exception) {
                // ignore
            }
        }
    }

    /**
     * Открывает диалог создания группового чата, предварительно загружая список пользователей.
     *
     * Текущий пользователь исключается из списка участников для выбора.
     */
    fun showGroupChatDialog() {
        scope.launch {
            try {
                val users = chatRepository.getAllUsers()
                    .filter { it.id != currentUser?.id }
                _createDialog.value = CreateChatDialog.GroupChat(users)
            } catch (e: Exception) {
                // ignore
            }
        }
    }

    /**
     * Закрывает диалог создания чата.
     */
    fun dismissDialog() {
        _createDialog.value = CreateChatDialog.None
    }

    /**
     * Создаёт личный чат с пользователем и открывает его.
     *
     * @param userId UUID выбранного пользователя.
     */
    fun createDirectChat(userId: String) {
        scope.launch {
            try {
                val chat = chatRepository.createDirectChat(userId)
                _createDialog.value = CreateChatDialog.None
                navigator.navigateTo(Screen.Chat(chat.id, "Чат"))
            } catch (e: Exception) {
                _uiState.value = ChatListUiState.Error(e.message ?: "Ошибка создания чата")
            }
        }
    }

    /**
     * Создаёт групповой чат и открывает его.
     *
     * @param name      Название группы.
     * @param memberIds UUID выбранных участников.
     */
    fun createGroupChat(name: String, memberIds: List<String>) {
        scope.launch {
            try {
                val chat = chatRepository.createGroupChat(name, memberIds)
                _createDialog.value = CreateChatDialog.None
                navigator.navigateTo(Screen.Chat(chat.id, name))
            } catch (e: Exception) {
                _uiState.value = ChatListUiState.Error(e.message ?: "Ошибка создания чата")
            }
        }
    }

    /**
     * Выходит из системы: очищает токены и возвращает на экран входа.
     */
    fun logout() {
        authRepository.logout()
        navigator.replaceWith(Screen.Login)
    }
}
