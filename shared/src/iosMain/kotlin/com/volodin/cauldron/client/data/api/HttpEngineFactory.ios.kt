package com.volodin.cauldron.client.data.api

import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.engine.darwin.Darwin

internal actual val httpEngine: HttpClientEngineFactory<*> = Darwin
