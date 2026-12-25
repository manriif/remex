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
@file:Suppress("unused")

package remex.tests.evolution.v1

import remex.annotation.ClientEnvironment
import remex.annotation.ClientService
import remex.annotation.Fault
import remex.annotation.Model
import remex.annotation.ServerEnvironment
import remex.annotation.ServerService
import remex.annotation.Service
import remex.stdlib.IllegalStateException

///////////////////////////////////////////////////////////////////////////
// Shared
///////////////////////////////////////////////////////////////////////////

// An older version of the note service, with the same functions. Its models have fewer fields.
@Model
class Note(val title: String, val body: String)

@Model
class Tag(val name: String)

@Model
sealed interface Mark {

    @Model
    class Star(val count: Int) : Mark
}

@Fault
class NoteRefused(val title: String, message: String) : IllegalStateException(message)

class NoteRefusedException(val title: String) : kotlin.IllegalStateException("refused")

@Service(id = "test.Notes", faults = [NoteRefused::class])
interface NoteServiceV1 {

    fun noteOf(title: String): Note

    fun describe(note: Note): String

    fun tagOf(name: String): Tag

    fun tagName(tag: Tag): String

    fun markOf(count: Int): Mark

    fun describeMark(mark: Mark): String

    fun attempt(action: () -> Unit): String
}

interface NoteFaultsV1 : NoteServiceV1.Faults {

    override fun noteRefused(throwable: Throwable): NoteRefused? =
        (throwable as? NoteRefusedException)?.let { NoteRefused(it.title, "refused") }

    override fun noteRefused(model: NoteRefused, cause: Throwable?): NoteRefusedException =
        NoteRefusedException(model.title)
}

@Service(id = "test.Greet")
interface GreetServiceV1 {

    fun greet(name: String): String
}

///////////////////////////////////////////////////////////////////////////
// Server
///////////////////////////////////////////////////////////////////////////

@ServerService(NoteServiceV1::class)
class NoteServerServiceV1 : NoteFaultsV1 {

    override fun noteOf(title: String): Note = Note(title, body = "body")

    override fun describe(note: Note): String = "${note.title}:${note.body}"

    override fun tagOf(name: String): Tag = Tag(name)

    override fun tagName(tag: Tag): String = tag.name

    override fun markOf(count: Int): Mark = Mark.Star(count)

    override fun describeMark(mark: Mark): String = when (mark) {
        is Mark.Star -> "${mark.count}"
    }

    override fun attempt(action: () -> Unit): String = try {
        action()
        "none"
    } catch (refused: NoteRefusedException) {
        refused.title
    }
}

@ServerEnvironment(NoteServerServiceV1::class)
interface NoteServerEnvironmentV1

///////////////////////////////////////////////////////////////////////////
// Client
///////////////////////////////////////////////////////////////////////////

@ClientService(NoteServiceV1::class)
class NoteClientServiceV1 : NoteFaultsV1

@ClientEnvironment(NoteClientServiceV1::class)
interface NoteClientEnvironmentV1

@ClientService(GreetServiceV1::class)
class GreetClientServiceV1

@ClientEnvironment(GreetClientServiceV1::class)
interface GreetClientEnvironmentV1
