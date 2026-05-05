package com.kaiqkt.kobbit.backend.inmemory

import com.kaiqkt.kobbit.core.Abort
import com.kaiqkt.kobbit.core.Backend
import com.kaiqkt.kobbit.core.Finish
import com.kaiqkt.kobbit.core.Retry
import com.kaiqkt.kobbit.core.SagaContext
import com.kaiqkt.kobbit.core.Schedule
import com.kaiqkt.kobbit.core.Signal
import com.kaiqkt.kobbit.core.Transaction
import kotlinx.coroutines.channels.Channel

/**
 * In-process [Backend] backed by a coroutine [Channel]. Suitable for single-node applications,
 * local development, and testing. Transactions are not persisted — in-flight sagas are lost on restart.
 */
class InMemoryBackend<C : SagaContext> : Backend<C> {
    private val channel = Channel<Transaction<C>>(Channel.UNLIMITED)

    /** Enqueues the transaction for [Schedule] and [Retry] signals. [Abort] and [Finish] are terminal — no re-enqueue. */
    override suspend fun publish(signal: Signal<C>) {
        when (signal) {
            is Schedule, is Retry -> channel.send(signal.transaction)
            is Abort, is Finish -> {}
        }
    }

    /** Processes transactions from the channel until [unsubscribe] closes it. */
    override suspend fun subscribe(deliver: suspend (Transaction<C>) -> Signal<C>) {
        for (transaction in channel) {
            deliver(transaction)
        }
    }

    /** Closes the channel, causing [subscribe] to return. */
    override suspend fun unsubscribe() {
        channel.close()
    }
}
