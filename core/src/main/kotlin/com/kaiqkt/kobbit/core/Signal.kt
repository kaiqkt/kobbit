package com.kaiqkt.kobbit.core

/**
 * Outcome produced by the [Orchestrator] after processing a [Transaction].
 * The [Backend] uses this to decide what to do next with the transaction.
 */
sealed class Signal<C : SagaContext> {
    abstract val transaction: Transaction<C>
}

/** The transaction should be enqueued and processed. Used for both initial scheduling and compensation routing. */
data class Schedule<C : SagaContext>(override val transaction: Transaction<C>) : Signal<C>()

/** The step failed and should be retried. The backend must re-deliver the transaction. */
data class Retry<C : SagaContext>(override val transaction: Transaction<C>, val cause: Throwable? = null) : Signal<C>()

/** The saga terminated with a failure after exhausting retries and compensation. */
data class Abort<C : SagaContext>(override val transaction: Transaction<C>, val cause: Throwable? = null) : Signal<C>()

/** The saga completed all steps successfully. */
data class Finish<C : SagaContext>(override val transaction: Transaction<C>) : Signal<C>()
