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

import remex.adapter.Twin
import remex.client.compiler.block.Block
import remex.internal.instruction.OrderedComparisonOperationInstruction
import remex.internal.instruction.RankOrderedListInstruction
import remex.reference.IntReference

// The order of a comparable model is the one of its Kotlin class. The server gives it: it reads
// the values back from the leaves of their twins, through a service that crosses the model.

/**
 * The order of two twins of a comparable model, like Kotlin's compareTo.
 */
internal fun Twin<*>.compareTo(other: Twin<*>): IntReference {
    val descriptor = descriptor()

    return BuiltinType.Int { block ->
        leavesOf(this).asReversed().forEach { it.operand.emit(block) }
        leavesOf(other).asReversed().forEach { it.operand.emit(block) }
        block.addInstruction { OrderedComparisonOperationInstruction(descriptor.modelKey) }
    }
}

/**
 * Ranks the list of keys of this model on the stack, so that the server orders them by their
 * first leaf.
 */
internal fun Twin<*>.rank(block: Block<*>, optional: Boolean) {
    val descriptor = descriptor()
    block.addInstruction { RankOrderedListInstruction(descriptor.modelKey, optional) }
}
