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

import remex.client.compiler.Label
import remex.client.compiler.variable.LocalVariable
import remex.internal.instruction.ToJumpInstruction

/**
 * A lambda a program defines once, like val listener: ... by Lambda { ... }. Every call passing it
 * gets that lambda, so the server gets the same function, like to remove a listener it added.
 * Its values are known only once a call takes it, so its body compiles where it is first passed.
 * The definition jumps there to create it, then back.
 */
internal class LambdaDefinition(
    val lambda: Function<*>,
    private val variable: LocalVariable<*>,
    private val defined: Label
) {

    private var created: Label? = null
    private var task: Task? = null

    /**
     * Where the definition jumps: to the creation once a call compiled it, otherwise on.
     */
    val target: Label
        get() = created ?: defined

    /**
     * Pushes the lambda for a call, compiling it at the first one. A lambda compiled for a suspend
     * call may suspend, so a call taking one that is not suspend refuses it.
     */
    fun emit(block: Block<*>, suspend: Boolean, create: (Block<*>) -> Task) {
        val task = task ?: compile(block, create)

        check(suspend || !task.suspends) {
            "Lambda '${variable.name}' suspends, so a function taking a lambda that is not " +
                    "suspend cannot take it"
        }

        variable.emit(block)
    }

    // Only the definition reaches the creation, which the call jumps over.
    private fun compile(block: Block<*>, create: (Block<*>) -> Task): Task {
        val skip = block.label("${variable.name}_skip")
        block.addInstruction { ToJumpInstruction(skip.index) }

        created = block.label("${variable.name}_create", place = true)
        val task = create(block)

        variable.store(block)
        block.addInstruction { ToJumpInstruction(defined.index) }
        skip.place()

        this.task = task
        return task
    }
}
