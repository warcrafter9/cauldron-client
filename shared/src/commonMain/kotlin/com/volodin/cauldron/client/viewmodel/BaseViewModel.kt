package com.volodin.cauldron.client.viewmodel

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel

/**
 * Базовый класс для всех ViewModel-ей приложения.
 *
 * Предоставляет [scope] — Coroutine Scope на [Dispatchers.Default] с [SupervisorJob].
 * Использование [SupervisorJob] гарантирует, что падение одной дочерней корутины
 * не отменяет остальные.
 *
 * Жизненный цикл управляется вручную: когда экран уничтожается,
 * UI должен вызвать [clear] (обычно в `DisposableEffect`).
 */
abstract class BaseViewModel {

    /**
     * Coroutine Scope ViewModel-и. Все запущенные в нём корутины
     * автоматически отменяются при вызове [clear].
     */
    val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /**
     * Освобождает ресурсы ViewModel-и, отменяя все корутины в [scope].
     *
     * Должен вызываться из `DisposableEffect { onDispose { viewModel.clear() } }`
     * в Composable-функции.
     */
    open fun clear() {
        scope.cancel()
    }
}
