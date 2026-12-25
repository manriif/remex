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

package remex.tests.evolution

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

// The current version of the note service. The older one, in the package v1, has fewer fields in
// its models and in the case of its sealed model.
@Model
class Note(val title: String, val pinned: Boolean = false, val body: String)

@Model
class Tag(val name: String, val color: Int)

@Model
sealed interface Mark {

    @Model
    class Star(val count: Int, val gold: Boolean = false) : Mark
}

// A fault whose retries the older version does not have.
@Fault
class NoteRefused(val title: String, val retries: Int = 3, message: String) :
    IllegalStateException(message)

class NoteRefusedException(val title: String, val retries: Int) :
    kotlin.IllegalStateException("refused")

@Service(id = "test.Notes", faults = [NoteRefused::class])
interface NoteService {

    fun noteOf(title: String): Note

    fun describe(note: Note): String

    fun tagOf(name: String): Tag

    fun tagName(tag: Tag): String

    fun markOf(count: Int): Mark

    fun describeMark(mark: Mark): String

    // Runs the action, and tells the fault that it raised.
    fun attempt(action: () -> Unit): String
}

// Both directions of the fault, written once for the client and the server.
interface NoteFaults : NoteService.Faults {

    override fun noteRefused(throwable: Throwable): NoteRefused? =
        (throwable as? NoteRefusedException)?.let { NoteRefused(it.title, it.retries, "refused") }

    override fun noteRefused(model: NoteRefused, cause: Throwable?): NoteRefusedException =
        NoteRefusedException(model.title, model.retries)
}

// A parameter with a default, which the older version does not have.
@Service(id = "test.Greet")
interface GreetService {

    fun greet(name: String, greeting: String = "Hello"): String
}

///////////////////////////////////////////////////////////////////////////
// Server
///////////////////////////////////////////////////////////////////////////

@ServerService(NoteService::class)
class NoteServerService : NoteFaults {

    override fun noteOf(title: String): Note = Note(title, pinned = true, body = "body")

    override fun describe(note: Note): String = "${note.title}:${note.pinned}:${note.body}"

    override fun tagOf(name: String): Tag = Tag(name, color = 3)

    override fun tagName(tag: Tag): String = tag.name

    override fun markOf(count: Int): Mark = Mark.Star(count, gold = true)

    override fun describeMark(mark: Mark): String = when (mark) {
        is Mark.Star -> "${mark.count}:${mark.gold}"
    }

    override fun attempt(action: () -> Unit): String = try {
        action()
        "none"
    } catch (refused: NoteRefusedException) {
        "${refused.title}:${refused.retries}"
    }
}

@ServerEnvironment(NoteServerService::class)
interface NoteServerEnvironment

@ServerService(GreetService::class)
class GreetServerService {

    override fun greet(name: String, greeting: String): String = "$greeting $name"
}

@ServerEnvironment(GreetServerService::class)
interface GreetServerEnvironment

///////////////////////////////////////////////////////////////////////////
// Client
///////////////////////////////////////////////////////////////////////////

@ClientService(NoteService::class)
class NoteClientService : NoteFaults

@ClientEnvironment(NoteClientService::class)
interface NoteClientEnvironment
