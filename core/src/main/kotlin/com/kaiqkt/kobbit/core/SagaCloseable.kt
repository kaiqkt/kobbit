package com.kaiqkt.kobbit.core

/**
 * Lifecycle contract for saga components that hold resources.
 * Prefer [use] over manual [close] calls.
 */
interface SagaCloseable {
    suspend fun close()
}

/**
 * Executes [block] and guarantees [close] is called afterwards, even on exception.
 */
suspend fun <T : SagaCloseable> T.use(block: suspend (T) -> Unit) {
    try {
        block(this)
    } finally {
        close()
    }
}
