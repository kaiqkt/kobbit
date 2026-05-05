package com.kaiqkt.kobbit.core

/**
 * Transport abstraction for the saga engine. Implementations decide how transactions
 * are queued and delivered — in-memory, JMS, Kafka, etc.
 */
interface Backend<C : SagaContext> {
    /**
     * Publishes a [signal] produced after processing a transaction.
     * Only [Schedule] and [Retry] signals are expected to re-enqueue the transaction.
     */
    suspend fun publish(signal: Signal<C>)

    /**
     * Registers a [deliver] handler invoked for each incoming transaction.
     * Suspends until [unsubscribe] is called.
     */
    suspend fun subscribe(deliver: suspend (Transaction<C>) -> Signal<C>)

    /** Stops delivering transactions to the registered handler. */
    suspend fun unsubscribe()
}
