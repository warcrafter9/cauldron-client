package com.volodin.cauldron.client.data.api

import com.volodin.cauldron.client.data.model.ChatDto
import com.volodin.cauldron.client.data.model.MessageDto
import com.volodin.cauldron.client.data.model.PagedMessages
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.serialization.Serializable

///**
// * REST-клиент для работы с чатами и сообщениями (`/api/chats/*`).
// *
// * Все методы требуют аутентификации — используется клиент с Bearer-токеном
// * из [HttpClientFactory.create].
// *
// * @param client  Аутентифицированный HTTP-клиент.
// * @param baseUrl Базовый URL сервера.
// */
class ChatApi(private val client: HttpClient, private val baseUrl: String) {

    /**
     * Возвращает список всех чатов текущего пользователя.
     *
     * `GET /api/chats`
     */
    suspend fun getChats(): List<ChatDto> =
        client.get("$baseUrl/api/chats").body()

    /**
     * Создаёт личный чат с указанным пользователем.
     *
     * Если личный чат с этим пользователем уже существует, сервер возвращает
     * существующий чат.
     *
     * `POST /api/chats/direct`
     *
     * @param userId UUID пользователя, с которым создаётся чат.
     */
    suspend fun createDirectChat(userId: String): ChatDto =
        client.post("$baseUrl/api/chats/direct") {
            contentType(ContentType.Application.Json)
            setBody(CreateDirectChatRequest(userId))
        }.body()

    /**
     * Создаёт групповой чат с заданным именем и участниками.
     *
     * `POST /api/chats/group`
     *
     * @param name      Название группы.
     * @param memberIds UUID участников (без создателя — он добавляется автоматически).
     */
    suspend fun createGroupChat(name: String, memberIds: List<String>): ChatDto =
        client.post("$baseUrl/api/chats/group") {
            contentType(ContentType.Application.Json)
            setBody(CreateGroupChatRequest(name, memberIds))
        }.body()

    /**
     * Возвращает данные конкретного чата по его идентификатору.
     *
     * `GET /api/chats/{chatId}`
     *
     * @param chatId UUID чата.
     */
    suspend fun getChat(chatId: String): ChatDto =
        client.get("$baseUrl/api/chats/$chatId").body()

    /**
     * Загружает страницу сообщений чата в порядке убывания времени (новые — первые).
     *
     * `GET /api/chats/{chatId}/messages?page=&size=&sort=createdAt&direction=DESC`
     *
     * @param chatId UUID чата.
     * @param page   Номер страницы (0-based). По умолчанию 0 (самые свежие сообщения).
     * @param size   Размер страницы. По умолчанию 50.
     */
    suspend fun getMessages(chatId: String, page: Int = 0, size: Int = 50): PagedMessages =
        client.get("$baseUrl/api/chats/$chatId/messages?page=$page&size=$size&sort=createdAt&direction=DESC").body()

    /**
     * Отправляет текстовое сообщение в чат.
     *
     * `POST /api/chats/{chatId}/messages`
     *
     * @param chatId  UUID чата.
     * @param content Текст сообщения.
     * @return Созданное сообщение с сервера.
     */
    suspend fun sendMessage(chatId: String, content: String): MessageDto =
        client.post("$baseUrl/api/chats/$chatId/messages") {
            contentType(ContentType.Application.Json)
            setBody(SendMessageRequest(content))
        }.body()

    /**
     * Редактирует существующее сообщение.
     *
     * `PATCH /api/chats/{chatId}/messages/{messageId}`
     *
     * @param chatId    UUID чата.
     * @param messageId UUID редактируемого сообщения.
     * @param content   Новый текст сообщения.
     * @return Обновлённое сообщение с сервера.
     */
    suspend fun editMessage(chatId: String, messageId: String, content: String): MessageDto =
        client.patch("$baseUrl/api/chats/$chatId/messages/$messageId") {
            contentType(ContentType.Application.Json)
            setBody(EditMessageRequest(content))
        }.body()

    /**
     * Мягко удаляет сообщение (помечает как удалённое).
     *
     * `DELETE /api/chats/{chatId}/messages/{messageId}`
     *
     * @param chatId    UUID чата.
     * @param messageId UUID удаляемого сообщения.
     */
    suspend fun deleteMessage(chatId: String, messageId: String) {
        client.delete("$baseUrl/api/chats/$chatId/messages/$messageId")
    }

    @Serializable
    private data class CreateDirectChatRequest(val userId: String)

    @Serializable
    private data class CreateGroupChatRequest(val name: String, val memberIds: List<String>)

    @Serializable
    private data class SendMessageRequest(val content: String)

    @Serializable
    private data class EditMessageRequest(val content: String)
}
