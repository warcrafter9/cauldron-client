package com.volodin.cauldron.client

/**
 * Базовый URL REST-сервера.
 *
 * Значение задаётся в platform-specific реализации:
 * - Desktop / iOS Simulator: `http://localhost:8080`
 * - Android Emulator: `http://10.0.2.2:8080`
 */
expect val BASE_URL: String

/**
 * URL WebSocket-эндпоинта сервера.
 *
 * Значение задаётся в platform-specific реализации:
 * - Desktop / iOS Simulator: `ws://localhost:8080/ws`
 * - Android Emulator: `ws://10.0.2.2:8080/ws`
 */
expect val WS_URL: String
