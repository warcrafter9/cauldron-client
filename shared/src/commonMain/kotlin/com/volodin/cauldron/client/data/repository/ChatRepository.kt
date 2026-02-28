package com.volodin.cauldron.client.data.repository

import com.volodin.cauldron.client.data.api.ChatApi
import com.volodin.cauldron.client.data.api.UserApi
import com.volodin.cauldron.client.data.model.ChatDto
import com.volodin.cauldron.client.data.model.MessageDto
import com.volodin.cauldron.client.data.model.UserDto
import com.volodin.cauldron.client.data.ws.WsClient
import com.volodin.cauldron.client.data.ws.WsEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.launch

/**
 * Главный репозиторий приложения — объединяет чаты, сообщения и WebSocket.
 *
 * ### Кеш сообщений
 * Сообщения каждого чата хранятся в отдельном [MutableStateFlow] в [_messagesByChat].
 * Поток создаётся лениво при первом обращении к [messagesFlow].
 * Порядок в кеше — от старых к новым (для отображения снизу вверх).
 *
 * ### WebSocket-события
 * [observeWsEvents] запускает три корутины, которые прослушивают [WsClient.events]
 * и обновляют кеш:
 * - [WsEvent.NewMessage]     → добавляет сообщение (если его ещё нет).
 * - [WsEvent.MessageEdited]  → заменяет сообщение в кеше.
 * - [WsEvent.MessageDeleted] → помечает сообщение как удалённое (`deleted = true`).
 *
 * @param chatApi  REST-клиент для работы с чатами и сообщениями.
 * @param userApi  REST-клиент для работы с пользователями.
 * @param wsClient WebSocket-клиент для получения событий реального времени.
 */
