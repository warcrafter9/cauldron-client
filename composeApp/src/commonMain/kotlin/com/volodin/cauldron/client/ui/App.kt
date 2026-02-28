package com.volodin.cauldron.client.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.volodin.cauldron.client.navigation.Navigator
import com.volodin.cauldron.client.navigation.Screen
import com.volodin.cauldron.client.ui.screen.auth.LoginScreen
import com.volodin.cauldron.client.ui.screen.auth.RegisterScreen
import com.volodin.cauldron.client.ui.screen.chat.ChatScreen
import com.volodin.cauldron.client.ui.screen.chatlist.ChatListScreen
import com.volodin.cauldron.client.ui.theme.CauldronTheme
import org.koin.compose.koinInject

@Composable
fun App() {
    val navigator: Navigator = koinInject()
    val screen by navigator.currentScreen.collectAsState()

    CauldronTheme {
        when (val s = screen) {
            is Screen.Login -> LoginScreen()
            is Screen.Register -> RegisterScreen()
            is Screen.ChatList -> ChatListScreen()
            is Screen.Chat -> ChatScreen(chatId = s.chatId, chatName = s.chatName)
        }
    }
}
