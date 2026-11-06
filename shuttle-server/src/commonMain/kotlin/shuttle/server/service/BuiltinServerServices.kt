package shuttle.server.service

import kotlin.math.absoluteValue
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.math.sign
import kotlin.math.withSign
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.microseconds
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.nanoseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.DurationUnit
import kotlin.time.Instant
import kotlin.time.toDuration
import kotlin.uuid.Uuid
import shuttle.annotation.ServerEnvironment
import shuttle.annotation.ServerService
import shuttle.fault.ArithmeticException
import shuttle.fault.AssertionError
import shuttle.fault.CharacterCodingException
import shuttle.fault.ClassCastException
import shuttle.fault.ConcurrentModificationException
import shuttle.fault.Error
import shuttle.fault.Exception
import shuttle.fault.IllegalArgumentException
import shuttle.fault.IllegalStateException
import shuttle.fault.IndexOutOfBoundsException
import shuttle.fault.NoSuchElementException
import shuttle.fault.NotImplementedError
import shuttle.fault.NullPointerException
import shuttle.fault.NumberFormatException
import shuttle.fault.RuntimeException
import shuttle.fault.Throwable
import shuttle.fault.UnsupportedOperationException
import shuttle.model.NullableCharModel
import shuttle.model.NullableDoubleModel
import shuttle.model.NullableIntModel
import shuttle.model.NullableLongModel
import shuttle.server.service.ServerServiceRegistrarImpl.Companion.install
import shuttle.service.CORE_SERVICE
import shuttle.service.CoreService

// The core service is injected into every environment.
@ServerEnvironment(CoreServerService::class)
internal interface BuiltinServerEnvironment

internal val BuiltinServices = BuiltinServerEnvironment(CoreServerService()).install(mutableMapOf())

// The fault fallback of every session.
internal val BuiltinCoreService = checkNotNull(BuiltinServices[CORE_SERVICE]) {
    "Core service not found"
}

///////////////////////////////////////////////////////////////////////////
// Core
///////////////////////////////////////////////////////////////////////////

@ServerService(CoreService::class)
internal class CoreServerService {

    ///////////////////////////////////////////////////////////////////////////
    // Faults
    ///////////////////////////////////////////////////////////////////////////

    override fun throwable(throwable: kotlin.Throwable): Throwable =
        Throwable(throwable.message)

    override fun error(throwable: kotlin.Throwable): Error? =
        (throwable as? kotlin.Error)?.let { Error(it.message) }

    override fun assertionError(throwable: kotlin.Throwable): AssertionError? =
        (throwable as? kotlin.AssertionError)?.let { AssertionError(it.message) }

    override fun notImplementedError(throwable: kotlin.Throwable): NotImplementedError? =
        (throwable as? kotlin.NotImplementedError)?.let { NotImplementedError(it.message) }

    override fun exception(throwable: kotlin.Throwable): Exception? =
        (throwable as? kotlin.Exception)?.let { Exception(it.message) }

    override fun characterCodingException(throwable: kotlin.Throwable): CharacterCodingException? =
        (throwable as? kotlin.text.CharacterCodingException)?.let { exception ->
            CharacterCodingException(exception.message)
        }

    override fun runtimeException(throwable: kotlin.Throwable): RuntimeException? =
        (throwable as? kotlin.RuntimeException)?.let { RuntimeException(it.message) }

    override fun arithmeticException(throwable: kotlin.Throwable): ArithmeticException? =
        (throwable as? kotlin.ArithmeticException)?.let { ArithmeticException(it.message) }

    override fun classCastException(throwable: kotlin.Throwable): ClassCastException? =
        (throwable as? kotlin.ClassCastException)?.let { ClassCastException(it.message) }

    override fun concurrentModificationException(
        throwable: kotlin.Throwable
    ): ConcurrentModificationException? =
        (throwable as? kotlin.ConcurrentModificationException)?.let { exception ->
            ConcurrentModificationException(exception.message)
        }

    override fun illegalArgumentException(throwable: kotlin.Throwable): IllegalArgumentException? =
        (throwable as? kotlin.IllegalArgumentException)?.let { exception ->
            IllegalArgumentException(exception.message)
        }

    override fun numberFormatException(throwable: kotlin.Throwable): NumberFormatException? =
        (throwable as? kotlin.NumberFormatException)?.let { NumberFormatException(it.message) }

