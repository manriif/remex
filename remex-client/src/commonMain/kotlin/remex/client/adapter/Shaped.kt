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
package remex.client.adapter

import remex.adapter.Adapter
import remex.adapter.Twin
import remex.annotation.RemexGeneratedApi
import remex.client.compiler.reference.optionalOf
import remex.client.compiler.reference.shapedFields
import remex.client.compiler.reference.typedBy
import remex.reference.OptionalReference

/**
 * Gives each nullable field of a [twin] that a program builds the type of its field. `Null` takes
 * the shape of the field, and a value that is not null is present. A defaulted nullable field
 * left out with `Null` stays apart from one given as null. The generated factories of the models
 * call it.
 */
@RemexGeneratedApi
public fun <R : Twin<R>> shaped(twin: R): R = twin.shapedFields()

/**
 * Gives a nullable [value] the type that the [adapter] adapts, so that `Null` takes its shape. The
 * generated inline functions call it for a nullable builtin.
 */
@RemexGeneratedApi
public fun <T> typed(
    value: OptionalReference<T>,
    adapter: Adapter<*, OptionalReference<T>>
): OptionalReference<T> = optionalOf(value.typedBy(adapter))
