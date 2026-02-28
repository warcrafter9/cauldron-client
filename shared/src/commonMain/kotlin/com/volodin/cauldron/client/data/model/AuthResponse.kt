package com.volodin.cauldron.client.data.model

import kotlinx.serialization.Serializable

/**
 * Ответ сервера при успешной аутентификации или регистрации.
 *
 * @property accessToken  JWT-токен доступа для авторизации запросов.
 * @property refreshToken Токен обновления для получения нового access-токена.
 * @property expiresIn    Время жизни access-токена в секундах.
 * @property user         Данные аутентифицированного пользователя.
 */
@Serializable
data class AuthResponse(
    val accessToken: String,
    val refreshToken: String,
    val expiresIn: Long,
    val user: UserDto
)
