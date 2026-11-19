package shuttle.client.compiler.block

import shuttle.client.compiler.reference.BuiltinType
import shuttle.client.compiler.reference.CompositeReferenceImpl
import shuttle.client.compiler.reference.ReferenceInternal.Companion.referenceImpl
import shuttle.client.compiler.reference.mapLeaves
import shuttle.client.compiler.variable.LocalVariable
import shuttle.client.dsl.BlockScope
import shuttle.client.dsl.TimedValue
import shuttle.internal.instruction.DelayDurationTimeInstruction
import shuttle.internal.instruction.DelayTimeInstruction
import shuttle.internal.instruction.ElapsedTimeInstruction
import shuttle.internal.instruction.MarkTimeInstruction
import shuttle.internal.value.ValueType
import shuttle.reference.CompositeReference
import shuttle.reference.LongReference
import shuttle.stdlib.DurationMapper
import shuttle.stdlib.DurationParts
import kotlin.time.Duration

// Durations a block scope measures, and the delays it waits.
internal interface TimeScopeImpl<R : Any> : ScopeContext<R> {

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

        val transfer = DurationParts.Transfer(
            seconds = BuiltinType.Long(seconds),
            nanoseconds = BuiltinType.Int(nanoseconds)
        )

        return CompositeReferenceImpl(transfer, DurationMapper)
    }
}
