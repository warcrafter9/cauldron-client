package com.volodin.cauldron.client

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.volodin.cauldron.client.di.appModule
import com.volodin.cauldron.client.ui.App
import org.koin.core.context.startKoin

fun main() = application {
    startKoin {
        modules(appModule)
    }

    val windowState = rememberWindowState(size = DpSize(900.dp, 700.dp))

    Window(
        onCloseRequest = ::exitApplication,
        title = "Cauldron",
        state = windowState
    ) {
        App()
    }
}
