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

import remex.client.compiler.reference.BuiltinType
import remex.client.compiler.reference.CompositeReferenceImpl
import remex.client.compiler.reference.ReferenceInternal.Companion.referenceImpl
import remex.client.compiler.reference.mapLeaves
import remex.client.compiler.variable.LocalVariable
import remex.client.dsl.BlockScope
import remex.client.dsl.TimedValue
import remex.internal.instruction.DelayDurationTimeInstruction
import remex.internal.instruction.DelayTimeInstruction
import remex.internal.instruction.ElapsedTimeInstruction
import remex.internal.instruction.MarkTimeInstruction
import remex.internal.value.ValueType
import remex.reference.CompositeReference
import remex.reference.LongReference
import remex.stdlib.DurationMapper
import remex.stdlib.DurationParts
import kotlin.time.Duration

/**
 * Durations a block scope measures, and the delays it waits.
 */
internal interface TimeScopeImpl<R : Any> : ScopeContext<R>, BlockScope<R> {

    // The body runs in place, like an inline lambda.
    override fun MeasureTime(
        body: BlockScope<R>.() -> Unit
    ): CompositeReference<Duration, DurationMapper> = notClosed {
        val mark = markTime()
        body()
        elapsed(mark)
    }

    // The value is kept as it is when the body ends.
    override fun <T> MeasureTimedValue(
        body: BlockScope<R>.() -> T
    ): TimedValue<T> = notClosed {
        val mark = markTime()

        val value = body().mapLeaves { leaf ->
            val variables = scopeBlock.variables
            val variable = variables.createLocal("value", leaf.valueType, temporary = true)

            leaf.operand.emit(scopeBlock)
            variable.store(scopeBlock)

            variable
        }

        TimedValue(value, elapsed(mark))
    }

    override fun Delay(timeMillis: LongReference) = notClosed {
        timeMillis.referenceImpl.operand.emit(scopeBlock)
        scopeBlock.addInstruction(DelayTimeInstruction)
    }

    override fun Delay(duration: CompositeReference<Duration, DurationMapper>) = notClosed {
        emitDuration(duration)
        scopeBlock.addInstruction(DelayDurationTimeInstruction)
    }

    private fun markTime(): LocalVariable<*> {
        val mark = scopeBlock.variables.createLocal("mark", ValueType.OfTimeMark, temporary = true)

        scopeBlock.addInstruction(MarkTimeInstruction)
        mark.store(scopeBlock)

        return mark
    }

    // The elapsed time comes as the leaves of its transfer: the seconds, then the nanoseconds.
    private fun elapsed(mark: LocalVariable<*>): CompositeReference<Duration, DurationMapper> {
        val variables = scopeBlock.variables
        val seconds = variables.createLocal("seconds", ValueType.OfLong, temporary = true)
        val nanoseconds = variables.createLocal("nanoseconds", ValueType.OfInt, temporary = true)

        mark.emit(scopeBlock)
        scopeBlock.addInstruction(ElapsedTimeInstruction)
        nanoseconds.store(scopeBlock)
        seconds.store(scopeBlock)

        val transfer = DurationParts.Reference(
            seconds = BuiltinType.Long(seconds),
            nanoseconds = BuiltinType.Int(nanoseconds)
        )

        return CompositeReferenceImpl(transfer, DurationMapper)
    }
}
