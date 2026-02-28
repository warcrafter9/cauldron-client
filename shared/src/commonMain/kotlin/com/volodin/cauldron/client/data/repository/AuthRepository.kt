package com.volodin.cauldron.client.data.repository

import com.volodin.cauldron.client.data.api.AuthApi
import com.volodin.cauldron.client.data.model.UserDto
import com.volodin.cauldron.client.data.store.TokenStore

/**
 * Репозиторий аутентификации.
 *
 * Координирует работу [AuthApi] и [TokenStore]: после успешного входа/регистрации
 * сохраняет токены в хранилище. При выходе — немедленно очищает локальные токены
 * и сохраняет refresh-токен для отложенного вызова серверного logout.
 *
 */
//  * @param authApi    REST-клиент для эндпоинтов `/api/auth/*`.
// * @param tokenStore Локальное хранилище JWT-токенов.
class AuthRepository(
    private val authApi: AuthApi,
    private val tokenStore: TokenStore
) {
    /**
     * Выполняет вход по email и паролю.
     *
     * При успехе сохраняет токены в [tokenStore] и возвращает профиль пользователя.
     *
     * @param email    Адрес электронной почты.
     * @param password Пароль.
     * @return [UserDto] вошедшего пользователя.
     * @throws Exception при сетевой ошибке или неверных учётных данных.
     */
    suspend fun login(email: String, password: String): UserDto {
        val response = authApi.login(email, password)
        tokenStore.saveTokens(response.accessToken, response.refreshToken)
        return response.user
    }

    /**
     * Регистрирует нового пользователя и сразу авторизует его.
     *
     * При успехе сохраняет токены в [tokenStore] и возвращает профиль нового пользователя.
     *
     * @param email    Адрес электронной почты.
     * @param password Пароль.
     * @param nickname Отображаемое имя.
     * @return [UserDto] созданного пользователя.
     * @throws Exception при сетевой ошибке или конфликте данных.
     */
    suspend fun register(email: String, password: String, nickname: String): UserDto {
        val response = authApi.register(email, password, nickname)
        tokenStore.saveTokens(response.accessToken, response.refreshToken)
        return response.user
    }

    /**
     * Выполняет локальный выход из системы.
     *
     * Токены немедленно удаляются из [TokenStore], а refresh-токен сохраняется
     * в [_pendingLogoutToken] для последующего асинхронного вызова серверного logout
     * (best-effort: результат не гарантируется).
     */
    fun logout() {
        val refresh = tokenStore.getRefreshToken()
        tokenStore.clear()
        // Best-effort server logout (fire-and-forget via caller)
        _pendingLogoutToken = refresh
    }

    /**
     * Возвращает отложенный refresh-токен для серверного logout и сбрасывает его.
     *
     * Вызывается один раз после [logout], чтобы инвалидировать сессию на сервере.
     * После вызова возвращает `null`.
     */
    fun getPendingLogoutToken(): String? = _pendingLogoutToken?.also { _pendingLogoutToken = null }

    /**
     * Проверяет, авторизован ли пользователь (наличие access-токена в хранилище).
     */
    fun isLoggedIn(): Boolean = tokenStore.getAccessToken() != null

    /** Refresh-токен, ожидающий отправки на сервер для инвалидации. */
    private var _pendingLogoutToken: String? = null
}
