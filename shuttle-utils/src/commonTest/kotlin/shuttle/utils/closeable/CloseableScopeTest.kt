package shuttle.utils.closeable

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class CloseableScopeTest {

    // A scope tells its closing once, however often it closes.
    @Test
    fun closingOnce() {
        val atomic = AtomicScope()
        val unsafe = UnsafeScope()

        repeat(2) {
            atomic.close()
            unsafe.close()
        }

        assertTrue(atomic.closed && unsafe.closed)
        assertEquals(1, atomic.closings)
        assertEquals(1, unsafe.closings)
    }

    // A block runs while the scope is open, and fails with the message once it closed.
    @Test
    fun notClosed() {
        val scope = AtomicScope()

        assertEquals(1, scope.notClosed { 1 })
        scope.close()

        val failure = assertFailsWith<IllegalStateException> {
            scope.notClosed(lazyMessage = { "Closed" }) { 1 }
        }

        assertEquals("Closed", failure.message)
    }

    private class AtomicScope : AtomicCloseableScope() {

        var closings = 0

        override fun onClose() {
            closings++
        }
    }

    private class UnsafeScope : UnsafeCloseableScope() {

        var closings = 0

        override fun onClose() {
            closings++
        }
    }
}