    override fun illegalStateException(throwable: kotlin.Throwable): IllegalStateException? =
        (throwable as? kotlin.IllegalStateException)?.let { IllegalStateException(it.message) }

    override fun indexOutOfBoundsException(
        throwable: kotlin.Throwable
    ): IndexOutOfBoundsException? =
        (throwable as? kotlin.IndexOutOfBoundsException)?.let { exception ->
            IndexOutOfBoundsException(exception.message)
        }

    override fun noSuchElementException(throwable: kotlin.Throwable): NoSuchElementException? =
        (throwable as? kotlin.NoSuchElementException)?.let { NoSuchElementException(it.message) }

    override fun nullPointerException(throwable: kotlin.Throwable): NullPointerException? =
        (throwable as? kotlin.NullPointerException)?.let { NullPointerException(it.message) }

    override fun unsupportedOperationException(
        throwable: kotlin.Throwable
    ): UnsupportedOperationException? =
        (throwable as? kotlin.UnsupportedOperationException)?.let { exception ->
            UnsupportedOperationException(exception.message)
        }

    ///////////////////////////////////////////////////////////////////////////
    // Int
    ///////////////////////////////////////////////////////////////////////////

    override fun countOneBits(value: Int): Int = value.countOneBits()

    override fun countLeadingZeroBits(value: Int): Int = value.countLeadingZeroBits()

    override fun countTrailingZeroBits(value: Int): Int = value.countTrailingZeroBits()

    override fun takeHighestOneBit(value: Int): Int = value.takeHighestOneBit()

    override fun takeLowestOneBit(value: Int): Int = value.takeLowestOneBit()

    override fun absoluteValue(value: Int): Int = value.absoluteValue

    override fun sign(value: Int): Int = value.sign

    override fun coerceAtLeast(value: Int, other: Int): Int = value.coerceAtLeast(other)

    override fun coerceAtMost(value: Int, other: Int): Int = value.coerceAtMost(other)

    override fun coerceIn(value: Int, minimumValue: Int, maximumValue: Int): Int =
        value.coerceIn(minimumValue, maximumValue)

    override fun mod(value: Int, other: Int): Int = value.mod(other)

    override fun floorDiv(value: Int, other: Int): Int = value.floorDiv(other)

    override fun rotateLeft(value: Int, other: Int): Int = value.rotateLeft(other)

    override fun rotateRight(value: Int, other: Int): Int = value.rotateRight(other)

    override fun toString(value: Int, other: Int): String = value.toString(other)

    ///////////////////////////////////////////////////////////////////////////
    // Long
    ///////////////////////////////////////////////////////////////////////////

    override fun countOneBits(value: Long): Int = value.countOneBits()

    override fun countLeadingZeroBits(value: Long): Int = value.countLeadingZeroBits()

    override fun countTrailingZeroBits(value: Long): Int = value.countTrailingZeroBits()

    override fun takeHighestOneBit(value: Long): Long = value.takeHighestOneBit()

    override fun takeLowestOneBit(value: Long): Long = value.takeLowestOneBit()

    override fun absoluteValue(value: Long): Long = value.absoluteValue

    override fun sign(value: Long): Int = value.sign

    override fun coerceAtLeast(value: Long, other: Long): Long = value.coerceAtLeast(other)

    override fun coerceAtMost(value: Long, other: Long): Long = value.coerceAtMost(other)

    override fun coerceIn(value: Long, minimumValue: Long, maximumValue: Long): Long =
        value.coerceIn(minimumValue, maximumValue)

    override fun mod(value: Long, other: Long): Long = value.mod(other)

    override fun floorDiv(value: Long, other: Long): Long = value.floorDiv(other)

    override fun rotateLeft(value: Long, other: Int): Long = value.rotateLeft(other)

    override fun rotateRight(value: Long, other: Int): Long = value.rotateRight(other)

    override fun toString(value: Long, other: Int): String = value.toString(other)

    ///////////////////////////////////////////////////////////////////////////
    // Float
    ///////////////////////////////////////////////////////////////////////////

    override fun absoluteValue(value: Float): Float = value.absoluteValue

    override fun sign(value: Float): Float = value.sign

    override fun isNaN(value: Float): Boolean = value.isNaN()

    override fun isInfinite(value: Float): Boolean = value.isInfinite()

    override fun isFinite(value: Float): Boolean = value.isFinite()

    override fun roundToInt(value: Float): Int = value.roundToInt()

