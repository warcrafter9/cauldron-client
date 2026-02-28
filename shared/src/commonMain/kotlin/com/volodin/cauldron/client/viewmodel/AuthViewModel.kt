package com.volodin.cauldron.client.viewmodel

import com.volodin.cauldron.client.data.repository.AuthRepository
import com.volodin.cauldron.client.navigation.Navigator
import com.volodin.cauldron.client.navigation.Screen
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * Состояние UI экранов входа и регистрации.
 */
sealed class AuthUiState {
    /** Начальное состояние — форма пустая, ошибок нет. */
    data object Idle : AuthUiState()

    /** Выполняется сетевой запрос — показывается индикатор загрузки. */
    data object Loading : AuthUiState()

    /**
     * Произошла ошибка.
     *
     * @property message Текст ошибки для отображения пользователю.
     */
    data class Error(val message: String) : AuthUiState()
}

/**
 * ViewModel для экранов [LoginScreen][com.volodin.cauldron.client.ui.screen.auth.LoginScreen]
 * и [RegisterScreen][com.volodin.cauldron.client.ui.screen.auth.RegisterScreen].
 *
 * Управляет состоянием формы через [uiState] и делегирует бизнес-логику [AuthRepository].
 * После успешного входа/регистрации переключает навигацию на [Screen.ChatList].
 *
 * @param authRepository Репозиторий аутентификации.
 * @param navigator      Навигатор для смены экрана.
 */
class AuthViewModel(
    private val authRepository: AuthRepository,
    private val navigator: Navigator
) : BaseViewModel() {

    private val _uiState = MutableStateFlow<AuthUiState>(AuthUiState.Idle)

    /** Текущее состояние UI. Observe в Composable через [collectAsState]. */
    val uiState: StateFlow<AuthUiState> = _uiState

    /**
     * Выполняет вход по email и паролю.
     *
     * Переводит UI в [AuthUiState.Loading], при успехе — переходит на [Screen.ChatList],
     * при ошибке — устанавливает [AuthUiState.Error].
     *
     * @param email    Email (пробелы обрезаются).
     * @param password Пароль.
     */
    fun login(email: String, password: String) {
        scope.launch {
            _uiState.value = AuthUiState.Loading
            try {
                authRepository.login(email.trim(), password)
                navigator.replaceWith(Screen.ChatList)
            } catch (e: Exception) {
                _uiState.value = AuthUiState.Error(e.message ?: "Ошибка входа")
            }
        }
    }

    /**
     * Регистрирует нового пользователя.
     *
     * Переводит UI в [AuthUiState.Loading], при успехе — переходит на [Screen.ChatList],
     * при ошибке — устанавливает [AuthUiState.Error].
     *
     * @param email    Email (пробелы обрезаются).
     * @param password Пароль.
     * @param nickname Никнейм (пробелы обрезаются).
     */
    fun register(email: String, password: String, nickname: String) {
        scope.launch {
            _uiState.value = AuthUiState.Loading
            try {
                authRepository.register(email.trim(), password, nickname.trim())
                navigator.replaceWith(Screen.ChatList)
            } catch (e: Exception) {
                _uiState.value = AuthUiState.Error(e.message ?: "Ошибка регистрации")
            }
        }
    }

    /**
     * Сбрасывает ошибку, возвращая UI в состояние [AuthUiState.Idle].
     *
     * Вызывается при изменении текста в полях ввода.
     */
    fun clearError() {
        _uiState.value = AuthUiState.Idle
    }

    /** Переходит на экран регистрации. */
    fun navigateToRegister() = navigator.navigateTo(Screen.Register)

    /** Возвращается на экран входа (pop backstack). */
    fun navigateToLogin() = navigator.navigateBack()
}
