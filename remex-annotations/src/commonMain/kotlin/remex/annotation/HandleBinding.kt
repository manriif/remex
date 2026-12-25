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
 * Binds a handle marker of a service to the class of the server objects that it stands for. A
 * server service lists it in [ServerService.handles].
 *
 * ```kotlin
 * @ServerService(
 *     NotesService::class,
 *     handles = [HandleBinding(Library::class, FileLibrary::class)]
 * )
 * class NotesServerService(private val files: FileLibrary) {
 *
 *     // fun library(): Library returns the bound class
 *     override fun library(): FileLibrary = files
 * }
 * ```
 *
 * The functions of the server service then take and return [type] where the service names
 * [handle]. Remex never closes a handle.
 *
 * @property handle the handle marker, listed in [Service.handles]
 * @property type the class of the objects on the server
 */
@Target
@Retention(BINARY)
public annotation class HandleBinding(
    val handle: KClass<*>,
    val type: KClass<*>
)
