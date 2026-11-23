package shuttle.tests

import shuttle.client.adapter.adapter
import shuttle.tests.stdlib.stdlib
import kotlin.test.Test
import kotlin.test.assertEquals

// A program lists its instructions under the source lines that wrote them, with the frames a
// failure there shows.
class ListingTest {

    @Test
    fun sourceLines() = stdlib { client ->
        val capped by client.programs.creating(Int.adapter, Int.adapter) { value ->
            var result by value * Literal(2)

            If(result GreaterThan Literal(4)) {
                result = Literal(4)
            }

            result
        }

        val sources = capped.toString().lines().filter { it.startsWith("at ") }

        assertEquals(
            listOf(
                "at capped(ListingTest.kt:15)",
                "at capped(ListingTest.kt:17)",
                "at capped(ListingTest.kt:18)",
                "at capped(ListingTest.kt:21)"
            ),
            sources
        )
    }
}
