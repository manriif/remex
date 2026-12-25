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

/**
 * Marks a class as a model: a class of the application whose values cross between a client and
 * its server, as the values of the properties of its primary constructor.
 *
 * ```kotlin
 * @Model
 * class Note(val id: Long, val title: String)
 * ```
 *
 * Service functions and programs take and return models. A direct call passes an instance of the
 * class and receives one, like `client.rename(Note(1, "Ideas"))`. A program holds a model as its
 * `Reference`, whose fields are references with capitalized names, like `note.Title`, and builds
 * one from references, like `Note(id, title)`.
 *
 * A sealed interface or class is a model too, once each class below it is one. A program then
 * narrows a value to one of its cases with `Is`, `As` or `When`.
 *
 * ```kotlin
 * @Model
 * sealed interface Block {
 *
 *     @Model
 *     class Text(val text: String) : Block
 *
 *     @Model
 *     data object Divider : Block
 * }
 * ```
 *
 * The class is concrete, and the parameters of its constructor are all properties. A property
 * declared in the body does not cross.
 */
@Target(CLASS)
@Retention(BINARY)
public annotation class Model
