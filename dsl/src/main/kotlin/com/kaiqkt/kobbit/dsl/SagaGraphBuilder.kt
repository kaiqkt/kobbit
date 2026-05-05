package com.kaiqkt.kobbit.dsl

import com.kaiqkt.kobbit.core.Node
import com.kaiqkt.kobbit.core.SagaContext

internal object SagaGraphBuilder {

    fun <C : SagaContext> build(
        compensable: List<Pair<String, StepDsl<C>>>,
        incompensable: List<Pair<String, StepDsl<C>>>
    ): Node<C> {
        require(compensable.isNotEmpty() || incompensable.isNotEmpty()) {
            "Saga must have at least one step"
        }
        val compensationChain = buildCompensationChain(compensable)
        val incompensableChain = buildIncompensableChain(incompensable)
        return buildActionChain(compensable, compensationChain, incompensableChain)
            ?: incompensableChain
            ?: error("Saga must have at least one step")
    }

    private fun <C : SagaContext> buildIncompensableChain(
        steps: List<Pair<String, StepDsl<C>>>
    ): Node<C>? = steps.foldRight(null) { (name, step), next ->
        Node(name = name, command = step.action, nextOnSuccess = next, maxRetries = step.maxRetries)
    }

    private fun <C : SagaContext> buildCompensationChain(
        compensable: List<Pair<String, StepDsl<C>>>
    ): List<Node<C>?> = compensable.scan(null as Node<C>?) { last, (name, step) ->
        step.compensation?.let { comp ->
            Node(name = "$name-compensation", command = comp, nextOnSuccess = last)
        }
    }

    private fun <C : SagaContext> buildActionChain(
        compensable: List<Pair<String, StepDsl<C>>>,
        compensationChain: List<Node<C>?>,
        incompensableEntry: Node<C>?
    ): Node<C>? = compensable.foldRightIndexed(incompensableEntry) { i, (name, step), next ->
        Node(
            name = name,
            command = step.action,
            nextOnSuccess = next,
            nextOnFailure = compensationChain.take(i + 1).filterNotNull().lastOrNull(),
            maxRetries = step.maxRetries
        )
    }
}
