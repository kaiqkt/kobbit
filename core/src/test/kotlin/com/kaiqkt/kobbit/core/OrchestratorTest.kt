package com.kaiqkt.kobbit.core

import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Test

class OrchestratorTest {

    private val backend = mockk<Backend<TestContext>>(relaxed = true)
    private val onFinish = mockk<suspend (TestContext) -> Unit>(relaxed = true)
    private val onAbort = mockk<suspend (TestContext, Throwable?) -> Unit>(relaxed = true)
    private val orchestrator = Orchestrator(backend, onFinish, onAbort)

    @Test
    fun `start publishes Schedule to backend`() = runTest {
        val saga = sagaWithSingleSuccessStep()

        orchestrator.start(saga, TestContext())

        coVerify(exactly = 1) { backend.publish(any<Schedule<TestContext>>()) }
    }

    @Test
    fun `listen subscribes to backend`() = runTest {
        orchestrator.listen()

        coVerify(exactly = 1) { backend.subscribe(any()) }
    }

    @Test
    fun `close unsubscribes from backend`() = runTest {
        orchestrator.close()

        coVerify(exactly = 1) { backend.unsubscribe() }
    }

    @Test
    fun `execute success with next node returns Schedule`() = runTest {
        val dummyBackend = DummyBackend<TestContext>()
        val orc = Orchestrator(dummyBackend)
        val next = Node(name = "next", command = Command<TestContext> { })
        val node = Node(name = "current", command = { }, nextOnSuccess = next)
        val transaction = Transaction(node = node, context = TestContext())

        val result = dummyBackend.deliver(transaction, orc)

        assertInstanceOf(Schedule::class.java, result)
    }

    @Test
    fun `execute success without next node calls onFinish and returns Finish`() = runTest {
        val dummyBackend = DummyBackend<TestContext>()
        val orc = Orchestrator(dummyBackend, onFinish = onFinish)
        val node = Node(name = "current", command = Command<TestContext> { })
        val transaction = Transaction(node = node, context = TestContext())

        val result = dummyBackend.deliver(transaction, orc)

        assertInstanceOf(Finish::class.java, result)
        coVerify(exactly = 1) { onFinish(any()) }
    }

    @Test
    fun `execute failure below maxRetries returns Retry`() = runTest {
        val dummyBackend = DummyBackend<TestContext>()
        val orc = Orchestrator(dummyBackend)
        val node = Node(name = "current", command = Command<TestContext> { throw RuntimeException("fail") }, maxRetries = 3)
        val transaction = Transaction(node = node, context = TestContext(), attempt = 0)

        val result = dummyBackend.deliver(transaction, orc)

        assertInstanceOf(Retry::class.java, result)
    }

    @Test
    fun `execute failure exceeding maxRetries with nextOnFailure returns Schedule`() = runTest {
        val dummyBackend = DummyBackend<TestContext>()
        val orc = Orchestrator(dummyBackend)
        val compensation = Node(name = "compensation", command = Command<TestContext> { })
        val node = Node(name = "current", command = { throw RuntimeException("fail") }, nextOnFailure = compensation, maxRetries = 1)
        val transaction = Transaction(node = node, context = TestContext(), attempt = 1)

        val result = dummyBackend.deliver(transaction, orc)

        assertInstanceOf(Schedule::class.java, result)
    }

    @Test
    fun `execute failure exceeding maxRetries without nextOnFailure calls onAbort and returns Abort`() = runTest {
        val dummyBackend = DummyBackend<TestContext>()
        val orc = Orchestrator(dummyBackend, onAbort = onAbort)
        val node = Node(name = "current", command = Command<TestContext> { throw RuntimeException("fail") }, maxRetries = 1)
        val transaction = Transaction(node = node, context = TestContext(), attempt = 1)

        val result = dummyBackend.deliver(transaction, orc)

        assertInstanceOf(Abort::class.java, result)
        coVerify(exactly = 1) { onAbort(any(), any()) }
    }

    private fun sagaWithSingleSuccessStep(): SagaDefinition<TestContext> {
        val node = Node(name = "step", command = Command<TestContext> { })
        return SagaDefinition(entryNode = node)
    }

    class TestContext : SagaContext()

    class DummyBackend<C : SagaContext> : Backend<C> {
        private lateinit var subscriber: suspend (Transaction<C>) -> Signal<C>

        override suspend fun publish(signal: Signal<C>) {}

        override suspend fun subscribe(deliver: suspend (Transaction<C>) -> Signal<C>) {
            subscriber = deliver
        }

        override suspend fun unsubscribe() {}

        suspend fun deliver(transaction: Transaction<C>, orchestrator: Orchestrator<C>): Signal<C> {
            orchestrator.listen()
            return subscriber(transaction)
        }
    }
}
