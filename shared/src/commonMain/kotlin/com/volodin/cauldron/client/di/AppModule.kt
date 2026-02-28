package com.volodin.cauldron.client.di

import com.volodin.cauldron.client.BASE_URL
import com.volodin.cauldron.client.WS_URL
import com.volodin.cauldron.client.data.api.AuthApi
import com.volodin.cauldron.client.data.api.ChatApi
import com.volodin.cauldron.client.data.api.HttpClientFactory
import com.volodin.cauldron.client.data.api.UserApi
import com.volodin.cauldron.client.data.repository.AuthRepository
import com.volodin.cauldron.client.data.repository.ChatRepository
import com.volodin.cauldron.client.data.store.TokenStore
import com.volodin.cauldron.client.data.ws.WsClient
import com.volodin.cauldron.client.navigation.Navigator
import com.volodin.cauldron.client.navigation.Screen
import com.volodin.cauldron.client.viewmodel.AuthViewModel
import com.volodin.cauldron.client.viewmodel.ChatListViewModel
import com.volodin.cauldron.client.viewmodel.ChatViewModel
import io.ktor.client.HttpClient
import org.koin.core.qualifier.named
import org.koin.dsl.module

/** Квалификатор для анонимного HTTP-клиента (без Bearer-токена). */
private val AUTH_CLIENT = named("auth_client")

/** Квалификатор для HTTP-клиента с поддержкой WebSocket. */
private val WS_CLIENT = named("ws_client")

/**
 * Koin DI-модуль приложения.
 *
 * Регистрирует все зависимости как синглтоны (`single`) или фабрики (`factory`).
 *
 * ### Схема зависимостей
 * ```
 * TokenStore
 *   └── HttpClient (аутентифицированный)  → ChatApi, UserApi
 *   └── HttpClient(AUTH_CLIENT) (анонимный) → AuthApi
 *   └── HttpClient(WS_CLIENT) (WebSocket)   → WsClient
 *
 * AuthApi + TokenStore → AuthRepository
 * ChatApi + UserApi + WsClient → ChatRepository
 *
 * Navigator (начальный экран зависит от токена в TokenStore)
 *
 * AuthViewModel     → factory (новый экземпляр на каждый вызов koinInject)
 * ChatListViewModel → factory
 * ChatViewModel     → factory (параметр: chatId)
 * ```
 */
val appModule = module {
    // Хранилище токенов
    single { TokenStore() }

    // Аутентифицированный HTTP-клиент (для ChatApi, UserApi)
    single<HttpClient> { HttpClientFactory.create(get(), BASE_URL) }

    // Анонимный HTTP-клиент (для AuthApi — не добавляет Authorization-заголовок)
    single<HttpClient>(AUTH_CLIENT) { HttpClientFactory.createAnonymous() }

    // HTTP-клиент только с поддержкой WebSocket
    single<HttpClient>(WS_CLIENT) { HttpClientFactory.createWs() }

    // API-клиенты
    single { AuthApi(get(AUTH_CLIENT), BASE_URL) }
    single { ChatApi(get(), BASE_URL) }
    single { UserApi(get(), BASE_URL) }

    // WebSocket-клиент
    single { WsClient(get(WS_CLIENT), get(), WS_URL) }

    // Навигатор — начальный экран зависит от наличия сохранённого токена
    single {
        val tokenStore = get<TokenStore>()
        val initialScreen: Screen = if (tokenStore.getAccessToken() != null) {
            Screen.ChatList
        } else {
            Screen.Login
        }
        Navigator(initialScreen)
    }

    // Репозитории
    single { AuthRepository(get(), get()) }
    single { ChatRepository(get(), get(), get()) }

    // ViewModel-и создаются как factory, чтобы у каждого экрана был свой экземпляр
    factory { AuthViewModel(get(), get()) }
    factory { ChatListViewModel(get(), get(), get()) }
    factory { (chatId: String) -> ChatViewModel(get(), get(), chatId) }
}
