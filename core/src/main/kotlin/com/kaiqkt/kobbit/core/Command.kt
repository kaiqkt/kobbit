package com.kaiqkt.kobbit.core

/**
 * A single unit of work within a saga step. Implementations receive the shared
 * [context] and may mutate it to pass data to subsequent steps.
 */
fun interface Command<C : SagaContext> {
    suspend fun execute(context: C)
}
