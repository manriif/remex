package shuttle.server.service

import kotlin.io.encoding.Base64
import kotlin.math.absoluteValue
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.math.sign
import kotlin.math.withSign
import kotlin.random.Random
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
import kotlin.time.isDistantFuture
import kotlin.time.isDistantPast
import kotlin.time.toDuration
import kotlin.uuid.Uuid
import kotlinx.coroutines.flow.FlowCollector
import shuttle.annotation.ServerEnvironment
import shuttle.annotation.ServerService
import shuttle.model.NullableBooleanModel
import shuttle.model.NullableCharModel
import shuttle.model.NullableDoubleModel
import shuttle.model.NullableDurationModel
import shuttle.model.NullableFloatModel
import shuttle.model.NullableInstantModel
import shuttle.model.NullableIntModel
import shuttle.model.NullableLongModel
import shuttle.server.service.ServerServiceRegistrarImpl.Companion.install
import shuttle.service.CORE_SERVICE
import shuttle.service.CoreFaults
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
internal class CoreServerService : CoreFaults {

    ///////////////////////////////////////////////////////////////////////////
    // Math
    ///////////////////////////////////////////////////////////////////////////

    override fun sqrt(value: Double): Double = kotlin.math.sqrt(value)

    override fun cbrt(value: Double): Double = kotlin.math.cbrt(value)

    override fun exp(value: Double): Double = kotlin.math.exp(value)

    override fun ln(value: Double): Double = kotlin.math.ln(value)

    override fun log10(value: Double): Double = kotlin.math.log10(value)

    override fun log2(value: Double): Double = kotlin.math.log2(value)

    override fun sin(value: Double): Double = kotlin.math.sin(value)

    override fun cos(value: Double): Double = kotlin.math.cos(value)

    override fun tan(value: Double): Double = kotlin.math.tan(value)

    override fun asin(value: Double): Double = kotlin.math.asin(value)

    override fun acos(value: Double): Double = kotlin.math.acos(value)

    override fun atan(value: Double): Double = kotlin.math.atan(value)

    override fun floor(value: Double): Double = kotlin.math.floor(value)

    override fun ceil(value: Double): Double = kotlin.math.ceil(value)

    override fun round(value: Double): Double = kotlin.math.round(value)

    override fun truncate(value: Double): Double = kotlin.math.truncate(value)

    override fun log(value: Double, other: Double): Double = kotlin.math.log(value, other)

    override fun atan2(value: Double, other: Double): Double = kotlin.math.atan2(value, other)

    override fun hypot(value: Double, other: Double): Double = kotlin.math.hypot(value, other)

    override fun sqrt(value: Float): Float = kotlin.math.sqrt(value)

    override fun cbrt(value: Float): Float = kotlin.math.cbrt(value)

    override fun exp(value: Float): Float = kotlin.math.exp(value)

    override fun ln(value: Float): Float = kotlin.math.ln(value)

    override fun log10(value: Float): Float = kotlin.math.log10(value)

    override fun log2(value: Float): Float = kotlin.math.log2(value)

    override fun sin(value: Float): Float = kotlin.math.sin(value)

    override fun cos(value: Float): Float = kotlin.math.cos(value)

    override fun tan(value: Float): Float = kotlin.math.tan(value)

    override fun asin(value: Float): Float = kotlin.math.asin(value)

    override fun acos(value: Float): Float = kotlin.math.acos(value)

    override fun atan(value: Float): Float = kotlin.math.atan(value)

    override fun floor(value: Float): Float = kotlin.math.floor(value)

    override fun ceil(value: Float): Float = kotlin.math.ceil(value)

    override fun round(value: Float): Float = kotlin.math.round(value)

    override fun truncate(value: Float): Float = kotlin.math.truncate(value)

    override fun log(value: Float, other: Float): Float = kotlin.math.log(value, other)

    override fun atan2(value: Float, other: Float): Float = kotlin.math.atan2(value, other)

    override fun hypot(value: Float, other: Float): Float = kotlin.math.hypot(value, other)

    override fun abs(value: Int): Int = kotlin.math.abs(value)

    override fun abs(value: Long): Long = kotlin.math.abs(value)

    override fun abs(value: Float): Float = kotlin.math.abs(value)

    override fun abs(value: Double): Double = kotlin.math.abs(value)

    override fun min(value: Int, other: Int): Int = kotlin.math.min(value, other)

    override fun max(value: Int, other: Int): Int = kotlin.math.max(value, other)

    override fun min(value: Long, other: Long): Long = kotlin.math.min(value, other)

