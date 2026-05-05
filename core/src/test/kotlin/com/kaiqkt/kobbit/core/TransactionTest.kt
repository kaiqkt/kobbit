package com.kaiqkt.kobbit.core

import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class TransactionTest {

    private val command = mockk<Command<TestContext>>(relaxed = true)

    @Test
    fun `nextOnSuccess returns transaction with next node when exists`() {
        val next = Node(name = "next", command = command)
        val node = Node(name = "current", command = command, nextOnSuccess = next)
        val transaction = Transaction(node = node, context = TestContext())

        val result = transaction.nextOnSuccess()

        assertNotNull(result)
        assertEquals(next, result?.node)
        assertEquals(0, result?.attempt)
    }

    @Test
    fun `nextOnSuccess returns null when no next node`() {
        val node = Node(name = "current", command = command)
        val transaction = Transaction(node = node, context = TestContext())

        assertNull(transaction.nextOnSuccess())
    }

    @Test
    fun `nextOnFailure returns transaction with failure node when exists`() {
        val compensation = Node(name = "compensation", command = command)
        val node = Node(name = "current", command = command, nextOnFailure = compensation)
        val transaction = Transaction(node = node, context = TestContext())

        val result = transaction.nextOnFailure()

        assertNotNull(result)
        assertEquals(compensation, result?.node)
        assertEquals(0, result?.attempt)
    }

    @Test
    fun `nextOnFailure returns null when no failure node`() {
        val node = Node(name = "current", command = command)
        val transaction = Transaction(node = node, context = TestContext())

        assertNull(transaction.nextOnFailure())
    }

    @Test
    fun `exceedMaxRetries returns true when attempt equals maxRetries`() {
        val node = Node(name = "current", command = command, maxRetries = 3)
        val transaction = Transaction(node = node, context = TestContext(), attempt = 3)

        assert(transaction.exceedMaxRetries())
    }

    @Test
    fun `exceedMaxRetries returns false when attempt is below maxRetries`() {
        val node = Node(name = "current", command = command, maxRetries = 3)
        val transaction = Transaction(node = node, context = TestContext(), attempt = 2)

        assert(!transaction.exceedMaxRetries())
    }

    @Test
    fun `incrementAttempt returns transaction with attempt incremented`() {
        val node = Node(name = "current", command = command)
        val transaction = Transaction(node = node, context = TestContext(), attempt = 1)

        assertEquals(2, transaction.incrementAttempt().attempt)
    }

    class TestContext : SagaContext()
}
