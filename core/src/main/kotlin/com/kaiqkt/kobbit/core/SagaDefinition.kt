package com.kaiqkt.kobbit.core

/**
 * A compiled saga graph, ready to be executed by an [Orchestrator].
 * Built via the `saga { }` DSL or [SagaGraphBuilder] directly.
 *
 * @property entryNode The first node to execute when the saga starts.
 */
data class SagaDefinition<C : SagaContext>(
    val entryNode: Node<C>
)