    override fun max(value: Long, other: Long): Long = kotlin.math.max(value, other)

    override fun min(value: Float, other: Float): Float = kotlin.math.min(value, other)

    override fun max(value: Float, other: Float): Float = kotlin.math.max(value, other)

    override fun min(value: Double, other: Double): Double = kotlin.math.min(value, other)

    override fun max(value: Double, other: Double): Double = kotlin.math.max(value, other)

    override fun ByteArray(value: Int): ByteArray = kotlin.ByteArray(value)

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

    override fun toHexString(value: Int): String = value.toHexString()

    override fun digitToChar(value: Int): Char = value.digitToChar()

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

    override fun toHexString(value: Long): String = value.toHexString()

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

    override fun digitToInt(value: Char, radix: Int): Int = value.digitToInt(radix)

    override fun digitToIntOrNull(value: Char, radix: Int): NullableIntModel =
        NullableIntModel(value.digitToIntOrNull(radix))

    override fun equals(value: Char, other: Char, ignoreCase: Boolean): Boolean =
        value.equals(other, ignoreCase)

    override fun titlecase(value: Char): String = value.titlecase()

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

    override fun indexOf(value: String, string: String, startIndex: Int, ignoreCase: Boolean): Int =
        value.indexOf(string, startIndex, ignoreCase)

    override fun indexOf(value: String, char: Char, startIndex: Int, ignoreCase: Boolean): Int =
        value.indexOf(char, startIndex, ignoreCase)

    override fun lastIndexOf(
        value: String,
        string: String,
        startIndex: Int,
        ignoreCase: Boolean
    ): Int = value.lastIndexOf(string, startIndex, ignoreCase)

    override fun lastIndexOf(value: String, char: Char, startIndex: Int, ignoreCase: Boolean): Int =
        value.lastIndexOf(char, startIndex, ignoreCase)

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

    override fun encodeToByteArray(
        value: String,
        startIndex: Int,
        endIndex: Int,
        throwOnInvalidSequence: Boolean
    ): ByteArray = value.encodeToByteArray(startIndex, endIndex, throwOnInvalidSequence)

    override fun equals(value: String, other: String, ignoreCase: Boolean): Boolean =
        value.equals(other, ignoreCase)

    override fun compareTo(value: String, other: String, ignoreCase: Boolean): Int =
        value.compareTo(other, ignoreCase)

    override fun substringBefore(value: String, delimiter: String): String =
        value.substringBefore(delimiter)

    override fun substringAfter(value: String, delimiter: String): String =
        value.substringAfter(delimiter)

    override fun substringBeforeLast(value: String, delimiter: String): String =
        value.substringBeforeLast(delimiter)

    override fun substringAfterLast(value: String, delimiter: String): String =
        value.substringAfterLast(delimiter)

    override fun removeSurrounding(value: String, delimiter: String): String =
        value.removeSurrounding(delimiter)

    override fun replace(value: String, oldChar: Char, newChar: Char): String =
        value.replace(oldChar, newChar)

    override fun replaceFirst(value: String, oldValue: String, newValue: String): String =
        value.replaceFirst(oldValue, newValue)

    override fun getOrNull(value: String, other: Int): NullableCharModel =
        NullableCharModel(value.getOrNull(other))

    override fun toInt(value: String): Int = value.toInt()

    override fun toLong(value: String): Long = value.toLong()

    override fun toFloat(value: String): Float = value.toFloat()

    override fun toDouble(value: String): Double = value.toDouble()

    override fun toFloatOrNull(value: String): NullableFloatModel =
        NullableFloatModel(value.toFloatOrNull())

    override fun toInt(value: String, radix: Int): Int = value.toInt(radix)

    override fun toIntOrNull(value: String, radix: Int): NullableIntModel =
        NullableIntModel(value.toIntOrNull(radix))

    override fun toLong(value: String, radix: Int): Long = value.toLong(radix)

    override fun toLongOrNull(value: String, radix: Int): NullableLongModel =
        NullableLongModel(value.toLongOrNull(radix))

    override fun toBoolean(value: String): Boolean = value.toBoolean()

    override fun toBooleanStrict(value: String): Boolean = value.toBooleanStrict()

    override fun toBooleanStrictOrNull(value: String): NullableBooleanModel =
        NullableBooleanModel(value.toBooleanStrictOrNull())

    override fun hexToInt(value: String): Int = value.hexToInt()

    override fun hexToLong(value: String): Long = value.hexToLong()

    override fun hexToByteArray(value: String): ByteArray = value.hexToByteArray()

