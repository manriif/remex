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
package remex.internal.value

import kotlin.math.absoluteValue

/**
 * Whether a value of a type argument of this [shape] takes the null in its own leaves.
 *
 * The server never knows the type argument of a call, so the client sends the shape of each one
 * before the inputs. A value of the type parameter crosses as the leaves of its argument, like a
 * value of that type, and the shape counts them. It is negative for an argument that takes the
 * null itself, like Kotlin types it: a builtin, a sealed value or a nullable value. A nullable
 * value of any other argument puts its leaves behind its presence.
 */
public fun takesNull(shape: Int): Boolean = shape < 0

/**
 * The number of leaves of a value of a type argument of this [shape].
 */
public fun leavesOfShape(shape: Int): Int = shape.absoluteValue
