package com.volodin.cauldron.client.data.store

import com.russhwolf.settings.Settings
import com.russhwolf.settings.set

/**
 * Хранилище JWT-токенов пользователя.
 *
 * Использует [multiplatform-settings](https://github.com/russhwolf/multiplatform-settings)
 * для платформонезависимого персистентного хранения (SharedPreferences на Android,
 * NSUserDefaults на iOS, java.util.prefs на Desktop).
 *
 * Токены хранятся в виде строк по фиксированным ключам.
 */
class TokenStore {
    private val settings: Settings = Settings()

    /**
     * Сохраняет пару токенов (access + refresh) в хранилище.
     *
     * @param access  JWT access-токен для авторизации HTTP-запросов.
     * @param refresh Refresh-токен для обновления access-токена.
     */
    fun saveTokens(access: String, refresh: String) {
        settings[KEY_ACCESS] = access
        settings[KEY_REFRESH] = refresh
    }

    /**
     * Возвращает сохранённый access-токен или `null`, если пользователь не авторизован.
     */
    fun getAccessToken(): String? = settings.getStringOrNull(KEY_ACCESS)

    /**
     * Возвращает сохранённый refresh-токен или `null`, если пользователь не авторизован.
     */
    fun getRefreshToken(): String? = settings.getStringOrNull(KEY_REFRESH)

    /**
     * Удаляет оба токена из хранилища (выход из системы).
     */
    fun clear() {
        settings.remove(KEY_ACCESS)
        settings.remove(KEY_REFRESH)
    }

    private companion object {
        const val KEY_ACCESS = "access_token"
        const val KEY_REFRESH = "refresh_token"
    }
}
