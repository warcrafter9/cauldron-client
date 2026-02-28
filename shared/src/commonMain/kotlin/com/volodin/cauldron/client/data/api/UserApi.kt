package com.volodin.cauldron.client.data.api

import com.volodin.cauldron.client.data.model.UserDto
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get

///**
// * REST-клиент для работы с пользователями (`/api/users/*`).
// *
// * Все методы требуют аутентификации — используется клиент с Bearer-токеном
// * из [HttpClientFactory.create].
// *
// * @param client  Аутентифицированный HTTP-клиент.
// * @param baseUrl Базовый URL сервера.
// */
class UserApi(private val client: HttpClient, private val baseUrl: String) {

    /**
     * Возвращает профиль текущего авторизованного пользователя.
     *
     * `GET /api/users/me`
     */
    suspend fun getMe(): UserDto =
        client.get("$baseUrl/api/users/me").body()

    /**
     * Возвращает профиль пользователя по его идентификатору.
     *
     * `GET /api/users/{id}`
     *
     * @param id UUID пользователя.
     */
    suspend fun getUser(id: String): UserDto =
        client.get("$baseUrl/api/users/$id").body()

    /**
     * Возвращает список всех зарегистрированных пользователей.
     *
     * Используется при создании чатов для выбора собеседника или участников группы.
     *
     * `GET /api/users`
     */
    suspend fun getAllUsers(): List<UserDto> =
        client.get("$baseUrl/api/users").body()
}
