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
package remex.tests.ordering

import kotlinx.coroutines.test.runTest
import remex.client.RemexClient
import remex.client.adapter.adapter
import remex.client.stdlib.dsl.CompareBy
import remex.client.stdlib.dsl.CompareValues
import remex.client.stdlib.dsl.Comparator
import remex.client.stdlib.dsl.Map
import remex.client.stdlib.dsl.Max
import remex.client.stdlib.dsl.MaxBy
import remex.client.stdlib.dsl.Min
import remex.client.stdlib.dsl.MinOf
import remex.client.stdlib.dsl.Sorted
import remex.client.stdlib.dsl.SortedBy
import remex.client.stdlib.dsl.SortedDescending
import remex.client.stdlib.dsl.SortedWith
import remex.server.RemexServer
import remex.tests.TestTransport
import remex.tests.ordering.dsl.Releases
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class OrderingTest {

    // A model that implements Comparable compares in programs like its class does in Kotlin: the
    // server rebuilds both values and runs their compareTo. The label takes no part in the order,
    // so two versions can be equal in order and differ as models.
    @Test
    fun comparisons() = ordering { client ->
        val compare by client.programs.creating(Versions, Compared) { versions ->
            val first = versions.First
            val second = versions.Second

            Return(
                Compared(
                    order = first.CompareTo(second),
                    less = first LessThan second,
                    lessOrEqual = first LessThanOrEqual second,
                    greater = first GreaterThan second,
                    greaterOrEqual = first GreaterThanOrEqual second,
                    equal = first Equals second
                )
            )
        }

        val older = compare(Versions(Version(1, 9, null), Version(1, 10, null)))

        assertTrue(older.order < 0)
        assertTrue(older.less && older.lessOrEqual)
        assertFalse(older.greater || older.greaterOrEqual || older.equal)

        val alike = compare(Versions(Version(2, 0, "rc"), Version(2, 0, null)))

        assertEquals(0, alike.order)
        assertTrue(alike.lessOrEqual && alike.greaterOrEqual)
        assertFalse(alike.less || alike.greater || alike.equal)
    }

    // An ordered model is a key like a builtin: of a sort, of a maximum, of a minimum and of a
    // comparator, where a null key comes first. Equal keys stay in their order, like in Kotlin.
    @Test
    fun keys() = ordering { client ->
        val order by client.programs.creating(Int.adapter, Ordered) { _ ->
            val releases by Releases()
            val versions by releases.Map { it.Version }
            val newest by versions.Max()
            val oldest by versions.Min()

            val descending = Comparator<Release.Reference> { first, second ->
                second.Version.CompareTo(first.Version)
            }

            Return(
                Ordered(
                    sorted = versions.Sorted(),
                    descending = versions.SortedDescending(),
                    newest = newest,
                    oldest = oldest,
                    oldestOf = releases.MinOf { it.Version },
                    newestName = releases.MaxBy { it.Version }.Name,
                    byRelease = releases.Sorted().Map { it.Name },
                    byVersion = releases.SortedBy { it.Version }.Map { it.Name },
                    byReplaced = releases.SortedWith(CompareBy { it.Replaces }).Map { it.Name },
                    byComparison = releases.SortedWith(descending).Map { it.Name },
                    valuesOrder = CompareValues(newest, oldest)
                )
            )
        }

        val result = order(0)

        assertEquals(listOf("1.4-old", "1.10", "2.0-rc", "2.0"), result.sorted.map(::text))
        assertEquals(listOf("2.0-rc", "2.0", "1.10", "1.4-old"), result.descending.map(::text))
        assertEquals("2.0-rc", text(result.newest))
        assertEquals("1.4-old", text(result.oldest))
        assertEquals("1.4-old", text(result.oldestOf))
        assertEquals("d", result.newestName)
        assertEquals(listOf("a", "b", "c", "d"), result.byRelease)
        assertEquals(listOf("a", "b", "d", "c"), result.byVersion)
        assertEquals(listOf("a", "c", "b", "d"), result.byReplaced)
        assertEquals(listOf("d", "c", "b", "a"), result.byComparison)
        assertTrue(result.valuesOrder > 0)

        // The same orders as Kotlin gives on the client.
        val releases = client.releases()
        val byReplaced = releases.sortedWith(compareBy { it.replaces }).map { it.name }

        assertEquals(releases.sorted().map { it.name }, result.byRelease)
        assertEquals(releases.sortedBy { it.version }.map { it.name }, result.byVersion)
        assertEquals(byReplaced, result.byReplaced)
    }

    // The server orders a model through a service that crosses it. A program that orders any
    // other comparable model fails when it builds.
    @Test
    fun uncrossed() = ordering { client ->
        val lighter by client.programs.creating(Strays, Boolean.adapter) { strays ->
            Return(strays.First LessThan strays.Second)
        }

        val failure = assertFailsWith<IllegalStateException> {
            lighter(Strays(Stray(1), Stray(2)))
        }

        assertContains(failure.message.orEmpty(), "No service of the client crosses")
    }

    private fun text(version: Version): String =
        "${version.major}.${version.minor}" + version.label?.let { "-$it" }.orEmpty()

    private fun ordering(block: suspend (RemexClient<OrderingClientEnvironment>) -> Unit) =
        runTest {
            val transport = TestTransport()
            val server = RemexServer.local(OrderingServerEnvironment(), transport)
            val client = RemexClient(OrderingClientEnvironment(), transport)

            try {
                block(client)
            } finally {
                client.close()
                server.close()
                transport.close()
            }
        }
}
