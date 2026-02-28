package com.volodin.cauldron.client

import android.app.Application
import com.volodin.cauldron.client.di.appModule
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class CauldronApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@CauldronApplication)
            modules(appModule)
        }
    }
}