    override fun roundToLong(value: Float): Long = value.roundToLong()

    override fun pow(value: Float, other: Float): Float = value.pow(other)

    override fun pow(value: Float, other: Int): Float = value.pow(other)

    override fun withSign(value: Float, other: Float): Float = value.withSign(other)

    override fun withSign(value: Float, other: Int): Float = value.withSign(other)

    override fun coerceAtLeast(value: Float, other: Float): Float = value.coerceAtLeast(other)

    override fun coerceAtMost(value: Float, other: Float): Float = value.coerceAtMost(other)

    override fun coerceIn(value: Float, minimumValue: Float, maximumValue: Float): Float =
        value.coerceIn(minimumValue, maximumValue)

    ///////////////////////////////////////////////////////////////////////////
    // Double
    ///////////////////////////////////////////////////////////////////////////

    override fun absoluteValue(value: Double): Double = value.absoluteValue

    override fun sign(value: Double): Double = value.sign

    override fun isNaN(value: Double): Boolean = value.isNaN()

    override fun isInfinite(value: Double): Boolean = value.isInfinite()

    override fun isFinite(value: Double): Boolean = value.isFinite()

    override fun roundToInt(value: Double): Int = value.roundToInt()

    override fun roundToLong(value: Double): Long = value.roundToLong()

    override fun pow(value: Double, other: Double): Double = value.pow(other)

    override fun pow(value: Double, other: Int): Double = value.pow(other)

    override fun withSign(value: Double, other: Double): Double = value.withSign(other)

    override fun withSign(value: Double, other: Int): Double = value.withSign(other)

    override fun coerceAtLeast(value: Double, other: Double): Double = value.coerceAtLeast(other)

    override fun coerceAtMost(value: Double, other: Double): Double = value.coerceAtMost(other)

    override fun coerceIn(value: Double, minimumValue: Double, maximumValue: Double): Double =
        value.coerceIn(minimumValue, maximumValue)

    ///////////////////////////////////////////////////////////////////////////
    // Char
    ///////////////////////////////////////////////////////////////////////////

    override fun isDigit(value: Char): Boolean = value.isDigit()

    override fun isLetter(value: Char): Boolean = value.isLetter()

    override fun isLetterOrDigit(value: Char): Boolean = value.isLetterOrDigit()

    override fun isWhitespace(value: Char): Boolean = value.isWhitespace()

    override fun isUpperCase(value: Char): Boolean = value.isUpperCase()

    override fun isLowerCase(value: Char): Boolean = value.isLowerCase()

    override fun uppercaseChar(value: Char): Char = value.uppercaseChar()

    override fun lowercaseChar(value: Char): Char = value.lowercaseChar()

    override fun uppercase(value: Char): String = value.uppercase()

    override fun lowercase(value: Char): String = value.lowercase()

    override fun digitToInt(value: Char): Int = value.digitToInt()

    override fun digitToIntOrNull(value: Char): NullableIntModel =
        NullableIntModel(value.digitToIntOrNull())

    ///////////////////////////////////////////////////////////////////////////
    // String
    ///////////////////////////////////////////////////////////////////////////

    override fun lowercase(value: String): String = value.lowercase()

    override fun uppercase(value: String): String = value.uppercase()

    override fun trim(value: String): String = value.trim()

    override fun trimStart(value: String): String = value.trimStart()

    override fun trimEnd(value: String): String = value.trimEnd()

    override fun reversed(value: String): String = value.reversed()

    override fun isBlank(value: String): Boolean = value.isBlank()

    override fun isNotBlank(value: String): Boolean = value.isNotBlank()

    override fun first(value: String): Char = value.first()

    override fun last(value: String): Char = value.last()

    override fun firstOrNull(value: String): NullableCharModel =
        NullableCharModel(value.firstOrNull())

    override fun lastOrNull(value: String): NullableCharModel =
        NullableCharModel(value.lastOrNull())

    override fun substring(value: String, other: Int): String = value.substring(other)

    override fun substring(value: String, startIndex: Int, endIndex: Int): String =
        value.substring(startIndex, endIndex)

    override fun take(value: String, other: Int): String = value.take(other)

    override fun drop(value: String, other: Int): String = value.drop(other)

    override fun takeLast(value: String, other: Int): String = value.takeLast(other)

    override fun dropLast(value: String, other: Int): String = value.dropLast(other)

    override fun repeat(value: String, other: Int): String = value.repeat(other)

