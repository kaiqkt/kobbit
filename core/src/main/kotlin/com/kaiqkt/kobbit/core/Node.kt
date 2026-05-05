package com.kaiqkt.kobbit.core

/**
 * A node in the saga execution graph.
 *
 * @property name Identifier for logging and debugging.
 * @property command The work to execute at this step.
 * @property nextOnSuccess Next node to execute when this step succeeds.
 * @property nextOnFailure Next node to execute when retries are exhausted — typically the head of the compensation chain.
 * @property maxRetries Maximum number of retry attempts before routing to [nextOnFailure]. Defaults to unlimited.
 */
data class Node<C : SagaContext>(
    val name: String,
    val command: Command<C>,
    val nextOnSuccess: Node<C>? = null,
    val nextOnFailure: Node<C>? = null,
    val maxRetries: Int = Int.MAX_VALUE
)
