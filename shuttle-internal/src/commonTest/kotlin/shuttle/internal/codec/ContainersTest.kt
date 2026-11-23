package shuttle.internal.codec

import shuttle.internal.Message
import kotlin.test.Test
import kotlin.test.assertFails
import kotlin.test.assertFailsWith

class ContainersTest {

    // A size no message holds fails at its first missing item, instead of allocating for it.
    @Test
    fun forgedSize() {
        val message = Message().apply { writeInt(Int.MAX_VALUE) }
        assertFails { val _ = message.decodeList { readInt() } }
    }

    @Test
    fun negativeSize() {
        val message = Message().apply { writeInt(-1) }
        assertFailsWith<IllegalStateException> { val _ = message.decodeList { readInt() } }
    }
}
