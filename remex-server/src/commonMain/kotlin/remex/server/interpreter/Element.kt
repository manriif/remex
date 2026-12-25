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
package remex.server.interpreter

/**
 * An element of a flow or a collection, its leaves in field order.
 * An element of a client flow knows where it comes from, to open its nested flows.
 * An element of a list a function returned reads its leaves when first used.
 * Elements are equal when every leaf is, like models, so sets and searches compare them so.
 */
internal sealed class Element(val parent: FlowSource.Parent?) {

    abstract val leaves: List<RuntimeValue>

    /**
     * The leaves, once read. A measure of memory reads no element, which would make its leaves.
     */
    abstract val known: List<RuntimeValue>?

    // The measure of memory that counted the element last.
    private var counter: Any? = null

    /**
     * Whether the measure counted the element already. It is counted from now on.
     */
    fun counted(measure: Any): Boolean = (counter === measure).also { counter = measure }

    private class Known(
        override val leaves: List<RuntimeValue>,
        parent: FlowSource.Parent?
    ) : Element(parent) {

        override val known: List<RuntimeValue>
            get() = leaves
    }

    // Read on the invocation dispatcher only, so its first read needs no lock. What reads it is
    // dropped once it did.
    private class Read(private var read: (() -> List<RuntimeValue>)?) : Element(null) {

        override var known: List<RuntimeValue>? = null
            private set

        override val leaves: List<RuntimeValue>
            get() = known ?: checkNotNull(read)().also { leaves ->
                known = leaves
                read = null
            }
    }

    companion object {

        operator fun invoke(read: () -> List<RuntimeValue>): Element = Read(read)

        operator fun invoke(
            leaves: List<RuntimeValue>,
            parent: FlowSource.Parent? = null
        ): Element = Known(leaves, parent)
    }

    override fun equals(other: Any?): Boolean {
        if (other !is Element) {
            return false
        }

        val leaves = leaves
        val otherLeaves = other.leaves

        if (leaves.size != otherLeaves.size) {
            return false
        }

        for (index in leaves.indices) {
            if (!leaves[index].equalLeaf(otherLeaves[index])) {
                return false
            }
        }

        return true
    }

    override fun hashCode(): Int = leaves.fold(1) { hash, leaf ->
        31 * hash + leaf.leafHash()
    }
}

/**
 * A value of a sealed hierarchy: its case and the fields of that case. Equal when both are, like
 * two data classes of the same class.
 */
internal class SealedValue(val case: Short, val fields: Element) {

    override fun equals(other: Any?): Boolean =
        other is SealedValue && case == other.case && fields == other.fields

    override fun hashCode(): Int = 31 * case + fields.hashCode()
}

/**
 * A value of a type parameter of a function: the leaves of its type argument, which the server
 * holds without knowing their type. Equal when its leaves are, like an element.
 */
internal class GenericValue(val leaves: List<RuntimeValue>) {

    private val element = Element(leaves)

    override fun equals(other: Any?): Boolean = other is GenericValue && element == other.element

    override fun hashCode(): Int = element.hashCode()
}

/**
 * Tells whether two leaves are equal. Null equals only null. Numbers of any type are equal by
 * value, so they hash by it.
 */
internal fun RuntimeValue.equalLeaf(other: RuntimeValue): Boolean =
    if (this is RuntimeValue.Null || other is RuntimeValue.Null) this == other else equalTo(other)

private fun RuntimeValue.leafHash(): Int = when (this) {
    is RuntimeValue.Null -> 0
    is RuntimeValue.Numeric -> toDouble().hashCode()
    else -> value.hashCode()
}
