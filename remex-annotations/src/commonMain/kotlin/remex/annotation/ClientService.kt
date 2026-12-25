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
 * Marks a class as the client side of a [service]. A client module writes it once, for all the
 * applications that use the service.
 *
 * ```kotlin
 * @ClientService(NotesService::class)
 * class NotesClientService
 * ```
 *
 * The compiler plugin generates the client API of the service from it: a direct call for each
 * function, like `client.search("kotlin")`, and the functions that programs call, like
 * `Search(query)`.
 *
 * The class is often empty. It implements what runs on the client: the [Inline] functions of
 * the service, and the functions that turn its faults into Kotlin exceptions and back. Its
 * constructor may take arguments, which these implementations can read.
 *
 * @property service the service, annotated with [Service]
 * @property dependencies the client services of the services that [service] depends on
 */
@Target(CLASS)
@Retention(BINARY)
public annotation class ClientService(
    val service: KClass<*>,
    val dependencies: Array<KClass<*>> = []
)
