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
package remex.adapter

import remex.annotation.RemexGeneratedApi

/**
 * Describes the twin of a model: its fields in order, each with the adapter of its type.
 *
 * Remex generates it on the companion of a model, and on the adapter of a generic one.
 *
 * @param Reference the type of the twin
 */
public interface TwinDescriptor<Reference> {

    /**
     * Gives the name of the model, then each field in order, and builds a twin of what [scope]
     * returns. The fields are those of [twin]. Without one they have no value yet, so the scope
     * makes them.
     */
    @RemexGeneratedApi
    public fun fields(scope: FieldScope, twin: Reference?): Reference
}

/**
 * Receives the fields of a twin. See [TwinDescriptor.fields].
 */
@RemexGeneratedApi
public interface FieldScope {

    /**
     * Gives the name of the model.
     */
    public fun model(name: String)

    /**
     * Gives a field with the adapter of its type, and returns the value that the new twin holds.
     * A nullable field that a program may leave out has a [DefaultedAdapter].
     */
    public fun <R> field(name: String, value: R?, adapter: Adapter<*, R>): R
}
