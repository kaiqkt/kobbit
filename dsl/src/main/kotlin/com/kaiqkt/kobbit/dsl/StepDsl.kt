package com.kaiqkt.kobbit.dsl

import com.kaiqkt.kobbit.core.Command
import com.kaiqkt.kobbit.core.SagaContext

/**
 * Builder for a single saga step. Used inside the `saga { step { } }` DSL.
 *
 * @property maxRetries Maximum retry attempts before routing to compensation. Defaults to unlimited.
 */
class StepDsl<C : SagaContext> {
    internal lateinit var action: Command<C>
    internal var compensation: Command<C>? = null
    var maxRetries: Int = Int.MAX_VALUE

    /** Defines the forward action for this step. Required. */
    fun action(block: suspend (C) -> Unit) {
        action = Command(block)
    }

    /**
     * Defines the compensation (rollback) for this step.
     * Invoked when a later step fails after this one has already succeeded.
     */
    fun compensate(block: suspend (C) -> Unit) {
        compensation = Command(block)
    }
}
