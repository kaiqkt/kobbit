package com.kaiqkt.kobbit.dsl

import com.kaiqkt.kobbit.core.SagaContext
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SagaGraphBuilderTest {

    @Test
    fun `single compensable step has no nextOnSuccess and no nextOnFailure`() {
        val saga = saga<TestContext> {
            step("a") { action { } }
        }

        assertNull(saga.entryNode.nextOnSuccess)
        assertNull(saga.entryNode.nextOnFailure)
    }

    @Test
    fun `two compensable steps link nextOnSuccess correctly`() {
        val saga = saga<TestContext> {
            step("a") { action { } }
            step("b") { action { } }
        }

        assertEquals("b", saga.entryNode.nextOnSuccess?.name)
        assertNull(saga.entryNode.nextOnSuccess?.nextOnSuccess)
    }

    @Test
    fun `first step has no nextOnFailure when no compensation defined`() {
        val saga = saga<TestContext> {
            step("a") { action { } }
            step("b") { action { } }
        }

        assertNull(saga.entryNode.nextOnFailure)
    }

    @Test
    fun `second step nextOnFailure points to first compensation`() {
        val saga = saga<TestContext> {
            step("a") {
                action { }
                compensate { }
            }
            step("b") {
                action { }
                compensate { }
            }
        }

        assertNotNull(saga.entryNode.nextOnSuccess?.nextOnFailure)
        assertEquals("a-compensation", saga.entryNode.nextOnSuccess?.nextOnFailure?.name)
    }

    @Test
    fun `third step nextOnFailure points to second then first compensation`() {
        val saga = saga<TestContext> {
            step("a") { action { }; compensate { } }
            step("b") { action { }; compensate { } }
            step("c") { action { }; compensate { } }
        }

        val nodeC = saga.entryNode.nextOnSuccess?.nextOnSuccess
        assertEquals("b-compensation", nodeC?.nextOnFailure?.name)
        assertEquals("a-compensation", nodeC?.nextOnFailure?.nextOnSuccess?.name)
    }

    @Test
    fun `incompensable steps have no nextOnFailure`() {
        val saga = saga<TestContext> {
            step("a") { action { }; compensate { } }
            noReturn {
                step("d") { action { } }
                step("e") { action { } }
            }
        }

        val nodeD = saga.entryNode.nextOnSuccess
        val nodeE = nodeD?.nextOnSuccess

        assertNotNull(nodeD)
        assertNull(nodeD?.nextOnFailure)
        assertNotNull(nodeE)
        assertNull(nodeE?.nextOnFailure)
    }

    @Test
    fun `incompensable steps link to each other via nextOnSuccess`() {
        val saga = saga<TestContext> {
            noReturn {
                step("d") { action { } }
                step("e") { action { } }
            }
        }

        assertEquals("d", saga.entryNode.name)
        assertEquals("e", saga.entryNode.nextOnSuccess?.name)
        assertNull(saga.entryNode.nextOnSuccess?.nextOnSuccess)
    }

    @Test
    fun `compensable steps link to incompensable chain on success`() {
        val saga = saga<TestContext> {
            step("a") { action { }; compensate { } }
            noReturn {
                step("d") { action { } }
            }
        }

        assertEquals("a", saga.entryNode.name)
        assertEquals("d", saga.entryNode.nextOnSuccess?.name)
    }

    @Test
    fun `maxRetries propagates to node`() {
        val saga = saga<TestContext> {
            step("a") {
                action { }
                maxRetries = 5
            }
        }

        assertEquals(5, saga.entryNode.maxRetries)
    }

    @Test
    fun `action command executes and mutates context`() = runTest {
        val saga = saga<TestContext> {
            step("a") {
                action { ctx -> ctx.step1Done = true }
            }
        }

        val ctx = TestContext()
        saga.entryNode.command.execute(ctx)

        assertTrue(ctx.step1Done)
    }

    @Test
    fun `each step stores its own action command`() = runTest {
        val saga = saga<TestContext> {
            step("a") { action { ctx -> ctx.step1Done = true } }
            step("b") { action { ctx -> ctx.step2Done = true } }
        }

        val ctx = TestContext()
        saga.entryNode.command.execute(ctx)
        saga.entryNode.nextOnSuccess!!.command.execute(ctx)

        assertTrue(ctx.step1Done)
        assertTrue(ctx.step2Done)
    }

    @Test
    fun `compensation command executes and mutates context`() = runTest {
        val saga = saga<TestContext> {
            step("a") {
                action { ctx -> ctx.step1Done = true }
                compensate { ctx -> ctx.step1Compensated = true }
            }
            step("b") {
                action { ctx -> ctx.step2Done = true }
                compensate { ctx -> ctx.step2Compensated = true }
            }
        }

        val ctx = TestContext()
        val compensateA = saga.entryNode.nextOnSuccess?.nextOnFailure
        compensateA?.command?.execute(ctx)

        assertTrue(ctx.step1Compensated)
        assertFalse(ctx.step2Compensated)
    }

    @Test
    fun `compensation chain executes in reverse order`() = runTest {
        val order = mutableListOf<String>()
        val saga = saga<TestContext> {
            step("a") {
                action { }
                compensate { order.add("compensate-a") }
            }
            step("b") {
                action { }
                compensate { order.add("compensate-b") }
            }
            step("c") {
                action { }
                compensate { order.add("compensate-c") }
            }
        }

        var node = saga.entryNode.nextOnSuccess?.nextOnSuccess?.nextOnFailure
        while (node != null) {
            node.command.execute(TestContext())
            node = node.nextOnSuccess
        }

        assertEquals(listOf("compensate-b", "compensate-a"), order)
    }

    data class TestContext(
        var step1Done: Boolean = false,
        var step2Done: Boolean = false,
        var step1Compensated: Boolean = false,
        var step2Compensated: Boolean = false
    ) : SagaContext()
}
