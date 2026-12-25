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

private const val NO_ELEMENT = "An empty collection has no elements"

/**
 * Adapts `Unit`, which has no leaf. It is the input of an invocable that takes nothing, and the
 * output of one that gives nothing.
 */
@RemexGeneratedApi
public object UnitAdapter : Adapter<Unit, Unit> {

    override fun LeafReader.read() {}

    override fun LeafWriter.write(value: Unit) {}

    override fun Leaves.absent() {}
}

/**
 * Stands for the adapter of the elements of an empty collection whose elements have no adapter at
 * hand, like an empty `vararg` of a type parameter. It has no element to adapt.
 */
@RemexGeneratedApi
public class NoElementAdapter<Reference> : Adapter<Nothing, Reference> {

    override fun LeafReader.read(): Nothing = error(NO_ELEMENT)

    override fun LeafWriter.write(value: Nothing): Unit = error(NO_ELEMENT)

    override fun Leaves.absent(): Unit = error(NO_ELEMENT)
}
