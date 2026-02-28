package com.volodin.cauldron.client.data.model

import kotlinx.serialization.Serializable

/**
 * DTO чата.
 *
 * @property id        Уникальный идентификатор чата (UUID).
 * @property type      Тип чата: личный ([ChatType.DIRECT]) или групповой ([ChatType.GROUP]).
 * @property name      Название чата. Для личных чатов обычно `null`.
 * @property memberIds Список UUID участников чата.
 * @property createdAt Дата и время создания чата в формате ISO-8601.
 */
@Serializable
data class ChatDto(
    val id: String,
    val type: ChatType,
    val name: String? = null,
    val memberIds: List<String>,
    val createdAt: String
)

/**
 * Тип чата.
 *
 * - [DIRECT] — личный чат между двумя пользователями.
 * - [GROUP]  — групповой чат с произвольным числом участников.
 */
@Serializable
enum class ChatType {
    DIRECT, GROUP
}
