package com.volodin.cauldron.client.data.model

import kotlinx.serialization.Serializable

/**
 * DTO пользователя, возвращаемый сервером.
 *
 * @property id        Уникальный идентификатор пользователя (UUID).
 * @property email     Адрес электронной почты.
 * @property nickname  Отображаемое имя пользователя.
 * @property createdAt Дата и время регистрации в формате ISO-8601.
 */
@Serializable
data class UserDto(
    val id: String,
    val email: String,
    val nickname: String,
    val createdAt: String
)
