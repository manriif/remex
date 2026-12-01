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
