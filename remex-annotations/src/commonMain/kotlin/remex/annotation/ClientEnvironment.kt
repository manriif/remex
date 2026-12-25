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
 * Marks an interface as the client environment of an application, which lists the client
 * services that it uses.
 *
 * The compiler plugin gives the interface a companion that creates the environment. It takes one
 * parameter for each client service of [services]. A client service that can be built without
 * arguments is the default value of its parameter. The builtin services are always part of the
 * environment.
 *
 * ```kotlin
 * @ClientEnvironment(NotesClientService::class)
 * interface AppClientEnvironment
 *
 * val client = RemexClient(AppClientEnvironment(), transport)
 * ```
 *
 * @property services the client services of the environment, each annotated with [ClientService]
 */
@Target(CLASS)
@Retention(BINARY)
public annotation class ClientEnvironment(vararg val services: KClass<*>)
