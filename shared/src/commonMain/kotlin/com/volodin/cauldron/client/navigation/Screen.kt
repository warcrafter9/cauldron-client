package com.volodin.cauldron.client.navigation

/**
 * Экраны приложения. Используется как состояние навигации в [Navigator].
 */
sealed class Screen {
    /** Экран входа в систему. */
    data object Login : Screen()

    /** Экран регистрации нового пользователя. */
    data object Register : Screen()

    /** Список чатов текущего пользователя. */
    data object ChatList : Screen()

    /**
     * Экран конкретного чата.
     *
     * @property chatId   Идентификатор открытого чата.
     * @property chatName Отображаемое название чата в заголовке.
     */
    data class Chat(val chatId: String, val chatName: String) : Screen()
}
