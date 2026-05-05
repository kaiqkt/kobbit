package com.kaiqkt.kobbit.core

import java.time.Instant
import java.util.UUID

/**
 * A running instance of a saga — binds the execution graph to a context and tracks progress.
 *
 * @property id Unique identifier. Auto-generated as UUID unless provided by the caller.
 * @property startedAt Timestamp of when the saga was initiated.
 * @property node The current node in the execution graph.
 * @property context The shared domain state mutated by each step.
 * @property attempt Current retry count for the active node.
 */
data class Transaction<C : SagaContext>(
    val id: String = UUID.randomUUID().toString(),
    val startedAt: Instant = Instant.now(),
    val node: Node<C>,
    val context: C,
    val attempt: Int = 0
) {
    /** Returns a new transaction advanced to [Node.nextOnSuccess], resetting attempt count. */
    fun nextOnSuccess() = node.nextOnSuccess?.let { copy(node = it, attempt = 0) }

    /** Returns a new transaction advanced to [Node.nextOnFailure], resetting attempt count. */
    fun nextOnFailure() = node.nextOnFailure?.let { copy(node = it, attempt = 0) }

    /** Returns `true` when [attempt] has reached [Node.maxRetries]. */
    fun exceedMaxRetries() = attempt >= node.maxRetries

    /** Returns a copy with [attempt] incremented by one. */
    fun incrementAttempt() = copy(attempt = attempt + 1)
}
