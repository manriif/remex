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
package remex.annotation

import kotlin.reflect.KClass

/**
 * Marks an interface as the server environment of an application, which lists the server
 * services that it offers.
 *
 * The compiler plugin gives the interface a companion that creates the environment. It takes one
 * parameter for each server service of [services]: a function that gives the instance of the
 * service for a connection, from the metadata of that connection. A server service that can be
 * built without arguments has a default value, a single instance that every session shares. A
 * server service that one of [services] depends on gets its parameter too, before those of
 * [services]. The builtin services are always part of the environment.
 *
 * ```kotlin
 * @ServerEnvironment(NotesServerService::class)
 * interface AppServerEnvironment
 *
 * // One instance of the service per connection
 * val server = RemexServer.local(
 *     AppServerEnvironment(notesServerService = { NotesServerService(store) }),
 *     transport
 * )
 * ```
 *
 * @property services the server services of the environment, each annotated with [ServerService]
 */
@Target(CLASS)
@Retention(BINARY)
public annotation class ServerEnvironment(vararg val services: KClass<*>)
