/**
 * Copyright (C) 2026 Maanrifa Bacar Ali
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
package remex.utils.closeable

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
