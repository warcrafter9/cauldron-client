package com.volodin.cauldron.client.data.ws

import com.volodin.cauldron.client.data.model.MessageDto
import com.volodin.cauldron.client.data.store.TokenStore
import io.ktor.client.HttpClient
import io.ktor.client.plugins.websocket.webSocket
import io.ktor.websocket.Frame
import io.ktor.websocket.WebSocketSession
import io.ktor.websocket.readText
import io.ktor.websocket.send
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * Клиент WebSocket-соединения с сервером.
 *
 * ### Жизненный цикл
 * 1. [start] — запускает корутину подключения с экспоненциальным откатом (1 с → 30 с).
 * 2. После установки соединения отправляет JSON-аутентификацию и переподписывается
 *    на все чаты, которые были активны до разрыва.
 * 3. Входящие текстовые фреймы парсятся в [WsEvent] и эмитируются в [events].
 * 4. [stop] — отменяет корутину подключения и закрывает [scope].
 *
 * ### Протокол
 * Все сообщения — JSON с обязательным полем `"type"`. Поддерживаемые типы:
 * - Исходящие: `auth`, `subscribe`, `unsubscribe`, `typing`
 * - Входящие: `auth_ok`, `auth_error`, `new_message`, `message_edited`,
 *   `message_deleted`, `typing`, `error`
 *
 * @param wsHttpClient HTTP-клиент с поддержкой WebSocket (только плагин WebSockets).
 * @param tokenStore   Хранилище токенов для получения access-токена при аутентификации.
 * @param wsUrl        URL WebSocket-эндпоинта (например, `ws://localhost:8080/ws`).
 */
class WsClient(
    private val wsHttpClient: HttpClient,
    private val tokenStore: TokenStore,
    private val wsUrl: String
) {
    private val _events = MutableSharedFlow<WsEvent>(replay = 0, extraBufferCapacity = 64)

    /**
     * Поток событий от сервера. Подписчики получают события без буферизации
     * прошлых значений (`replay = 0`), кроме находящихся в очереди (`extraBufferCapacity = 64`).
     */
    val events: SharedFlow<WsEvent> = _events

    /** Собственный coroutine scope на [Dispatchers.Default] с [SupervisorJob]. */
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** Текущая активная WebSocket-сессия. `null` когда соединение разорвано. */
    private var session: WebSocketSession? = null

    /** Набор идентификаторов чатов, на которые подписан клиент. Переподписка при реконнекте. */
    private val subscribedChats = mutableSetOf<String>()

    /** Job корутины цикла переподключения. */
    private var connectJob: Job? = null

    private val json = Json { ignoreUnknownKeys = true }

    /**
     * Запускает цикл подключения с экспоненциальным откатом.
     *
     * При успешном подключении задержка сбрасывается до 1 с.
     * При ошибке — задержка удваивается (максимум 30 с).
     *
     * Повторный вызов [start] отменяет предыдущий цикл.
     */
    fun start() {
        connectJob?.cancel()
        connectJob = scope.launch {
            var backoff = 1000L
            while (isActive) {
                try {
                    connect()
                    backoff = 1000L
                } catch (e: Exception) {
                    delay(backoff)
                    backoff = minOf(backoff * 2, 30_000L)
                }
            }
        }
    }

    /**
     * Останавливает WebSocket-клиент и освобождает все ресурсы.
     *
     * После вызова объект нельзя использовать повторно.
     */
    fun stop() {
        connectJob?.cancel()
        connectJob = null
        scope.cancel()
    }

    /**
     * Подписывается на события чата с данным [chatId].
     *
     * Идентификатор запоминается для автоматической переподписки при реконнекте.
     *
     * @param chatId UUID чата.
     */
    suspend fun subscribe(chatId: String) {
        subscribedChats.add(chatId)
        session?.send("""{"type":"subscribe","chatId":"$chatId"}""")
    }

    /**
     * Отписывается от событий чата.
     *
     * @param chatId UUID чата.
     */
    suspend fun unsubscribe(chatId: String) {
        subscribedChats.remove(chatId)
        session?.send("""{"type":"unsubscribe","chatId":"$chatId"}""")
    }

    /**
     * Отправляет уведомление о том, что пользователь печатает сообщение.
     *
     * Вызывается при каждом изменении текстового поля в [com.volodin.cauldron.client.viewmodel.ChatViewModel].
     * Сервер рассылает событие [WsEvent.Typing] всем участникам чата.
     *
     * @param chatId UUID чата, в котором пользователь печатает.
     */
    suspend fun sendTyping(chatId: String) {
        session?.send("""{"type":"typing","chatId":"$chatId"}""")
    }

    /**
     * Устанавливает WebSocket-соединение и обрабатывает входящие фреймы.
     *
     * Метод блокирует корутину до разрыва соединения.
     * При успешном подключении:
     * 1. Аутентифицируется access-токеном.
     * 2. Переподписывается на все ранее активные чаты.
     * 3. В цикле читает фреймы и передаёт их в [parseAndEmit].
     */
    private suspend fun connect() {
        wsHttpClient.webSocket(wsUrl) {
            session = this

            // Аутентификация через JSON-сообщение
            val token = tokenStore.getAccessToken()
            if (token != null) {
                send("""{"type":"auth","token":"$token"}""")
            }

            // Переподписка на чаты после реконнекта
            for (chatId in subscribedChats) {
                send("""{"type":"subscribe","chatId":"$chatId"}""")
            }

            for (frame in incoming) {
                if (frame is Frame.Text) {
                    parseAndEmit(frame.readText())
                }
            }
        }
    }

    /**
     * Парсит входящий текстовый JSON-фрейм и эмитирует соответствующий [WsEvent].
     *
     * Неизвестные типы (`else -> null`) и некорректный JSON молча игнорируются.
     *
     * @param text Текстовое содержимое WebSocket-фрейма.
     */
    private fun parseAndEmit(text: String) {
        try {
            val obj = json.parseToJsonElement(text).jsonObject
            val type = obj["type"]?.jsonPrimitive?.content ?: return

            val event: WsEvent? = when (type) {
                "auth_ok" -> WsEvent.AuthOk(obj["userId"]?.jsonPrimitive?.content ?: "")
                "auth_error" -> WsEvent.AuthError(obj["message"]?.jsonPrimitive?.content ?: "")
                "new_message" -> {
                    val msgObj = obj["message"]?.jsonObject ?: return
                    WsEvent.NewMessage(json.decodeFromJsonElement<MessageDto>(msgObj))
                }
                "message_edited" -> {
                    val msgObj = obj["message"]?.jsonObject ?: return
                    WsEvent.MessageEdited(json.decodeFromJsonElement<MessageDto>(msgObj))
                }
                "message_deleted" -> WsEvent.MessageDeleted(
                    chatId = obj["chatId"]?.jsonPrimitive?.content ?: return,
                    messageId = obj["messageId"]?.jsonPrimitive?.content ?: return
                )
                "typing" -> WsEvent.Typing(
                    chatId = obj["chatId"]?.jsonPrimitive?.content ?: return,
                    userId = obj["userId"]?.jsonPrimitive?.content ?: return
                )
                "error" -> WsEvent.Error(obj["message"]?.jsonPrimitive?.content ?: "")
                else -> null
            }

            event?.let { scope.launch { _events.emit(it) } }
        } catch (_: Exception) {
            // Некорректный JSON-фрейм — игнорируем
        }
    }
}