    override fun indexOf(value: String, other: String): Int = value.indexOf(other)

    override fun indexOf(value: String, other: Char): Int = value.indexOf(other)

    override fun lastIndexOf(value: String, other: String): Int = value.lastIndexOf(other)

    override fun lastIndexOf(value: String, other: Char): Int = value.lastIndexOf(other)

    override fun removePrefix(value: String, other: String): String = value.removePrefix(other)

    override fun removeSuffix(value: String, other: String): String = value.removeSuffix(other)

    override fun replace(value: String, oldValue: String, newValue: String): String =
        value.replace(oldValue, newValue)

    override fun padStart(value: String, length: Int, padChar: Char): String =
        value.padStart(length, padChar)

    override fun padEnd(value: String, length: Int, padChar: Char): String =
        value.padEnd(length, padChar)

    override fun toIntOrNull(value: String): NullableIntModel =
        NullableIntModel(value.toIntOrNull())

    override fun toLongOrNull(value: String): NullableLongModel =
        NullableLongModel(value.toLongOrNull())

    override fun toDoubleOrNull(value: String): NullableDoubleModel =
        NullableDoubleModel(value.toDoubleOrNull())

    override fun encodeToByteArray(value: String): ByteArray = value.encodeToByteArray()

    ///////////////////////////////////////////////////////////////////////////
    // ByteArray
    ///////////////////////////////////////////////////////////////////////////

    override fun copyOfRange(value: ByteArray, fromIndex: Int, toIndex: Int): ByteArray =
        value.copyOfRange(fromIndex, toIndex)

    override fun contentEquals(value: ByteArray, other: ByteArray): Boolean =
        value.contentEquals(other)

    override fun plus(value: ByteArray, other: ByteArray): ByteArray = value + other

    override fun decodeToString(value: ByteArray): String = value.decodeToString()

    ///////////////////////////////////////////////////////////////////////////
    // Duration
    ///////////////////////////////////////////////////////////////////////////

    override fun nanoseconds(value: Int): Duration = value.nanoseconds

    override fun microseconds(value: Int): Duration = value.microseconds

    override fun milliseconds(value: Int): Duration = value.milliseconds

    override fun seconds(value: Int): Duration = value.seconds

    override fun minutes(value: Int): Duration = value.minutes

    override fun hours(value: Int): Duration = value.hours

    override fun days(value: Int): Duration = value.days

    override fun toDuration(value: Int, unit: DurationUnit): Duration = value.toDuration(unit)

    override fun nanoseconds(value: Long): Duration = value.nanoseconds

    override fun microseconds(value: Long): Duration = value.microseconds

    override fun milliseconds(value: Long): Duration = value.milliseconds

    override fun seconds(value: Long): Duration = value.seconds

    override fun minutes(value: Long): Duration = value.minutes

    override fun hours(value: Long): Duration = value.hours

    override fun days(value: Long): Duration = value.days

    override fun toDuration(value: Long, unit: DurationUnit): Duration = value.toDuration(unit)

    override fun nanoseconds(value: Double): Duration = value.nanoseconds

    override fun microseconds(value: Double): Duration = value.microseconds

    override fun milliseconds(value: Double): Duration = value.milliseconds

    override fun seconds(value: Double): Duration = value.seconds

    override fun minutes(value: Double): Duration = value.minutes

    override fun hours(value: Double): Duration = value.hours

    override fun days(value: Double): Duration = value.days

    override fun toDuration(value: Double, unit: DurationUnit): Duration = value.toDuration(unit)

    ///////////////////////////////////////////////////////////////////////////
    // Instant
    ///////////////////////////////////////////////////////////////////////////

    override fun fromEpochSeconds(epochSeconds: Long, nanosecondAdjustment: Int): Instant =
        Instant.fromEpochSeconds(epochSeconds, nanosecondAdjustment)

    override fun fromEpochMilliseconds(value: Long): Instant = Instant.fromEpochMilliseconds(value)

    override fun now(): Instant = Clock.System.now()

    ///////////////////////////////////////////////////////////////////////////
    // Uuid
    ///////////////////////////////////////////////////////////////////////////

    override fun parse(value: String): Uuid = Uuid.parse(value)

    override fun fromLongs(mostSignificantBits: Long, leastSignificantBits: Long): Uuid =
        Uuid.fromLongs(mostSignificantBits, leastSignificantBits)

    override fun random(): Uuid = Uuid.random()
}
