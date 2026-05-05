package com.kaiqkt.kobbit.backend.inmemory

import com.kaiqkt.kobbit.core.Abort
import com.kaiqkt.kobbit.core.Command
import com.kaiqkt.kobbit.core.Finish
import com.kaiqkt.kobbit.core.Node
import com.kaiqkt.kobbit.core.Retry
import com.kaiqkt.kobbit.core.SagaContext
import com.kaiqkt.kobbit.core.Schedule
import com.kaiqkt.kobbit.core.Transaction
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class InMemoryBackendTest {

    @Test
    fun `Schedule published enqueues transaction for subscriber`() = runTest {
        val backend = InMemoryBackend<TestContext>()
        val transaction = testTransaction()
        val received = mutableListOf<Transaction<TestContext>>()

        backend.publish(Schedule(transaction))
        backend.unsubscribe()

        backend.subscribe { tx ->
            received.add(tx)
            Finish(tx)
        }

        assertEquals(1, received.size)
        assertEquals(transaction, received.first())
    }

    @Test
    fun `Retry published enqueues transaction for subscriber`() = runTest {
        val backend = InMemoryBackend<TestContext>()
        val transaction = testTransaction()
        val received = mutableListOf<Transaction<TestContext>>()

        backend.publish(Retry(transaction))
        backend.unsubscribe()

        backend.subscribe { tx ->
            received.add(tx)
            Finish(tx)
        }

        assertEquals(1, received.size)
    }

    @Test
    fun `Finish published does not enqueue transaction`() = runTest {
        val backend = InMemoryBackend<TestContext>()
        val transaction = testTransaction()
        val received = mutableListOf<Transaction<TestContext>>()

        backend.publish(Finish(transaction))
        backend.unsubscribe()

        backend.subscribe { tx ->
            received.add(tx)
            Finish(tx)
        }

        assertEquals(0, received.size)
    }

    @Test
    fun `Abort published does not enqueue transaction`() = runTest {
        val backend = InMemoryBackend<TestContext>()
        val transaction = testTransaction()
        val received = mutableListOf<Transaction<TestContext>>()

        backend.publish(Abort(transaction))
        backend.unsubscribe()

        backend.subscribe { tx ->
            received.add(tx)
            Finish(tx)
        }

        assertEquals(0, received.size)
    }

    private fun testTransaction() = Transaction(
        node = Node(name = "test", command = Command<TestContext> { }),
        context = TestContext()
    )

    class TestContext : SagaContext()
}
