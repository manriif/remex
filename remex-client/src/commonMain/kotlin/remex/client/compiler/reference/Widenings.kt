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
package remex.client.compiler.reference

import remex.adapter.NullableSealedAdapter
import remex.adapter.SealedAdapter
import remex.adapter.SealedTwin
import remex.client.adapter.Shape
import remex.client.compiler.block.Operand
import remex.client.compiler.reference.operand.ElementHandle
import remex.client.dsl.literal.NullLiterals
import remex.internal.instruction.WidenInstruction
import remex.internal.instruction.Widening
import remex.reference.SealedReference

// Kotlin lets a value fill a place of a wider type, like a List<User> given as a List<User?>, and
// a nullable model, pair or triple has a presence that the value lacks. The twin of a case given
// as a value of its sealed class holds its fields, where the place holds one leaf for any case.
// The compiler plugin passes such a value through `widened` with the shape of its place, so every
// value is laid out like its Kotlin type. A model is built from such values, so it is laid out
// like its type already. Null gets the leaves of its place there, all null.

/**
 * The value laid out like a place of [shape]. A value that is not null takes the presence of a
 * nullable place, a value of a sealed hierarchy becomes one of the sealed class of the place, a
 * pair or a triple widens its parts, and a collection, a map or a flow reads elements that the
 * server rebuilds like those of the place. Null takes the null leaves of a nullable place. A
 * value laid out alike stays as it is.
 */
@Suppress("UNCHECKED_CAST")
internal fun <T> T.widenedTo(shape: Shape): T = widened(this, shape) as T

private fun widened(value: Any?, shape: Shape): Any? = when {
    value is NullLiterals -> if (shape is Shape.Nullable && shape.builds) absentOf(shape) else value
    value == null -> null
    shape is Shape.Nullable -> widenedOptional(value, shape.value)
    shape is Shape.Value -> typed(value, shape.adapter)
    value is CollectionReferenceImpl<*> -> value.widenedTo(shape)
    value is FlowReferenceImpl<*> -> value.widenedTo(shape)

    value is PairReferenceImpl<*, *> && shape is Shape.Parts -> {
        val first = widened(value.first, shape.parts[0])
        val second = widened(value.second, shape.parts[1])

        val same = first === value.first && second === value.second

        if (same) value else PairReferenceImpl(first, second)
    }

    value is TripleReferenceImpl<*, *, *> && shape is Shape.Parts -> {
        val first = widened(value.first, shape.parts[0])
        val second = widened(value.second, shape.parts[1])
        val third = widened(value.third, shape.parts[2])
        val same = first === value.first && second === value.second && third === value.third

        if (same) value else TripleReferenceImpl(first, second, third)
    }

    else -> value
}

// A value of a sealed hierarchy as one of the sealed class that the adapter of its place adapts,
// which may hold any case of that class. The twin of a case would keep the fields of its case
// there, and a variable or a task of the place would read the value of another case as that one.
// Any other value is laid out by its own type.
private fun typed(value: Any, adapter: Any): Any {
    val type = (adapter as? NullableSealedAdapter<*>)?.type ?: adapter as? SealedAdapter<*>

    if (type == null || value !is SealedReference<*>) {
        return value
    }

    val sealed = value.sealed()
    val nullable = sealed.nullable || adapter is NullableSealedAdapter<*>

    if (value is SealedReferenceImpl<*> && value.type === type && value.nullable == nullable) {
        return value
    }

    return SealedReferenceImpl<Any?>(sealed.operand, nullable, type)
}

// Whether a place of the shape reads the value, or what it holds at any depth, as a value of
// another sealed class than its own. Such a value is laid out alike, so the server rebuilds
// nothing, and the walk follows the one of `widened`.
private fun retypes(value: Any?, shape: Shape): Boolean = when {
    value == null || value is NullLiterals -> false
    shape is Shape.Value -> typed(value, shape.adapter) !== value
    shape is Shape.Nullable -> retypesOptional(value, shape.value)
    value is CollectionReferenceImpl<*> -> value.retypedBy(shape)

    value is FlowReferenceImpl<*> -> {
        shape is Shape.Elements && retypes(value.element(SampleElement), shape.element)
    }

    value is PairReferenceImpl<*, *> && shape is Shape.Parts -> {
        retypes(value.first, shape.parts[0]) || retypes(value.second, shape.parts[1])
    }

    value is TripleReferenceImpl<*, *, *> && shape is Shape.Parts -> {
        retypes(value.first, shape.parts[0]) || retypes(value.second, shape.parts[1]) ||
            retypes(value.third, shape.parts[2])
    }

    else -> false
}

// An optional that checks itself is kept as it is, like `widenedOptional` keeps it.
private fun retypesOptional(value: Any, shape: Shape): Boolean {
    val optional = value as? OptionalReferenceInternal<*> ?: return retypes(value, shape)
    return !optional.checksItself && retypes(optional.value, shape)
}

// A value that is not null gets the presence of its kind, like a Kotlin value assigned to a
// nullable type. An optional keeps its presence and widens its value.
private fun widenedOptional(value: Any, shape: Shape): Any {
    val optional = value as? OptionalReferenceInternal<*>
        ?: return OptionalReferenceImpl.present(widened(value, shape))

    if (optional.checksItself) {
        return value
    }

    val held = widened(optional.value, shape)

    if (held === optional.value) {
        return value
    }

    return OptionalReferenceImpl.presence(optional.operand, held)
}

