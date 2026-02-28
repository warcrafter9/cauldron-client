package com.volodin.cauldron.client.data.api

import com.volodin.cauldron.client.data.model.AuthResponse
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.serialization.Serializable

///**
// * REST-клиент для эндпоинтов аутентификации (`/api/auth/*`).
// *
// * Использует анонимный [HttpClient] (без Bearer-токена), так как все методы
// * данного класса работают до или независимо от активной сессии пользователя.
// *
// * @param client  Анонимный HTTP-клиент (без плагина авторизации).
// * @param baseUrl Базовый URL сервера.
// */
class AuthApi(private val client: HttpClient, private val baseUrl: String) {

    /**
     * Выполняет вход в систему по email и паролю.
     *
     * `POST /api/auth/login`
     *
     * @param email    Адрес электронной почты пользователя.
     * @param password Пароль в открытом виде (передаётся по HTTPS).
     * @return [AuthResponse] с токенами и данными пользователя.
     */
    suspend fun login(email: String, password: String): AuthResponse =
        client.post("$baseUrl/api/auth/login") {
            contentType(ContentType.Application.Json)
            setBody(LoginRequest(email, password))
        }.body()

    /**
     * Регистрирует нового пользователя.
     *
     * `POST /api/auth/register`
     *
     * @param email    Адрес электронной почты.
     * @param password Пароль.
     * @param nickname Отображаемое имя пользователя.
     * @return [AuthResponse] с токенами и данными созданного пользователя.
     */
    suspend fun register(email: String, password: String, nickname: String): AuthResponse =
        client.post("$baseUrl/api/auth/register") {
            contentType(ContentType.Application.Json)
            setBody(RegisterRequest(email, password, nickname))
        }.body()

    /**
     * Обновляет access-токен по refresh-токену.
     *
     * `POST /api/auth/refresh`
     *
     * Этот метод дублирует логику в [HttpClientFactory.create], но может быть
     * вызван явно при необходимости.
     *
     * @param refreshToken Действующий refresh-токен.
     * @return [AuthResponse] с обновлёнными токенами.
     */
    suspend fun refresh(refreshToken: String): AuthResponse =
        client.post("$baseUrl/api/auth/refresh") {
            contentType(ContentType.Application.Json)
            setBody(RefreshRequest(refreshToken))
        }.body()

    /**
     * Инвалидирует refresh-токен на сервере (выход из системы).
     *
     * `POST /api/auth/logout`
     *
     * Вызывается по принципу "best-effort": локальные токены удаляются
     * немедленно в [com.volodin.cauldron.client.data.repository.AuthRepository.logout],
     * а серверный вызов происходит асинхронно.
     *
     * @param refreshToken Refresh-токен для инвалидации.
     */
    suspend fun logout(refreshToken: String) {
        client.post("$baseUrl/api/auth/logout") {
            contentType(ContentType.Application.Json)
            setBody(RefreshRequest(refreshToken))
        }
    }

    @Serializable
    private data class LoginRequest(val email: String, val password: String)

    @Serializable
    private data class RegisterRequest(val email: String, val password: String, val nickname: String)

    @Serializable
    private data class RefreshRequest(val refreshToken: String)
}
