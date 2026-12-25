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

import kotlinx.coroutines.Deferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import remex.LimitExceededException
import remex.server.ServerLimits

// What the values of a program take in memory, as an estimate. The sizes are rounded for a 64-bit
// JVM with compressed references, each platform laying its objects out its own way.

/**
 * A reference in an array, a list, a frame or a stack.
 */
internal const val SLOT_BYTES = 8

/**
 * An element and the list of its leaves, without them.
 */
internal const val ELEMENT_BYTES = 32

/**
 * A leaf of an element: its value and its place among the leaves.
 */
internal const val LEAF_BYTES = 24

/**
 * An entry of a set or a map.
 */
internal const val ENTRY_BYTES = 48

/**
 * A string or a byte array without its content, a collection without its slots, or any other
 * object that a program holds through a handle.
 */
internal const val OBJECT_BYTES = 48

/**
 * A task without its frame: its coroutine, its stack and its handlers.
 */
internal const val TASK_BYTES = 256

/**
 * The bytes of [count] items of [each] bytes, after [base] bytes. Saturates at Int.MAX_VALUE,
 * which only a server without limits reaches. Small counts, the most frequent, cost no division.
 */
internal fun bytes(count: Int, each: Int, base: Int = 0): Int = when {
    count <= 0xFFFF && each <= 0x7FFF && base <= 0xFFFF -> base + count * each
    count > (Int.MAX_VALUE - base) / each -> Int.MAX_VALUE
    else -> base + count * each
}

/**
 * The bytes of a string of [length] chars.
 */
internal fun textBytes(length: Int): Int = bytes(length, 2, OBJECT_BYTES)

/**
 * The bytes of a byte array of [size] bytes.
 */
internal fun arrayBytes(size: Int): Int = bytes(size, 1, OBJECT_BYTES)

/**
 * The bytes of an element of [leaves] leaves, without what its leaves hold.
 */
internal fun elementBytes(leaves: Int): Int = bytes(leaves, LEAF_BYTES, ELEMENT_BYTES)

/**
 * The bytes of a frame of [locals] locals, without what they hold.
 */
internal fun frameBytes(locals: Int): Int = bytes(locals, SLOT_BYTES, OBJECT_BYTES)

/**
 * The bytes of an element that the client sends, once read, with the strings, byte arrays and
 * collections it holds.
 */
internal fun leavesBytes(leaves: List<RuntimeValue>): Int =
    minOf(elementLeavesBytes(leaves), Int.MAX_VALUE.toLong()).toInt()

private fun elementLeavesBytes(leaves: List<RuntimeValue>): Long =
    elementBytes(leaves.size) + leaves.sumOf(::leafBytes)

private fun elementLeavesBytes(element: Element): Long = elementLeavesBytes(element.leaves)

// A number, a boolean or a char counts with its place among the leaves.
@Suppress("UNCHECKED_CAST")
private fun leafBytes(leaf: RuntimeValue): Long = when (leaf) {
    is OfString -> textBytes(leaf.value.length).toLong()
    is OfByteArray -> arrayBytes(leaf.value.size).toLong()
    is Null -> OBJECT_BYTES.toLong()

    is OfHandle -> OBJECT_BYTES + when (val held = leaf.value) {
        is SealedValue -> elementLeavesBytes(held.fields)

        is Map<*, *> -> (held as Map<Element, Element>).entries.sumOf { [key, value] ->
            ENTRY_BYTES + elementLeavesBytes(key) + elementLeavesBytes(value)
        }

        is Set<*> -> (held as Set<Element>).sumOf { ENTRY_BYTES + elementLeavesBytes(it) }
        is List<*> -> (held as List<Element>).sumOf { SLOT_BYTES + elementLeavesBytes(it) }
        else -> 0L
    }

    else -> 0L
}

///////////////////////////////////////////////////////////////////////////
// Measure
///////////////////////////////////////////////////////////////////////////

/**
 * Measures what an invocation holds: the tasks it runs, its exports, and every value they reach,
 * each counted once. It fails as soon as the count passes the budget, so it never walks more than
 * the budget holds.
 */
internal class MemoryMeasure(private val budget: Long) {

    // Marks what this measure counted, so a value reached twice counts once.
    private val mark = Any()

    // What is left to visit. A collection or a frame goes one item at a time through its
    // iterator, so a deep value neither deepens the call stack nor fills this.
    private val pending = ArrayDeque<Any>()

    private var bytes = 0L

    // The tasks counted, which a producer stepped in place may reach twice.
    private val tasks = HashSet<Task>()

    /**
     * The values it visited, which the invocation spends instructions for.
     */
    var visits = 0
        private set

