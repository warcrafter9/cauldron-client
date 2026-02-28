package com.volodin.cauldron.client

import androidx.compose.ui.window.ComposeUIViewController
import com.volodin.cauldron.client.di.appModule
import com.volodin.cauldron.client.ui.App
import org.koin.core.context.startKoin
import platform.UIKit.UIViewController

fun MainViewController(): UIViewController {
    startKoin {
        modules(appModule)
    }
    return ComposeUIViewController {
        App()
    }
}
