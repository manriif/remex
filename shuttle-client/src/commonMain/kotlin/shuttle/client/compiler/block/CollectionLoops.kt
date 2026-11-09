package shuttle.client.compiler.block

import shuttle.client.compiler.reference.emptied
import shuttle.client.compiler.reference.emptyShaped
import shuttle.client.compiler.reference.first
import shuttle.client.compiler.reference.getOrNull
import shuttle.client.compiler.reference.impl
import shuttle.client.compiler.reference.leavesOf
import shuttle.client.compiler.reference.mapLeaves
import shuttle.client.compiler.reference.operand.operation
import shuttle.client.compiler.reference.sortedBy
import shuttle.client.compiler.reference.textOf
import shuttle.client.compiler.reference.zipLeaves
import shuttle.client.dsl.BlockScope
import shuttle.instruction.AddArithmeticOperationInstruction
import shuttle.reference.BooleanReference
import shuttle.reference.BuiltinReference
import shuttle.reference.CollectionReference
import shuttle.reference.IntReference
import shuttle.reference.ListReference
import shuttle.reference.NumberReference
import shuttle.reference.OptionalReference
import shuttle.reference.StringReference
import shuttle.value.ValueType

// The collection functions of a block, compiled to loops written with the block's own DSL.
// A lambda runs in the loop body, so it may use the whole DSL.

// The elements are built like the first value the transform gives.
internal fun <R : Any, T, U> BlockScopeImpl<R>.mapLoop(
    collection: CollectionReference<T>,
    transform: BlockScope<R>.(value: T) -> U
): ListReference<U> {
    var shape: U? = null
    val result = emptyShaped<U> { checkNotNull(shape) { "The transform never gave a value" } }
        .ToMutableList()

    For(collection) { _, value ->
        val transformed = transform(value)

        shape = transformed
        result += transformed
    }

    return result
}

internal fun <R : Any, T> BlockScopeImpl<R>.filterLoop(
    collection: CollectionReference<T>,
    predicate: BlockScope<R>.(value: T) -> BooleanReference
): ListReference<T> {
    val result = collection.impl.emptied().ToMutableList()

    For(collection) { _, value ->
        If(predicate(value)) {
            result += value
        }
    }

    return result
}

internal fun <R : Any, T, A> BlockScopeImpl<R>.foldLoop(
    collection: CollectionReference<T>,
    initial: A,
    operation: BlockScope<R>.(accumulator: A, value: T) -> A
): A {
    var accumulator by variableOf(initial)

    For(collection) { _, value ->
        accumulator = operation(accumulator, value)
    }

    return accumulator
}

internal fun <R : Any, T> BlockScopeImpl<R>.joinLoop(
    collection: CollectionReference<T>,
    separator: StringReference,
    prefix: StringReference,
    postfix: StringReference,
    transform: (BlockScope<R>.(value: T) -> StringReference)?
): StringReference {
    var text by prefix
    var separated by false

    For(collection) { _, value ->
        If(separated) {
            text += separator
        }

        separated = Literal(true)
        text += transform?.invoke(this, value) ?: textOf(value)
    }

    return text + postfix
}

// Stops at the first element the predicate holds for.
internal fun <R : Any, T> BlockScopeImpl<R>.anyLoop(
    collection: CollectionReference<T>,
    predicate: BlockScope<R>.(value: T) -> BooleanReference
): BooleanReference {
    var found by false

    For(collection) { control, value ->
        If(predicate(value)) {
            found = Literal(true)
            control.Break()
        }
    }

    return found
}

internal fun <R : Any, T> BlockScopeImpl<R>.countLoop(
    collection: CollectionReference<T>,
    predicate: BlockScope<R>.(value: T) -> BooleanReference
): IntReference {
    var count by 0

    For(collection) { _, value ->
        If(predicate(value)) {
            count++
        }
    }

    return count
}

// The element is read where it is found, so later changes of the collection do not reach it.
internal fun <R : Any, T> BlockScopeImpl<R>.findLoop(
    collection: CollectionReference<T>,
    predicate: BlockScope<R>.(value: T) -> BooleanReference
): OptionalReference<T> {
    var index by 0
    var found by -1

    For(collection) { control, value ->
        If(predicate(value)) {
            found = index
            control.Break()
        }

        index++
    }

    val element by collection.impl.getOrNull(found)
    return element
}

// Bytes and shorts would sum to an Int, which the type of the elements cannot hold.
internal fun <R : Any, N : NumberReference<N>> BlockScopeImpl<R>.sumLoop(
    collection: CollectionReference<N>
): N {
    val sample = collection.impl.element { error("A sample element is never read") }

    val zero = when (leavesOf(sample).single().valueType) {
        ValueType.OfInt -> Literal(0)
        ValueType.OfLong -> Literal(0L)
        ValueType.OfFloat -> Literal(0f)
        ValueType.OfDouble -> Literal(0.0)
        else -> error("Kotlin sums bytes and shorts to an Int. Convert them first, with Map.")
    }

    var total by variableOf(sample.mapLeaves { leavesOf(zero).single().operand })

    For(collection) { _, value ->
        total = total.zipLeaves(value) { leaf, other ->
            leaf.operation(other!!.operand, AddArithmeticOperationInstruction)
        }
    }

    return total
}

// The first element that beats every other, like Kotlin's max and min. An empty collection
// throws NoSuchElementException when its first element is read.
internal fun <R : Any, N : NumberReference<N>> BlockScopeImpl<R>.bestLoop(
    collection: CollectionReference<N>,
    beats: (value: N, best: N) -> BooleanReference
): N {
    var best by variableOf(collection.impl.first())

    For(collection) { _, value ->
        If(beats(value, best)) {
            best = value
        }
    }

    return best
}

internal fun <R : Any, T, K : BuiltinReference<K>> BlockScopeImpl<R>.sortedByLoop(
    collection: CollectionReference<T>,
    selector: BlockScope<R>.(value: T) -> K,
    descending: Boolean
): ListReference<T> {
    val keys = mapLoop(collection, selector)
    val sorted by collection.impl.sortedBy(keys.impl, descending)

    return sorted
}
