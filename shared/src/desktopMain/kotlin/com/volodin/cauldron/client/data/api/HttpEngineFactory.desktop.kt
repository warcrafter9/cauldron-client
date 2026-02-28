package com.volodin.cauldron.client.data.api

import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.engine.okhttp.OkHttp

internal actual val httpEngine: HttpClientEngineFactory<*> = OkHttp
