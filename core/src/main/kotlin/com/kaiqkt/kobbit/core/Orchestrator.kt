package com.kaiqkt.kobbit.core

import java.io.Closeable
import java.util.UUID

/**
 * Drives saga execution by processing transactions and routing signals.
 *
 * @param backend Transport layer used to publish and receive transactions.
 * @param onFinish Called when a saga completes all steps successfully.
 * @param onAbort Called when a saga terminates with failure after exhausting retries and compensation.
 */
class Orchestrator<C : SagaContext>(
    private val backend: Backend<C>,
    private val onFinish: (suspend (C) -> Unit)? = null,
    private val onAbort: (suspend (C, Throwable?) -> Unit)? = null
) : Closeable {

    /**
     * Creates the initial [Transaction] for [saga] and enqueues it for processing.
     *
     * @param id Optional saga identifier. Defaults to a new UUID. Pass the caller's trace ID
     * to correlate the saga with an external request.
     */
    suspend fun start(saga: SagaDefinition<C>, context: C, id: String = UUID.randomUUID().toString()) {
        val transaction = Transaction(id = id, node = saga.entryNode, context = context)
        backend.publish(Schedule(transaction))
    }

    /**
     * Subscribes to the [backend] and processes incoming transactions until [close] is called.
     * Each transaction is executed and its resulting [Signal] is published back.
     */
    suspend fun listen() {
        backend.subscribe { transaction ->
            val signal = execute(transaction)
            backend.publish(signal)
            signal
        }
    }

    private suspend fun execute(transaction: Transaction<C>): Signal<C> {
        return try {
            transaction.node.command.execute(transaction.context)
            val next = transaction.nextOnSuccess()
            if (next != null) {
                Schedule(next)
            } else {
                onFinish?.invoke(transaction.context)
                Finish(transaction)
            }
        } catch (e: Throwable) {
            if (!transaction.exceedMaxRetries()) {
                Retry(transaction.incrementAttempt(), e)
            } else {
                val next = transaction.nextOnFailure()
                if (next != null) {
                    Schedule(next)
                } else {
                    onAbort?.invoke(transaction.context, e)
                    Abort(transaction, e)
                }
            }
        }
    }

    /** Stops processing transactions. */
    override fun close() {
        backend.unsubscribe()
    }
}
