package remex.tests

import remex.client.adapter.adapter
import kotlin.test.Test
import kotlin.test.assertEquals

// A program lists its instructions under the source lines that wrote them, with the frames a
// failure there shows.
class ListingTest {

    @Test
    fun sourceLines() = roundTrip { client ->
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
                "at capped(ListingTest.kt:14)",
                "at capped(ListingTest.kt:16)",
                "at capped(ListingTest.kt:17)",
                "at capped(ListingTest.kt:20)"
            ),
            sources
        )
    }

    // A local plus or minus the Int 1 steps in place, when that keeps its type.
    @Test
    fun steppedLocals() = roundTrip { client ->
        val stepped by client.programs.creating(Long.adapter, Long.adapter) { value ->
            var count by value
            var letter by Literal('a')
            var ratio by Literal(2.5)

            count += Literal(1)
            letter += Literal(1)
            ratio -= Literal(1)

            count + letter.Code.ToLong() + ratio.ToLong()
        }

        val codes = stepped.toString().lines().mapNotNull { Code.find(it)?.groupValues?.get(1) }
        val steps = setOf("Add", "Sub", "Inc", "Dec", "LocalInc", "LocalDec")

        assertEquals(42L + 'b'.code + 1L, stepped(41L))

        assertEquals(
            listOf("LocalInc", "LocalInc", "LocalDec", "Add", "Add"),
            codes.filter { it in steps }
        )
    }
}

// The code of an instruction, after its number in the listing.
private val Code = Regex("""^\s+\d+\s+(\w+)""")
