package remex.server.interpreter

/**
 * The invocation whose program runs on the calling thread, set where something reads it. A
 * function that the program calls spends from its budget when its instructions are limited. A
 * lambda that the program calls in turn runs in place when the thread runs the program off its
 * dispatcher, in the body of a lambda, or runs one of its events once it ended.
 */
internal expect var RunningInvocation: Invocation?

// A search compares at most this many chars before it spends, a few milliseconds of work.
private const val FREE_SEARCH = 1 shl 24

// A text spends an instruction each time it is read this many times.
private const val READS_PER_INSTRUCTION = 16

/**
 * The text that a regex reads. It spends the instructions of the invocation as it goes, so a
 * pattern that backtracks stops at the budget, like a loop.
 */
internal fun Invocation?.matched(text: String): CharSequence =
    if (this != null && limited) SpendingText(text, this) else text

/**
 * The text that a search for a pattern of [length] chars reads. A search compares up to the
 * length of the text times the length of the pattern, so a long one spends as it goes.
 */
internal fun Invocation?.searched(text: String, length: Int): CharSequence = when {
    this == null || !limited -> text
    text.length.toLong() * length <= FREE_SEARCH -> text
    else -> SpendingText(text, this)
}

// Kotlin reads it like any char sequence, its regexes and searches included, except the regexes
// of JS, which take the whole string.
private class SpendingText(
    private val text: String,
    private val invocation: Invocation
) : CharSequence {

    private var reads = 0

    override val length: Int
        get() = text.length

    override fun get(index: Int): Char {
        if (++reads == READS_PER_INSTRUCTION) {
            reads = 0
            invocation.spend()
        }

        return text[index]
    }

    override fun subSequence(startIndex: Int, endIndex: Int): CharSequence =
        text.subSequence(startIndex, endIndex)

    override fun toString(): String = text
}