    override fun lastIndex(value: String): Int = value.lastIndex

    override fun isNullOrEmpty(value: String?): Boolean = value.isNullOrEmpty()

    override fun isNullOrBlank(value: String?): Boolean = value.isNullOrBlank()

    override fun orEmpty(value: String?): String = value.orEmpty()

    override suspend fun splitToSequence(
        value: String,
        delimiter: String,
        collector: FlowCollector<String>
    ) {
        value.splitToSequence(delimiter).forEach { collector.emit(it) }
    }

    override suspend fun lineSequence(value: String, collector: FlowCollector<String>) {
        value.lineSequence().forEach { collector.emit(it) }
    }

    override suspend fun chunkedSequence(
        value: String,
        size: Int,
        collector: FlowCollector<String>
    ) {
        value.chunkedSequence(size).forEach { collector.emit(it) }
    }

    ///////////////////////////////////////////////////////////////////////////
    // ByteArray
    ///////////////////////////////////////////////////////////////////////////

    override fun copyOfRange(value: ByteArray, fromIndex: Int, toIndex: Int): ByteArray =
        value.copyOfRange(fromIndex, toIndex)

    override fun contentEquals(value: ByteArray, other: ByteArray): Boolean =
        value.contentEquals(other)

    override fun plus(value: ByteArray, other: ByteArray): ByteArray = value + other

    override fun decodeToString(value: ByteArray): String = value.decodeToString()

    override fun decodeToString(
        value: ByteArray,
        startIndex: Int,
        endIndex: Int,
        throwOnInvalidSequence: Boolean
    ): String = value.decodeToString(startIndex, endIndex, throwOnInvalidSequence)

    override fun copyOf(value: ByteArray): ByteArray = value.copyOf()

    override fun copyOf(value: ByteArray, newSize: Int): ByteArray = value.copyOf(newSize)

    override fun indexOf(value: ByteArray, element: Byte): Int = value.indexOf(element)

    override fun contains(value: ByteArray, element: Byte): Boolean = element in value

    override fun toHexString(value: ByteArray): String = value.toHexString()

    override fun contentToString(value: ByteArray): String = value.contentToString()

    ///////////////////////////////////////////////////////////////////////////
    // Unsigned numbers
    ///////////////////////////////////////////////////////////////////////////

    override fun plus(value: UByte, other: UByte): UInt = value + other

    override fun minus(value: UByte, other: UByte): UInt = value - other

    override fun times(value: UByte, other: UByte): UInt = value * other

    override fun div(value: UByte, other: UByte): UInt = value / other

    override fun rem(value: UByte, other: UByte): UInt = value % other

    override fun compareTo(value: UByte, other: UByte): Int = value.compareTo(other)

    override fun and(value: UByte, other: UByte): UByte = value and other

    override fun or(value: UByte, other: UByte): UByte = value or other

    override fun xor(value: UByte, other: UByte): UByte = value xor other

    override fun inv(value: UByte): UByte = value.inv()

    override fun toByte(value: UByte): Byte = value.toByte()

    override fun toShort(value: UByte): Short = value.toShort()

    override fun toInt(value: UByte): Int = value.toInt()

    override fun toLong(value: UByte): Long = value.toLong()

    override fun toDouble(value: UByte): Double = value.toDouble()

    override fun plus(value: UShort, other: UShort): UInt = value + other

    override fun minus(value: UShort, other: UShort): UInt = value - other

    override fun times(value: UShort, other: UShort): UInt = value * other

    override fun div(value: UShort, other: UShort): UInt = value / other

    override fun rem(value: UShort, other: UShort): UInt = value % other

    override fun compareTo(value: UShort, other: UShort): Int = value.compareTo(other)

    override fun and(value: UShort, other: UShort): UShort = value and other

    override fun or(value: UShort, other: UShort): UShort = value or other

    override fun xor(value: UShort, other: UShort): UShort = value xor other

    override fun inv(value: UShort): UShort = value.inv()

    override fun toByte(value: UShort): Byte = value.toByte()

    override fun toShort(value: UShort): Short = value.toShort()

    override fun toInt(value: UShort): Int = value.toInt()

    override fun toLong(value: UShort): Long = value.toLong()

    override fun toDouble(value: UShort): Double = value.toDouble()

    override fun plus(value: UInt, other: UInt): UInt = value + other

    override fun minus(value: UInt, other: UInt): UInt = value - other

    override fun times(value: UInt, other: UInt): UInt = value * other

    override fun div(value: UInt, other: UInt): UInt = value / other

