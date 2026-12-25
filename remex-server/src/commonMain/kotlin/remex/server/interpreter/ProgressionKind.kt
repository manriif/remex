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

import remex.server.interpreter.RuntimeValue.OfBoolean
import remex.server.interpreter.RuntimeValue.OfChar
import remex.server.interpreter.RuntimeValue.OfInt
import remex.server.interpreter.RuntimeValue.OfLong

/**
 * The progression instructions, built with Kotlin's own progressions.
 * A step that is not positive throws IllegalArgumentException, like Kotlin step.
 */
internal enum class ProgressionKind {

    To {

        override fun ints(start: Int, end: Int, step: Int) = start..end step step

        override fun longs(start: Long, end: Long, step: Long) = start..end step step

        override fun chars(start: Char, end: Char, step: Int) = start..end step step
    },

    Until {

        override fun ints(start: Int, end: Int, step: Int) = start until end step step

        override fun longs(start: Long, end: Long, step: Long) = start until end step step

        override fun chars(start: Char, end: Char, step: Int) = start until end step step
    },

    DownTo {

        override fun ints(start: Int, end: Int, step: Int) = start downTo end step step

        override fun longs(start: Long, end: Long, step: Long) = start downTo end step step

        override fun chars(start: Char, end: Char, step: Int) = start downTo end step step
    };

    abstract fun ints(start: Int, end: Int, step: Int): IntProgression

    abstract fun longs(start: Long, end: Long, step: Long): LongProgression

    abstract fun chars(start: Char, end: Char, step: Int): CharProgression

    /**
     * Whether the progression is empty, then its last element.
     */
    fun evaluate(start: RuntimeValue, end: RuntimeValue, step: RuntimeValue): List<RuntimeValue> =
        when (start) {
            is OfInt -> {
                val progression = ints(start.value, end.asInt(), step.asInt())
                listOf(OfBoolean(progression.isEmpty()), OfInt(progression.last))
            }

            is OfLong -> {
                val progression = longs(start.value, end.asLong(), step.asLong())
                listOf(OfBoolean(progression.isEmpty()), OfLong(progression.last))
            }

            is OfChar -> {
                val progression = chars(start.value, end.asChar(), step.asInt())
                listOf(OfBoolean(progression.isEmpty()), OfChar(progression.last))
            }

            else -> invalid("${start::class.simpleName} has no progression")
        }
}
