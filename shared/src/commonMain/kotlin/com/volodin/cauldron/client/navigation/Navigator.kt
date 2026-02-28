package com.volodin.cauldron.client.navigation

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Единая точка навигации в приложении.
 *
 * Хранит историю переходов в виде стека ([backStack]) и экспортирует
 * текущий экран через [currentScreen]. Используется как Koin-синглтон,
 * поэтому все ViewModel-и и экраны работают с одним экземпляром.
 *
 * @param initialScreen Начальный экран при запуске (обычно [Screen.Login] или [Screen.ChatList]).
 */
class Navigator(initialScreen: Screen = Screen.Login) {
    private val _currentScreen = MutableStateFlow<Screen>(initialScreen)

    /** Текущий отображаемый экран. Observe в Composable через [collectAsState]. */
    val currentScreen: StateFlow<Screen> = _currentScreen

    /** Стек предыдущих экранов для навигации назад. */
    private val backStack = ArrayDeque<Screen>()

    /**
     * Переходит на [screen], помещая текущий экран в стек.
     */
    fun navigateTo(screen: Screen) {
        backStack.addLast(_currentScreen.value)
        _currentScreen.value = screen
    }

    /**
     * Возвращается на предыдущий экран из стека.
     *
     * @return `true`, если переход выполнен; `false`, если стек пуст.
     */
    fun navigateBack(): Boolean {
        val previous = backStack.removeLastOrNull() ?: return false
        _currentScreen.value = previous
        return true
    }

    /**
     * Переходит на [screen], полностью очищая стек истории.
     *
     * Используется для переходов, с которых нельзя вернуться назад
     * (например, после выхода из системы → экран входа).
     */
    fun replaceWith(screen: Screen) {
        backStack.clear()
        _currentScreen.value = screen
    }
}
