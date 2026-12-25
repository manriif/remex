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
package remex.tests.evolution

import kotlinx.coroutines.test.runTest
import remex.client.ClientEnvironmentFactory
import remex.client.RemexClient
import remex.client.adapter.adapter
import remex.server.RemexServer
import remex.server.ServerEnvironmentDefinition
import remex.tests.TestTransport
import remex.tests.evolution.v1.GreetClientEnvironmentV1
import remex.tests.evolution.v1.NoteClientEnvironmentV1
import remex.tests.evolution.v1.NoteServerEnvironmentV1
import remex.tests.evolution.v1.NoteServerServiceV1
import remex.tests.evolution.v1.describe
import remex.tests.evolution.v1.describeMark
import remex.tests.evolution.v1.dsl.Attempt
import remex.tests.evolution.v1.dsl.NoteRefused
import remex.tests.evolution.v1.greet
import remex.tests.evolution.v1.markOf
import remex.tests.evolution.v1.noteOf
import remex.tests.evolution.v1.tagName
import remex.tests.evolution.v1.tagOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import remex.tests.evolution.v1.Mark as MarkV1
import remex.tests.evolution.v1.Note as NoteV1
import remex.tests.evolution.v1.Tag as TagV1

// Like Kotlin binary compatibility, a server adds fields to its models without breaking older
// clients. Each field matches by name and type, and one that the client lacks is left out.
class NoteTest {

    // A field that the client lacks is not sent to it.
    @Test
    fun addedField() = notes(NoteClientEnvironmentV1()) { client ->
        val note = client.noteOf("title")

        assertEquals("title", note.title)
        assertEquals("body", note.body)
        assertEquals("title", client.tagOf("title").name)
    }

    // A field that the client does not send takes its default.
    @Test
    fun defaultedField() = notes(NoteClientEnvironmentV1()) { client ->
        assertEquals("title:false:body", client.describe(NoteV1("title", "body")))
    }

    // A field without default fails the call that would read it.
    @Test
    fun missingField() = notes(NoteClientEnvironmentV1()) { client ->
        val failure = assertFailsWith<IllegalArgumentException> {
            client.tagName(TagV1("name"))
        }

        assertEquals("The client does not know Tag.color, which has no default", failure.message)
    }

    // A fault that the client raises without a field takes its default, like a model.
    @Test
    fun defaultedFaultField() = notes(NoteClientEnvironmentV1()) { client ->
        val attempted by client.programs.creating(String.adapter, String.adapter) { title ->
            Attempt { Throw(NoteRefused(title, Literal("refused"))) }
        }

        assertEquals("title:3", attempted("title"))
    }

    // The case of a sealed model matches its fields like any model.
    @Test
    fun addedCaseField() = notes(NoteClientEnvironmentV1()) { client ->
        assertEquals(2, (client.markOf(2) as MarkV1.Star).count)
        assertEquals("2:false", client.describeMark(MarkV1.Star(2)))
    }

    // A parameter with a default that the client does not know takes its default, like a Kotlin
    // call written before it was added.
    @Test
    fun addedParameter() = notes(
        factory = GreetClientEnvironmentV1(),
        environment = GreetServerEnvironment { GreetServerService() }
    ) { client ->
        assertEquals("Hello Ada", client.greet("Ada"))
    }

    // A client that holds a field the server lacks is refused, since their leaves would not line
    // up.
    @Test
    fun removedField() = notes(
        factory = NoteClientEnvironment(),
        environment = NoteServerEnvironmentV1 { NoteServerServiceV1() }
    ) { client ->
        val failure = assertFailsWith<IllegalStateException> {
            client.noteOf("title")
        }

        assertEquals(
            "The server refused the connection: Model Note of service test.Notes has fields " +
                    "that the server lacks, or in another order",
            failure.message
        )
    }

    ///////////////////////////////////////////////////////////////////////////
    // Utilities
    ///////////////////////////////////////////////////////////////////////////

    private fun <Services> notes(
        factory: ClientEnvironmentFactory<Services>,
        environment: ServerEnvironmentDefinition<Unit> =
            NoteServerEnvironment { NoteServerService() },
        block: suspend (RemexClient<Services>) -> Unit
    ) = runTest {
        val transport = TestTransport()
        val server = RemexServer.local(environment, transport)
        val client = RemexClient(factory, transport)

        try {
            block(client)
        } finally {
            client.close()
            server.close()
            transport.close()
        }
    }
}