// The collection, of its kind, reading the elements that the server rebuilds like those of the
// shape. Elements of a sealed hierarchy are laid out alike, and only read as values of the sealed
// class of the shape. Itself when nothing differs.
private fun CollectionReferenceImpl<*>.widenedTo(shape: Shape): Any {
    val widening = wideningTo(shape)

    if (widening == null && !retypedBy(shape)) {
        return this
    }

    val operand = widening?.let { operand.widenedBy(it) } ?: operand

    if (this is MapReferenceImpl<*, *>) {
        val entries = shape as Shape.Entries
        val key = widened(key(SampleElement), entries.key)
        val value = widened(value(SampleElement, 0), entries.value)

        return MapReferenceImpl(
            operand = operand,
            key = { key.readFrom(it) },
            value = { element, firstField ->
                value.readFrom(element, firstField)
            }
        )
    }

    val element = widened(element(SampleHandle), (shape as Shape.Elements).element)
    val read = { handle: ElementHandle -> element.readFrom(handle) }

    return if (this is SetReferenceImpl<*>) {
        SetReferenceImpl(operand, read)
    } else {
        ListReferenceImpl(operand, read)
    }
}

// Whether the shape reads the elements, the keys or the values as those of another sealed class.
private fun CollectionReferenceImpl<*>.retypedBy(shape: Shape): Boolean = when (this) {
    is MapReferenceImpl<*, *> -> {
        val entries = shape as? Shape.Entries ?: return false
        val value = value(SampleElement, 0)

        retypes(key(SampleElement), entries.key) || retypes(value, entries.value)
    }

    else -> shape is Shape.Elements && retypes(element(SampleHandle), shape.element)
}

// The flow, reading the elements that the server rebuilds like those of the shape as they come.
// Itself when they are laid out and read alike.
private fun FlowReferenceImpl<*>.widenedTo(shape: Shape): Any {
    val widening = wideningTo(shape)
    val elements = shape as? Shape.Elements ?: return this

    if (widening == null && !retypes(this, shape)) {
        return this
    }

    val element = widened(element(SampleElement), elements.element)
    val operand = widening?.let { operand.widenedBy(it) } ?: operand

    return FlowReferenceImpl(operand) { element.readFrom(it) }
}

private fun Operand.widenedBy(widening: Widening): Operand = Operand { block ->
    emit(block)
    block.addInstruction(WidenInstruction(widening))
}

// Elements of a list or a set, Entries of a map, null when they are laid out like those of the
// shape.
private fun CollectionReferenceImpl<*>.wideningTo(shape: Shape): Widening? = when (this) {
    is MapReferenceImpl<*, *> if shape is Shape.Entries -> {
        val key = stepsTo(key(SampleElement), shape.key)
        val value = stepsTo(value(SampleElement, 0), shape.value)

        Widening.Entries(key, value).takeIf { key.widens || value.widens }
    }

    !is MapReferenceImpl<*, *> if shape is Shape.Elements -> {
        val steps = stepsTo(element(SampleHandle), shape.element)
        Widening.Elements(steps).takeIf { steps.widens }
    }

    else -> null
}

private fun FlowReferenceImpl<*>.wideningTo(shape: Shape): Widening? {
    val elements = shape as? Shape.Elements ?: return null
    val steps = stepsTo(element(SampleElement), elements.element)

    return Widening.Elements(steps).takeIf { steps.widens }
}

private val List<Widening>.widens: Boolean
    get() = any { it != Widening.Keep }

// Whether the shape builds a value with null leaves, which a value of no known type prevents.
private val Shape.builds: Boolean
    get() = when (this) {
        Shape.Opaque -> false
        is Shape.Value -> true
        is Shape.Nullable -> value.builds
        is Shape.Elements -> element.builds
        is Shape.Entries -> key.builds && value.builds
        is Shape.Parts -> parts.all { it.builds }
        Shape.Job, Shape.Mutex -> true
        is Shape.Deferred -> result.builds
    }

// The steps rebuilding an element laid out like [actual] into the layout of [shape].
private fun stepsTo(actual: Any?, shape: Shape): List<Widening> =
    buildList { addSteps(actual, shape) }

private fun MutableList<Widening>.addSteps(actual: Any?, shape: Shape) {
    when {
        // A presence, then the leaves of the value, which a value that is not null lacks. A value
        // that takes the null itself, like a builtin, is laid out alike.
        shape is Shape.Nullable -> when {
            actual is OptionalReferenceInternal<*> && !actual.checksItself -> {
                add(Widening.Keep)
                addSteps(actual.value, shape.value)
            }

            actual is OptionalReferenceInternal<*> -> addSteps(actual, shape.value)
            OptionalReferenceImpl.present(actual).checksItself -> addSteps(actual, shape.value)

            else -> {
                add(Widening.Present)
                addSteps(actual, shape.value)
            }
        }

        actual is CollectionReferenceImpl<*> -> add(actual.wideningTo(shape) ?: Widening.Keep)
        actual is FlowReferenceImpl<*> -> add(actual.wideningTo(shape) ?: Widening.Keep)

        actual is PairReferenceImpl<*, *> && shape is Shape.Parts -> {
            addSteps(actual.first, shape.parts[0])
            addSteps(actual.second, shape.parts[1])
        }

        actual is TripleReferenceImpl<*, *, *> && shape is Shape.Parts -> {
            addSteps(actual.first, shape.parts[0])
            addSteps(actual.second, shape.parts[1])
            addSteps(actual.third, shape.parts[2])
        }

        // A case is its sealed value, one leaf.
        else -> {
            val laidOut = if (actual is SealedTwin<*, *>) actual.sealed() else actual
            repeat(leavesOf(laidOut).size) { add(Widening.Keep) }
        }
    }
}

private val SampleHandle = Operand { error("A sample element is never read") }
private val SampleElement = ElementHandle { error("A sample element is never read") }
