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

    override fun map(value: Duration): DurationParts =
        value.toComponents { seconds, nanoseconds -> DurationParts(seconds, nanoseconds) }

    override fun unmap(transfer: DurationParts): Duration =
        transfer.seconds.seconds + transfer.nanoseconds.nanoseconds
}

/**
 * Maps a `DurationUnit` to a fixed code, its position in the list of units, so that the wire does
 * not depend on the order of the entries.
 */
public object DurationUnitMapper : Mapper<DurationUnit, Int> {

    private val Units = listOf(
        DurationUnit.NANOSECONDS,
        DurationUnit.MICROSECONDS,
        DurationUnit.MILLISECONDS,
        DurationUnit.SECONDS,
        DurationUnit.MINUTES,
        DurationUnit.HOURS,
        DurationUnit.DAYS
    )

    override fun map(value: DurationUnit): Int = Units.indexOf(value)

    override fun unmap(transfer: Int): DurationUnit = Units.getOrNull(transfer)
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
        val options = RegexOptionMapper.Names.indices
            .filter { code -> transfer.options and (1 shl code) != 0 }
            .mapTo(mutableSetOf(), RegexOptionMapper::unmap)

        return Regex(transfer.pattern, options)
    }
}

/**
 * Maps a `RegexOption` to a fixed code, its position in the list of the options of every
 * platform. The JVM has options that the others lack, so the entries differ between platforms.
 */
public object RegexOptionMapper : Mapper<RegexOption, Int> {

    internal val Names = listOf(
        "IGNORE_CASE",
        "MULTILINE",
        "LITERAL",
        "UNIX_LINES",
        "COMMENTS",
        "DOT_MATCHES_ALL",
        "CANON_EQ"
    )

    override fun map(value: RegexOption): Int = Names.indexOf(value.name).takeIf { it >= 0 }
        ?: throw kotlin.IllegalArgumentException("Unknown regex option ${value.name}")

    override fun unmap(transfer: Int): RegexOption {
        val name = Names.getOrNull(transfer)

        return RegexOption.entries.firstOrNull { it.name == name }
            ?: throw kotlin.IllegalArgumentException("Unknown regex option $transfer")
    }
}