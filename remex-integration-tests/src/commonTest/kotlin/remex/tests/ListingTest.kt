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
                "at capped(ListingTest.kt:35)",
                "at capped(ListingTest.kt:37)",
                "at capped(ListingTest.kt:38)",
                "at capped(ListingTest.kt:41)"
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
