package com.volodin.cauldron.client.data.model

import kotlinx.serialization.Serializable

/**
 * DTO сообщения в чате.
 *
 * @property id        Уникальный идентификатор сообщения (UUID).
 * @property chatId    Идентификатор чата, которому принадлежит сообщение.
 * @property senderId  Идентификатор пользователя, отправившего сообщение.
 * @property content   Текстовое содержимое сообщения.
 * @property createdAt Дата и время отправки в формате ISO-8601.
 * @property editedAt  Дата и время последнего редактирования. `null`, если не редактировалось.
 * @property deleted   `true`, если сообщение помечено как удалённое (мягкое удаление).
 */
@Serializable
data class MessageDto(
    val id: String,
    val chatId: String,
    val senderId: String,
    val content: String,
    val createdAt: String,
    val editedAt: String? = null,
    val deleted: Boolean = false
)

/**
 * Постранично разбитый список сообщений.
 *
 * Сервер возвращает сообщения в порядке убывания времени (DESC),
 * поэтому клиент разворачивает список перед отображением.
 *
 * @property content       Список сообщений на текущей странице.
 * @property totalElements Общее количество сообщений в чате.
 * @property totalPages    Общее количество страниц.
 * @property currentPage   Индекс текущей страницы (0-based).
 * @property size          Максимальный размер страницы.
 */
@Serializable
data class PagedMessages(
    val content: List<MessageDto>,
    val totalElements: Long,
    val totalPages: Int,
    val currentPage: Int,
    val size: Int
)
