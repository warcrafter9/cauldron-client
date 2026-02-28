package com.volodin.cauldron.client.data.api

import com.volodin.cauldron.client.data.model.AuthResponse
import com.volodin.cauldron.client.data.store.TokenStore
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.auth.Auth
import io.ktor.client.plugins.auth.providers.BearerTokens
import io.ktor.client.plugins.auth.providers.bearer
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logger
import io.ktor.client.plugins.logging.Logging
import io.ktor.client.plugins.logging.SIMPLE
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

/**
 * Фабрика Ktor [HttpClient] для различных сценариев использования.
 *
 * Предоставляет три варианта клиента:
 * - [create] — аутентифицированный клиент с автоматическим обновлением Bearer-токена.
 * - [createAnonymous] — анонимный клиент без авторизации (для `/auth/login`, `/auth/register`).
 * - [createWs] — клиент с поддержкой WebSocket (без HTTP-плагинов).
 */
object HttpClientFactory {

    /**
     * Создаёт HTTP-клиент с Bearer-аутентификацией и автоматическим обновлением токена.
     *
     * Поведение плагина [Auth]:
     * 1. При каждом запросе загружает токены из [tokenStore] и добавляет заголовок
     *    `Authorization: Bearer <accessToken>`.
     * 2. Если сервер вернул 401, автоматически вызывает `POST /api/auth/refresh`,
     *    сохраняет новые токены в [tokenStore] и повторяет исходный запрос.
     * 3. Если обновление токена завершилось ошибкой — очищает хранилище
     *    (пользователь должен войти повторно).
     *
     * @param tokenStore Хранилище access/refresh-токенов.
     * @param baseUrl    Базовый URL сервера (например, `http://localhost:8080`).
     */
    fun create(tokenStore: TokenStore, baseUrl: String): HttpClient =
        HttpClient(httpEngine) {
            install(ContentNegotiation) {
                json(Json {
                    ignoreUnknownKeys = true
                    isLenient = true
                })
            }

            install(Logging) {
                logger = Logger.SIMPLE
                level = LogLevel.BODY
            }

            install(Auth) {
                bearer {
                    loadTokens {
                        val access = tokenStore.getAccessToken() ?: return@loadTokens null
                        val refresh = tokenStore.getRefreshToken() ?: return@loadTokens null
                        BearerTokens(access, refresh)
                    }
                    refreshTokens {
                        try {
                            val response = client.post("$baseUrl/api/auth/refresh") {
                                markAsRefreshTokenRequest()
                                contentType(ContentType.Application.Json)
                                setBody(mapOf("refreshToken" to oldTokens?.refreshToken))
                            }
                            val new = response.body<AuthResponse>()
                            tokenStore.saveTokens(new.accessToken, new.refreshToken)
                            BearerTokens(new.accessToken, new.refreshToken)
                        } catch (e: Exception) {
                            // Не удалось обновить токен — сбрасываем сессию
                            tokenStore.clear()
                            null
                        }
                    }
                }
            }
        }

    /**
     * Создаёт анонимный HTTP-клиент без плагина авторизации.
     *
     * Используется для эндпоинтов `/api/auth/login` и `/api/auth/register`,
     * которые не требуют токена.
     */
    fun createAnonymous(): HttpClient =
        HttpClient(httpEngine) {
            install(ContentNegotiation) {
                json(Json {
                    ignoreUnknownKeys = true
                    isLenient = true
                })
            }

            install(Logging) {
                logger = Logger.SIMPLE
                level = LogLevel.BODY
            }
        }

    /**
     * Создаёт минималистичный HTTP-клиент только с поддержкой WebSocket.
     *
     * Используется исключительно в [com.volodin.cauldron.client.data.ws.WsClient].
     * Не включает ContentNegotiation и Auth, так как WebSocket-соединение
     * аутентифицируется через JSON-сообщение типа `{"type":"auth","token":"..."}`.
     */
    fun createWs(): HttpClient =
        HttpClient(httpEngine) {
            install(io.ktor.client.plugins.websocket.WebSockets)
        }
}