class ChatRepository(
    private val chatApi: ChatApi,
    private val userApi: UserApi,
    private val wsClient: WsClient
) {
    private val _chats = MutableStateFlow<List<ChatDto>>(emptyList())

    /** Актуальный список чатов текущего пользователя. Обновляется через [loadChats]. */
    val chats: StateFlow<List<ChatDto>> = _chats

    /** Кеш сообщений: chatId → поток упорядоченных сообщений (старые первые). */
    private val _messagesByChat = mutableMapOf<String, MutableStateFlow<List<MessageDto>>>()

    /**
     * Возвращает поток сообщений для чата [chatId].
     *
     * Если поток ещё не создан, инициализирует его пустым списком.
     */
    fun messagesFlow(chatId: String): StateFlow<List<MessageDto>> =
        _messagesByChat.getOrPut(chatId) { MutableStateFlow(emptyList()) }

    /**
     * Возвращает SharedFlow событий WebSocket.
     *
     * ViewModel-и могут фильтровать его через [filterIsInstance] для нужных типов событий.
     */
    fun wsEvents(): SharedFlow<WsEvent> = wsClient.events

    /**
     * Запускает наблюдение за WebSocket-событиями и обновляет кеш сообщений.
     *
     * Должен вызываться один раз при инициализации (например, в [ChatViewModel]).
     * Корутины привязаны к переданному [scope] и завершатся вместе с ним.
     *
     * @param scope Coroutine scope, в котором работают наблюдатели.
     */
    fun observeWsEvents(scope: CoroutineScope) {
        // Новое сообщение — добавляем в конец списка, если его ещё нет
        scope.launch {
            wsClient.events.filterIsInstance<WsEvent.NewMessage>().collect { event ->
                val cache = _messagesByChat.getOrPut(event.message.chatId) { MutableStateFlow(emptyList()) }
                if (cache.value.none { it.id == event.message.id }) {
                    cache.value = cache.value + event.message
                }
            }
        }
        // Редактирование — заменяем сообщение по id
        scope.launch {
            wsClient.events.filterIsInstance<WsEvent.MessageEdited>().collect { event ->
                val cache = _messagesByChat[event.message.chatId] ?: return@collect
                cache.value = cache.value.map { if (it.id == event.message.id) event.message else it }
            }
        }
        // Удаление — помечаем как deleted без удаления из списка
        scope.launch {
            wsClient.events.filterIsInstance<WsEvent.MessageDeleted>().collect { event ->
                val cache = _messagesByChat[event.chatId] ?: return@collect
                cache.value = cache.value.map { msg ->
                    if (msg.id == event.messageId) msg.copy(deleted = true) else msg
                }
            }
        }
    }

    /**
     * Загружает список чатов с сервера и обновляет [chats].
     */
    suspend fun loadChats() {
        _chats.value = chatApi.getChats()
    }

    /**
     * Загружает страницу сообщений чата и обновляет локальный кеш.
     *
     * - При [page] == 0 полностью заменяет кеш (первичная загрузка).
     * - При [page] > 0 добавляет старые сообщения в начало (подгрузка истории).
     *
     * Сервер возвращает сообщения в порядке DESC, поэтому список разворачивается
     * перед сохранением (старые → новые).
     *
     * @param chatId UUID чата.
     * @param page   Номер страницы (0-based).
     */
    suspend fun loadMessages(chatId: String, page: Int = 0) {
        val paged = chatApi.getMessages(chatId, page)
        val cache = _messagesByChat.getOrPut(chatId) { MutableStateFlow(emptyList()) }
        cache.value = if (page == 0) {
            paged.content.reversed() // Показываем старые сообщения первыми
        } else {
            paged.content.reversed() + cache.value // Вставляем историю перед текущими
        }
    }

    /**
     * Отправляет текстовое сообщение в чат.
     *
     * @param chatId  UUID чата.
     * @param content Текст сообщения.
     * @return Созданное сообщение от сервера.
     */
    suspend fun sendMessage(chatId: String, content: String): MessageDto =
        chatApi.sendMessage(chatId, content)

    /**
     * Редактирует сообщение.
     *
     * @param chatId    UUID чата.
     * @param messageId UUID редактируемого сообщения.
     * @param content   Новый текст.
     * @return Обновлённое сообщение от сервера.
     */
    suspend fun editMessage(chatId: String, messageId: String, content: String): MessageDto =
        chatApi.editMessage(chatId, messageId, content)

    /**
     * Удаляет сообщение (мягкое удаление на сервере).
     *
     * @param chatId    UUID чата.
     * @param messageId UUID удаляемого сообщения.
     */
    suspend fun deleteMessage(chatId: String, messageId: String) =
        chatApi.deleteMessage(chatId, messageId)

    /**
     * Создаёт личный чат с пользователем и добавляет его в локальный список [chats].
     *
     * @param userId UUID пользователя-собеседника.
     * @return Созданный чат.
     */
    suspend fun createDirectChat(userId: String): ChatDto {
        val chat = chatApi.createDirectChat(userId)
        _chats.value = _chats.value + chat
        return chat
    }

    /**
     * Создаёт групповой чат и добавляет его в локальный список [chats].
     *
     * @param name      Название группы.
     * @param memberIds UUID участников (без текущего пользователя).
     * @return Созданный чат.
     */
    suspend fun createGroupChat(name: String, memberIds: List<String>): ChatDto {
        val chat = chatApi.createGroupChat(name, memberIds)
        _chats.value = _chats.value + chat
        return chat
    }

    /**
     * Возвращает профиль текущего пользователя.
     */
    suspend fun getMe(): UserDto = userApi.getMe()

    /**
     * Возвращает список всех пользователей (для выбора участников чата).
     */
    suspend fun getAllUsers(): List<UserDto> = userApi.getAllUsers()

    /**
     * Подписывается на WebSocket-события чата.
     *
     * @param chatId UUID чата.
     */
    suspend fun subscribeToChat(chatId: String) = wsClient.subscribe(chatId)

    /**
     * Отписывается от WebSocket-событий чата.
     *
     * @param chatId UUID чата.
     */
    suspend fun unsubscribeFromChat(chatId: String) = wsClient.unsubscribe(chatId)

    /**
     * Отправляет уведомление о наборе текста другим участникам чата.
     *
     * @param chatId UUID чата.
     */
    suspend fun sendTyping(chatId: String) = wsClient.sendTyping(chatId)
}
