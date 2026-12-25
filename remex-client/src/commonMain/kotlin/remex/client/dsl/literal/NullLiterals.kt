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
package remex.client.dsl.literal

import remex.annotation.RemexGeneratedApi
import remex.reference.OptionalReference
import remex.reference.SealedReference

/**
 * The type of `Null`, the `null` of a program, which fits any nullable value, a sealed one too,
 * like Kotlin's `null`. The compiler lays it out like the type of its place, every leaf null. Where
 * the place has no type of its own, the branches of an `If` and the elements of a collection give
 * it their shape.
 *
 * A `var` of a nullable type starts from `Null`, as in
 * `var count: OptionalReference<IntReference> by Null`, or from a typed `null` when its type is
 * left out, as in `var count by Null(Int)`. The compiler reports a `var` by `Null` of a type that
 * no adapter builds, like an optional throwable.
 */
@SubclassOptInRequired(RemexGeneratedApi::class)
public interface NullLiterals : OptionalReference<Nothing>, SealedReference<Nothing?>
