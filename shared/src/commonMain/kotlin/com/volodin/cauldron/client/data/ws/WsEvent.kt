package com.volodin.cauldron.client.data.ws

import com.volodin.cauldron.client.data.model.MessageDto

/**
 * Sealed-иерархия событий, получаемых через WebSocket-соединение.
 *
 * Сервер отправляет JSON-фреймы с полем `"type"`, которое определяет
 * конкретный подкласс события. Парсинг выполняется в [WsClient.parseAndEmit].
 */
sealed class WsEvent {

    /**
     * Новое сообщение в чате, на который подписан клиент.
     *
     * @property message Полный DTO пришедшего сообщения.
     */
    data class NewMessage(val message: MessageDto) : WsEvent()

    /**
     * Существующее сообщение было отредактировано другим участником.
     *
     * @property message Обновлённый DTO сообщения.
     */
    data class MessageEdited(val message: MessageDto) : WsEvent()

    /**
     * Сообщение было удалено.
     *
     * @property chatId    Идентификатор чата, в котором удалено сообщение.
     * @property messageId Идентификатор удалённого сообщения.
     */
    data class MessageDeleted(val chatId: String, val messageId: String) : WsEvent()

    /**
     * Один из участников чата печатает сообщение.
     *
     * Клиент отображает индикатор ввода и автоматически скрывает его через 3 секунды.
     *
     * @property chatId  Идентификатор чата, в котором печатают.
     * @property userId  Идентификатор печатающего пользователя.
     */
    data class Typing(val chatId: String, val userId: String) : WsEvent()

    /**
     * WebSocket-соединение успешно аутентифицировано.
     *
     * Сервер присылает это событие после обработки сообщения `{"type":"auth","token":"..."}`.
     *
     * @property userId Идентификатор аутентифицированного пользователя.
     */
    data class AuthOk(val userId: String) : WsEvent()

    /**
     * Аутентификация по WebSocket завершилась ошибкой (неверный или просроченный токен).
     *
     * @property message Описание ошибки от сервера.
     */
    data class AuthError(val message: String) : WsEvent()

    /**
     * Произошла ошибка на стороне сервера.
     *
     * @property message Описание ошибки.
     */
    data class Error(val message: String) : WsEvent()
}
