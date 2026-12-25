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
package remex.client.compiler.block

import remex.adapter.SealedTwin
import remex.client.compiler.reference.Leaf
import remex.client.compiler.reference.OptionalReferenceInternal
import remex.client.compiler.reference.inShapeOf
import remex.client.compiler.reference.leavesOf
import remex.client.compiler.reference.mapLeaves
import remex.client.compiler.reference.operand.ElementHandle
import remex.client.compiler.reference.sealed
import remex.client.compiler.reference.shapeOf
import remex.client.compiler.reference.twinOf
import remex.client.compiler.variable.LocalVariable

/**
 * The values of the branches of an expression stored into the same leaves, in the shape they
 * share, so Null takes the shape of the others. A value of a sealed hierarchy is stored as one
 * leaf, read back as a twin when every branch gives the same case.
 */
internal class BranchValues(private val values: List<Any?>) {

    private val shape = shapeOf(values)

    /**
     * Whether the shared shape has a presence before the leaves of its value, like a model that
     * may be null.
     */
    val hasPresence: Boolean
        get() = shape is OptionalReferenceInternal<*> && !shape.checksItself

    /**
     * The leaves a branch stores. None when every branch gives Null, which has no shape.
     */
    fun leaves(value: Any?): List<Leaf> = shape?.let { leavesOf(value.inShapeOf(it)) }.orEmpty()

    /**
     * The value read from the variables in order. Null when every branch gives Null, and Kotlin's
     * null when no branch gives a value.
     */
    fun read(variables: List<LocalVariable<*>>): Any? {
        val shape = shape ?: return values.firstOrNull()
        val remaining = variables.iterator()
        val read = shape.mapLeaves { remaining.next() }
        val case = values.first() as? SealedTwin<*, *>

        if (case == null || values.any { it == null || it::class != case::class }) {
            return read
        }

        val adapter = case.sealed().type.cases.single().adapter
        return twinOf(adapter, ElementHandle(variables.first()::emit))
    }
}
