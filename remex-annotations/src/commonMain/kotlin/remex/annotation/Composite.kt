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
 * Declares a value type that a service uses without it being a [Model], like a class of a
 * library, with the mapper that makes its values cross. A service lists it in
 * [Service.composites].
 *
 * ```kotlin
 * object ColorMapper : Mapper<Color, Int> {
 *
 *     override fun map(value: Color): Int = value.rgb
 *
 *     override fun unmap(transfer: Int): Color = Color(transfer)
 * }
 *
 * @Service(id = "app.Notes", composites = [Composite(Color::class, ColorMapper::class)])
 * interface NotesService {
 *
 *     fun colorOf(id: Long): Color
 * }
 * ```
 *
 * Programs handle a composite like a builtin value, and turn a Kotlin value into one with
 * `Literal(value)`. An enum crosses as the position of its entry without being declared, so
 * declare one only to map it differently.
 *
 * @property type the type of the values
 * @property mapper an object implementing `remex.adapter.Mapper` from [type] to a builtin or a
 * [Model] of plain data
 */
@Target
@Retention(BINARY)
public annotation class Composite(
    val type: KClass<*>,
    val mapper: KClass<*>
)