    override fun rem(value: UInt, other: UInt): UInt = value % other

    override fun compareTo(value: UInt, other: UInt): Int = value.compareTo(other)

    override fun and(value: UInt, other: UInt): UInt = value and other

    override fun or(value: UInt, other: UInt): UInt = value or other

    override fun xor(value: UInt, other: UInt): UInt = value xor other

    override fun inv(value: UInt): UInt = value.inv()

    override fun shl(value: UInt, bitCount: Int): UInt = value shl bitCount

    override fun shr(value: UInt, bitCount: Int): UInt = value shr bitCount

    override fun toByte(value: UInt): Byte = value.toByte()

    override fun toShort(value: UInt): Short = value.toShort()

    override fun toInt(value: UInt): Int = value.toInt()

    override fun toLong(value: UInt): Long = value.toLong()

    override fun toDouble(value: UInt): Double = value.toDouble()

    override fun plus(value: ULong, other: ULong): ULong = value + other

    override fun minus(value: ULong, other: ULong): ULong = value - other

    override fun times(value: ULong, other: ULong): ULong = value * other

    override fun div(value: ULong, other: ULong): ULong = value / other

    override fun rem(value: ULong, other: ULong): ULong = value % other

    override fun compareTo(value: ULong, other: ULong): Int = value.compareTo(other)

    override fun and(value: ULong, other: ULong): ULong = value and other

    override fun or(value: ULong, other: ULong): ULong = value or other

    override fun xor(value: ULong, other: ULong): ULong = value xor other

    override fun inv(value: ULong): ULong = value.inv()

    override fun shl(value: ULong, bitCount: Int): ULong = value shl bitCount

    override fun shr(value: ULong, bitCount: Int): ULong = value shr bitCount

    override fun toByte(value: ULong): Byte = value.toByte()

    override fun toShort(value: ULong): Short = value.toShort()

    override fun toInt(value: ULong): Int = value.toInt()

    override fun toLong(value: ULong): Long = value.toLong()

    override fun toDouble(value: ULong): Double = value.toDouble()

    override fun toUByte(value: Int): UByte = value.toUByte()

    override fun toUShort(value: Int): UShort = value.toUShort()

    override fun toUInt(value: Int): UInt = value.toUInt()

    override fun toULong(value: Int): ULong = value.toULong()

    override fun toUByte(value: Long): UByte = value.toUByte()

    override fun toUShort(value: Long): UShort = value.toUShort()

    override fun toUInt(value: Long): UInt = value.toUInt()

    override fun toULong(value: Long): ULong = value.toULong()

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

    override fun plus(value: Duration, other: Duration): Duration = value + other

    override fun minus(value: Duration, other: Duration): Duration = value - other

    override fun times(value: Duration, other: Int): Duration = value * other

    override fun times(value: Duration, other: Double): Duration = value * other

    override fun div(value: Duration, other: Int): Duration = value / other

    override fun div(value: Duration, other: Double): Duration = value / other

    override fun div(value: Duration, other: Duration): Double = value / other

    override fun unaryMinus(value: Duration): Duration = -value

    override fun compareTo(value: Duration, other: Duration): Int = value.compareTo(other)

    override fun coerceAtLeast(value: Duration, other: Duration): Duration =
        value.coerceAtLeast(other)

    override fun coerceAtMost(value: Duration, other: Duration): Duration =
        value.coerceAtMost(other)

    override fun coerceIn(
        value: Duration,
        minimumValue: Duration,
        maximumValue: Duration
    ): Duration = value.coerceIn(minimumValue, maximumValue)

    override fun isNegative(value: Duration): Boolean = value.isNegative()

    override fun isPositive(value: Duration): Boolean = value.isPositive()

    override fun isInfinite(value: Duration): Boolean = value.isInfinite()

    override fun isFinite(value: Duration): Boolean = value.isFinite()

    override fun toDouble(value: Duration, unit: DurationUnit): Double = value.toDouble(unit)

    override fun toLong(value: Duration, unit: DurationUnit): Long = value.toLong(unit)

    override fun toIsoString(value: Duration): String = value.toIsoString()

    override fun absoluteValue(value: Duration): Duration = value.absoluteValue

    override fun inWholeNanoseconds(value: Duration): Long = value.inWholeNanoseconds

    override fun inWholeMicroseconds(value: Duration): Long = value.inWholeMicroseconds

    override fun inWholeMilliseconds(value: Duration): Long = value.inWholeMilliseconds

    override fun inWholeSeconds(value: Duration): Long = value.inWholeSeconds

