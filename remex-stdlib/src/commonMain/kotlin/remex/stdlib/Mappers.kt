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
package remex.stdlib

import remex.adapter.Mapper
import kotlin.time.Duration
import kotlin.time.Duration.Companion.nanoseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.DurationUnit
import kotlin.time.Instant
import kotlin.uuid.Uuid

///////////////////////////////////////////////////////////////////////////
// Unsigned
///////////////////////////////////////////////////////////////////////////

// An unsigned number travels as the smallest signed type that holds every value, or as its text
// for an ULong, so its transfer reads and compares like it.

/**
 * Maps an `UByte` to the `Short` of the same value.
 */
public object UByteMapper : Mapper<UByte, Short> {

    override fun map(value: UByte): Short = value.toShort()

    override fun unmap(transfer: Short): UByte = transfer.toUByte()
}

/**
 * Maps an `UShort` to the `Int` of the same value.
 */
public object UShortMapper : Mapper<UShort, Int> {

    override fun map(value: UShort): Int = value.toInt()

    override fun unmap(transfer: Int): UShort = transfer.toUShort()
}

/**
 * Maps an `UInt` to the `Long` of the same value.
 */
public object UIntMapper : Mapper<UInt, Long> {

    override fun map(value: UInt): Long = value.toLong()

    override fun unmap(transfer: Long): UInt = transfer.toUInt()
}

/**
 * Maps an `ULong` to its decimal text, since no signed type holds every value.
 */
public object ULongMapper : Mapper<ULong, String> {

    override fun map(value: ULong): String = value.toString()

    override fun unmap(transfer: String): ULong = transfer.toULong()
}

///////////////////////////////////////////////////////////////////////////
// Duration
///////////////////////////////////////////////////////////////////////////

/**
 * Maps a `Duration` to its seconds and nanoseconds.
 */
public object DurationMapper : Mapper<Duration, DurationParts> {

    override fun map(value: Duration): DurationParts = value.toComponents { seconds, nanoseconds ->
        DurationParts(seconds, nanoseconds)
    }

    override fun unmap(transfer: DurationParts): Duration =
        transfer.seconds.seconds + transfer.nanoseconds.nanoseconds
}

/**
 * Maps a `DurationUnit` to a code of its own, so that the wire does not depend on the order of the
 * entries. A code never changes once released.
 */
public object DurationUnitMapper : Mapper<DurationUnit, Int> {

    private val Codes = mapOf(
        DurationUnit.NANOSECONDS to 0,
        DurationUnit.MICROSECONDS to 1,
        DurationUnit.MILLISECONDS to 2,
        DurationUnit.SECONDS to 3,
        DurationUnit.MINUTES to 4,
        DurationUnit.HOURS to 5,
        DurationUnit.DAYS to 6
    )

    private val Units = Codes.entries.associate { [unit, code] -> code to unit }

    override fun map(value: DurationUnit): Int = Codes.getValue(value)

    override fun unmap(transfer: Int): DurationUnit = Units[transfer]
        ?: throw kotlin.IllegalArgumentException("Unknown duration unit $transfer")
}

///////////////////////////////////////////////////////////////////////////
// Instant
///////////////////////////////////////////////////////////////////////////

/**
 * Maps an `Instant` to its seconds from the epoch and the nanoseconds of its second.
 */
public object InstantMapper : Mapper<Instant, InstantParts> {

    override fun map(value: Instant): InstantParts =
        InstantParts(value.epochSeconds, value.nanosecondsOfSecond)

    override fun unmap(transfer: InstantParts): Instant =
        Instant.fromEpochSeconds(transfer.epochSeconds, transfer.nanosecondsOfSecond)
}

///////////////////////////////////////////////////////////////////////////
// Uuid
///////////////////////////////////////////////////////////////////////////

/**
 * Maps a `Uuid` to its two halves.
 */
public object UuidMapper : Mapper<Uuid, UuidParts> {

    override fun map(value: Uuid): UuidParts =
        value.toLongs { mostSignificantBits, leastSignificantBits ->
            UuidParts(mostSignificantBits, leastSignificantBits)
        }

    override fun unmap(transfer: UuidParts): Uuid =
        Uuid.fromLongs(transfer.mostSignificantBits, transfer.leastSignificantBits)
}

///////////////////////////////////////////////////////////////////////////
// Regex
///////////////////////////////////////////////////////////////////////////

/**
 * Maps a `Regex` to its pattern and its options.
 */
public object RegexMapper : Mapper<Regex, RegexParts> {

    override fun map(value: Regex): RegexParts {
        val options = value.options.fold(0) { flags, option ->
            flags or (1 shl RegexOptionMapper.map(option))
        }

        return RegexParts(value.pattern, options)
    }

    override fun unmap(transfer: RegexParts): Regex {
        val options = RegexOptionMapper.Codes.values
            .filter { transfer.options and (1 shl it) != 0 }
            .mapTo(mutableSetOf(), RegexOptionMapper::unmap)

        return Regex(transfer.pattern, options)
    }
}

/**
 * Maps a `RegexOption` to a code of its own, the bit of the option among the options of a regex.
 * The JVM has options that the others lack, so the entries differ between platforms, and an
 * option goes by its name. A code never changes once released.
 */
public object RegexOptionMapper : Mapper<RegexOption, Int> {

    /**
     * The code of each option, by name.
     */
    internal val Codes = mapOf(
        "IGNORE_CASE" to 0,
        "MULTILINE" to 1,
        "LITERAL" to 2,
        "UNIX_LINES" to 3,
        "COMMENTS" to 4,
        "DOT_MATCHES_ALL" to 5,
        "CANON_EQ" to 6
    )

    private val Names = Codes.entries.associate { [name, code] -> code to name }

    override fun map(value: RegexOption): Int = Codes[value.name]
        ?: throw kotlin.IllegalArgumentException("Unknown regex option ${value.name}")

    override fun unmap(transfer: Int): RegexOption {
        val name = Names[transfer]

        return RegexOption.entries.firstOrNull { it.name == name }
            ?: throw kotlin.IllegalArgumentException("Unknown regex option $transfer")
    }
}