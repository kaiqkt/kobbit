package com.kaiqkt.kobbit.dsl

import com.kaiqkt.kobbit.core.SagaContext
import com.kaiqkt.kobbit.core.SagaDefinition

/**
 * Builder for a saga. Use via the [saga] top-level function.
 */
class SagaDsl<C : SagaContext> {
    private val compensableSteps = mutableListOf<Pair<String, StepDsl<C>>>()
    private val incompensableSteps = mutableListOf<Pair<String, StepDsl<C>>>()

    /** Adds a compensable step. If it fails after retries, its compensation chain runs in reverse. */
    fun step(name: String = "", block: StepDsl<C>.() -> Unit) {
        compensableSteps += name to StepDsl<C>().apply(block)
    }

    /**
     * Marks the point of no return. Steps defined inside cannot be compensated.
     * Failure here aborts the saga immediately without rollback.
     */
    fun noReturn(block: NoReturnDsl<C>.() -> Unit) {
        incompensableSteps += NoReturnDsl<C>().apply(block).steps
    }

    internal fun build(): SagaDefinition<C> =
        SagaDefinition(SagaGraphBuilder.build(compensableSteps, incompensableSteps))
}

/**
 * Defines a saga as a graph of steps and compensations.
 *
 * ```kotlin
 * val createOrder = saga<OrderContext> {
 *     step("reserve-inventory") {
 *         action { ctx -> ctx.reservationId = inventory.reserve(ctx.items) }
 *         compensate { ctx -> inventory.release(ctx.reservationId!!) }
 *     }
 *     step("charge-payment") {
 *         action { ctx -> ctx.chargeId = payment.charge(ctx.amount) }
 *         compensate { ctx -> payment.refund(ctx.chargeId!!) }
 *         maxRetries = 3
 *     }
 *     noReturn {
 *         step("send-confirmation") {
 *             action { ctx -> email.send(ctx.userId) }
 *         }
 *     }
 * }
 * ```
 */
fun <C : SagaContext> saga(block: SagaDsl<C>.() -> Unit): SagaDefinition<C> =
    SagaDsl<C>().apply(block).build()