    /**
     * The bytes that the tasks running, from the newest, and the exports hold.
     */
    fun measure(newest: Task?, exports: List<Export>): Long {
        var task = newest

        while (task != null) {
            task.measure(this)
            task = task.older
        }

        count(bytes(exports.size, OBJECT_BYTES))
        exports.forEach { pending.addLast(it.value) }

        while (true) {
            visit(pending.removeLastOrNull() ?: return bytes)
        }
    }

    /**
     * Counts a task once: itself, its frame, its handlers and the values of its stack.
     */
    fun task(task: Task, locals: Array<Any?>, stack: ArrayDeque<RuntimeValue>, handlers: Int) {
        if (!tasks.add(task)) {
            return
        }

        count(TASK_BYTES)
        count(bytes(handlers, OBJECT_BYTES))
        count(bytes(stack.size, SLOT_BYTES))
        frame(locals)
        pending.addLast(stack.iterator())
    }

    private fun frame(locals: Array<Any?>) {
        count(frameBytes(locals.size))
        pending.addLast(locals.iterator())
    }

    private fun visit(item: Any) {
        visits++

        when (item) {
            is Iterator<*> -> if (item.hasNext()) {
                pending.addLast(item)
                item.next()?.let(pending::addLast)
            }

            is RuntimeValue -> value(item)
            is Element -> element(item)

            is Map.Entry<*, *> -> {
                item.key?.let(pending::addLast)
                item.value?.let(pending::addLast)
            }

            is Task.Cell -> if (!item.counted(mark)) {
                count(OBJECT_BYTES)
                pending.addLast(item.value)
            }
        }
    }

    // A number, a boolean or a char counts with its slot.
    private fun value(value: RuntimeValue) {
        when (value) {
            is OfString -> if (!value.counted(mark)) count(textBytes(value.value.length))
            is OfByteArray -> if (!value.counted(mark)) count(arrayBytes(value.value.size))
            is OfHandle -> if (!value.counted(mark)) held(value.value)
            else -> Unit
        }
    }

    // An element not read yet holds what a service function keeps, which it limits itself.
    private fun element(element: Element) {
        if (element.counted(mark)) {
            return
        }

        val leaves = element.known

        if (leaves == null) {
            count(ELEMENT_BYTES)
            return
        }

        count(elementBytes(leaves.size))
        pending.addLast(leaves.iterator())
    }

    // A collection a service function returned counts what the program read of it, the rest
    // being what the function keeps. A view of a map, like its entries, counts its slots only,
    // since the map holds its elements, and reading the entries would make them. A server object,
    // like a mutex, counts as one object.
    private fun held(value: Any) {
        count(OBJECT_BYTES)

        when (value) {
            is Element -> pending.addLast(value)
            is SealedValue -> pending.addLast(value.fields)
            is ReturnedElements<*> -> collection(value.size, SLOT_BYTES, value.read)
            is ReceivedElements -> collection(value.size, SLOT_BYTES, value.read)
            is ReceivedSet -> collection(value.count, ENTRY_BYTES, value.read)
            is ReceivedMap -> collection(value.count, ENTRY_BYTES, value.read?.entries)
            is ReturnedSet<*> -> value.read?.let { collection(it.size, ENTRY_BYTES, it) }
            is ReturnedMap<*, *> -> value.read?.let { collection(it.size, ENTRY_BYTES, it.entries) }
            is EntryElements, is EntrySet, is MutableEntrySet -> collection(value.size, SLOT_BYTES)
            is Map<*, *> -> collection(value.size, ENTRY_BYTES, value.entries)
            is Set<*> -> collection(value.size, ENTRY_BYTES, value)
            is Collection<*> -> collection(value.size, SLOT_BYTES, value)
            is Lambda -> frame(value.locals)
            is Deferred<*> -> value.returned()?.let(pending::addLast)
            is FlowSource.Produced -> frame(value.locals)
            is FlowSource.Listed -> held(value.elements)
            is FlowSource.Widened -> held(value.source)
            is FlowCollection.Stepped -> value.producer.measure(this)
        }
    }

    private fun collection(size: Int, each: Int, items: Iterable<*>? = null) {
        count(bytes(size, each))
        items?.let { pending.addLast(it.iterator()) }
    }

    private fun count(value: Int) {
        bytes += value

        if (bytes > budget) {
            throw LimitExceededException(ServerLimits::memory.name)
        }
    }
}

// What a task that ended returned, which its handle holds until it is awaited, and after. Only a
// task that completed has a value, and reading it is the one use of an experimental function of
// coroutines here, since a Deferred shows its value no other way without waiting.
@OptIn(ExperimentalCoroutinesApi::class)
private fun Deferred<*>.returned(): Any? =
    if (isCompleted && !isCancelled) getCompleted() else null