    override fun inWholeMinutes(value: Duration): Long = value.inWholeMinutes

    override fun inWholeHours(value: Duration): Long = value.inWholeHours

    override fun inWholeDays(value: Duration): Long = value.inWholeDays

    override fun Duration.Companion.parse(value: String): Duration = Duration.parse(value)

    override fun Duration.Companion.parseIsoString(value: String): Duration =
        Duration.parseIsoString(value)

    override fun Duration.Companion.parseOrNull(value: String): NullableDurationModel =
        NullableDurationModel(Duration.parseOrNull(value))

    override fun Duration.Companion.parseIsoStringOrNull(value: String): NullableDurationModel =
        NullableDurationModel(Duration.parseIsoStringOrNull(value))

    ///////////////////////////////////////////////////////////////////////////
    // Instant
    ///////////////////////////////////////////////////////////////////////////

    override fun Instant.Companion.fromEpochSeconds(
        epochSeconds: Long,
        nanosecondAdjustment: Int
    ): Instant = Instant.fromEpochSeconds(epochSeconds, nanosecondAdjustment)

    override fun Instant.Companion.fromEpochMilliseconds(value: Long): Instant =
        Instant.fromEpochMilliseconds(value)

    override fun Instant.Companion.parse(value: String): Instant = Instant.parse(value)

    override fun Instant.Companion.parseOrNull(value: String): NullableInstantModel =
        NullableInstantModel(Instant.parseOrNull(value))

    override fun toEpochMilliseconds(value: Instant): Long = value.toEpochMilliseconds()

    override fun epochSeconds(value: Instant): Long = value.epochSeconds

    override fun nanosecondsOfSecond(value: Instant): Int = value.nanosecondsOfSecond

    override fun isDistantPast(value: Instant): Boolean = value.isDistantPast

    override fun isDistantFuture(value: Instant): Boolean = value.isDistantFuture

    override fun plus(value: Instant, other: Duration): Instant = value + other

    override fun minus(value: Instant, other: Duration): Instant = value - other

    override fun minus(value: Instant, other: Instant): Duration = value - other

    override fun compareTo(value: Instant, other: Instant): Int = value.compareTo(other)

    override fun Clock.System.now(): Instant = Clock.System.now()

    ///////////////////////////////////////////////////////////////////////////
    // Uuid
    ///////////////////////////////////////////////////////////////////////////

    override fun Uuid.Companion.parse(value: String): Uuid = Uuid.parse(value)

    override fun Uuid.Companion.fromLongs(
        mostSignificantBits: Long,
        leastSignificantBits: Long
    ): Uuid = Uuid.fromLongs(mostSignificantBits, leastSignificantBits)

    override fun Uuid.Companion.random(): Uuid = Uuid.random()

    override fun Uuid.Companion.parseHex(value: String): Uuid = Uuid.parseHex(value)

    override fun Uuid.Companion.fromByteArray(value: ByteArray): Uuid = Uuid.fromByteArray(value)

    override fun toHexString(value: Uuid): String = value.toHexString()

    override fun toByteArray(value: Uuid): ByteArray = value.toByteArray()

    ///////////////////////////////////////////////////////////////////////////
    // Random
    ///////////////////////////////////////////////////////////////////////////

    override fun Random.Default.nextInt(): Int = Random.nextInt()

    override fun Random.Default.nextInt(value: Int): Int = Random.nextInt(value)

    override fun Random.Default.nextInt(from: Int, until: Int): Int = Random.nextInt(from, until)

    override fun Random.Default.nextLong(): Long = Random.nextLong()

    override fun Random.Default.nextLong(value: Long): Long = Random.nextLong(value)

    override fun Random.Default.nextLong(from: Long, until: Long): Long =
        Random.nextLong(from, until)

    override fun Random.Default.nextDouble(): Double = Random.nextDouble()

    override fun Random.Default.nextDouble(value: Double): Double = Random.nextDouble(value)

    override fun Random.Default.nextDouble(from: Double, until: Double): Double =
        Random.nextDouble(from, until)

    override fun Random.Default.nextBoolean(): Boolean = Random.nextBoolean()

    override fun Random.Default.nextBytes(value: Int): ByteArray = Random.nextBytes(value)

    ///////////////////////////////////////////////////////////////////////////
    // Base64
    ///////////////////////////////////////////////////////////////////////////

    override fun Base64.Default.encode(value: ByteArray): String = Base64.encode(value)

    override fun Base64.Default.decode(value: String): ByteArray = Base64.decode(value)
}
