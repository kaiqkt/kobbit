package com.kaiqkt.kobbit.dsl

import com.kaiqkt.kobbit.core.SagaContext

/**
 * Builder for incompensable steps — steps past the point of no return.
 * If any step here fails, the saga aborts without triggering compensation.
 */
class NoReturnDsl<C : SagaContext> {
    internal val steps = mutableListOf<Pair<String, StepDsl<C>>>()

    /** Adds an incompensable step. Any [StepDsl.compensate] block defined here is ignored. */
    fun step(name: String = "", block: StepDsl<C>.() -> Unit) {
        steps += name to StepDsl<C>().apply(block)
    }
}
