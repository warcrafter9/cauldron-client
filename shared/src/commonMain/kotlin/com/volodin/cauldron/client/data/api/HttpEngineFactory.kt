package com.volodin.cauldron.client.data.api

import io.ktor.client.engine.HttpClientEngineFactory

/**
 * Платформозависимый HTTP-движок для Ktor.
 *
 * Реализуется через `expect`/`actual`:
 * - **Desktop / Android** → [OkHttp](https://square.github.io/okhttp/)
 * - **iOS**               → [Darwin (NSURLSession)](https://developer.apple.com/documentation/foundation/nsurlsession)
 *
 * Используется в [HttpClientFactory] при создании всех экземпляров HttpClient.
 */
internal expect val httpEngine: HttpClientEngineFactory<*>
