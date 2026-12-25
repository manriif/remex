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
package remex.internal.bytecode

/**
 * The symbols of a program, for its debug output: the labels of its instructions, its constants and
 * its locals.
 */
public class Symbols(
    private val instructions: Map<Int, List<Symbol>>,
    private val constants: List<Symbol>,
    private val locals: List<Symbol>
) {

    /**
     * The labels placed at the instruction index, empty when there is none.
     */
    public fun instruction(index: Int): List<Symbol> = instructions[index].orEmpty()

    /**
     * Returns the symbol of the constant at [index], if any.
     */
    public fun constant(index: Int): Symbol? = constants.getOrNull(index)

    /**
     * Returns the symbol of the local at [index], if any.
     */
    public fun local(index: Int): Symbol? = locals.getOrNull(index)
}
