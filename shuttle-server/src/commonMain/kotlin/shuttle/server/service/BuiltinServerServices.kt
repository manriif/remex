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

    override fun Int.countOneBits(): Int = CoreFunctions.countOneBits(this)

    override fun Int.countLeadingZeroBits(): Int = CoreFunctions.countLeadingZeroBits(this)

    override fun Int.countTrailingZeroBits(): Int = CoreFunctions.countTrailingZeroBits(this)

    override fun Int.takeHighestOneBit(): Int = CoreFunctions.takeHighestOneBit(this)

    override fun Int.takeLowestOneBit(): Int = CoreFunctions.takeLowestOneBit(this)

    override val Int.absoluteValue: Int
        get() = CoreFunctions.absoluteValue(this)

    override val Int.sign: Int
        get() = CoreFunctions.sign(this)

    override fun Int.coerceAtLeast(other: Int): Int = CoreFunctions.coerceAtLeast(this, other)

    override fun Int.coerceAtMost(other: Int): Int = CoreFunctions.coerceAtMost(this, other)

    override fun Int.coerceIn(minimumValue: Int, maximumValue: Int): Int =
        CoreFunctions.coerceIn(this, minimumValue, maximumValue)

    override fun Int.mod(other: Int): Int = CoreFunctions.mod(this, other)

    override fun Int.floorDiv(other: Int): Int = CoreFunctions.floorDiv(this, other)

    override fun Int.rotateLeft(other: Int): Int = CoreFunctions.rotateLeft(this, other)

    override fun Int.rotateRight(other: Int): Int = CoreFunctions.rotateRight(this, other)

    override fun Int.toString(other: Int): String = CoreFunctions.toString(this, other)

    override fun Int.toHexString(): String = CoreFunctions.toHexString(this)

    override fun Int.digitToChar(): Char = CoreFunctions.digitToChar(this)

    ///////////////////////////////////////////////////////////////////////////
    // Long
    ///////////////////////////////////////////////////////////////////////////

    override fun Long.countOneBits(): Int = CoreFunctions.countOneBits(this)

    override fun Long.countLeadingZeroBits(): Int = CoreFunctions.countLeadingZeroBits(this)

    override fun Long.countTrailingZeroBits(): Int = CoreFunctions.countTrailingZeroBits(this)

    override fun Long.takeHighestOneBit(): Long = CoreFunctions.takeHighestOneBit(this)

    override fun Long.takeLowestOneBit(): Long = CoreFunctions.takeLowestOneBit(this)

    override val Long.absoluteValue: Long
        get() = CoreFunctions.absoluteValue(this)

    override val Long.sign: Int
        get() = CoreFunctions.sign(this)

    override fun Long.coerceAtLeast(other: Long): Long = CoreFunctions.coerceAtLeast(this, other)

    override fun Long.coerceAtMost(other: Long): Long = CoreFunctions.coerceAtMost(this, other)

    override fun Long.coerceIn(minimumValue: Long, maximumValue: Long): Long =
        CoreFunctions.coerceIn(this, minimumValue, maximumValue)

    override fun Long.mod(other: Long): Long = CoreFunctions.mod(this, other)

    override fun Long.floorDiv(other: Long): Long = CoreFunctions.floorDiv(this, other)

    override fun Long.rotateLeft(other: Int): Long = CoreFunctions.rotateLeft(this, other)

    override fun Long.rotateRight(other: Int): Long = CoreFunctions.rotateRight(this, other)

    override fun Long.toString(other: Int): String = CoreFunctions.toString(this, other)

    override fun Long.toHexString(): String = CoreFunctions.toHexString(this)

    ///////////////////////////////////////////////////////////////////////////
    // Float
    ///////////////////////////////////////////////////////////////////////////

    override val Float.absoluteValue: Float
        get() = CoreFunctions.absoluteValue(this)

    override val Float.sign: Float
        get() = CoreFunctions.sign(this)

    override fun Float.isNaN(): Boolean = CoreFunctions.isNaN(this)

    override fun Float.isInfinite(): Boolean = CoreFunctions.isInfinite(this)

    override fun Float.isFinite(): Boolean = CoreFunctions.isFinite(this)

    override fun Float.roundToInt(): Int = CoreFunctions.roundToInt(this)

    override fun Float.roundToLong(): Long = CoreFunctions.roundToLong(this)

    override fun Float.pow(other: Float): Float = CoreFunctions.pow(this, other)

    override fun Float.pow(other: Int): Float = CoreFunctions.pow(this, other)

    override fun Float.withSign(other: Float): Float = CoreFunctions.withSign(this, other)

    override fun Float.withSign(other: Int): Float = CoreFunctions.withSign(this, other)

    override fun Float.coerceAtLeast(other: Float): Float = CoreFunctions.coerceAtLeast(this, other)

    override fun Float.coerceAtMost(other: Float): Float = CoreFunctions.coerceAtMost(this, other)

    override fun Float.coerceIn(minimumValue: Float, maximumValue: Float): Float =
        CoreFunctions.coerceIn(this, minimumValue, maximumValue)

    ///////////////////////////////////////////////////////////////////////////
    // Double
    ///////////////////////////////////////////////////////////////////////////

    override val Double.absoluteValue: Double
        get() = CoreFunctions.absoluteValue(this)

    override val Double.sign: Double
        get() = CoreFunctions.sign(this)

    override fun Double.isNaN(): Boolean = CoreFunctions.isNaN(this)

    override fun Double.isInfinite(): Boolean = CoreFunctions.isInfinite(this)

    override fun Double.isFinite(): Boolean = CoreFunctions.isFinite(this)

    override fun Double.roundToInt(): Int = CoreFunctions.roundToInt(this)

    override fun Double.roundToLong(): Long = CoreFunctions.roundToLong(this)

    override fun Double.pow(other: Double): Double = CoreFunctions.pow(this, other)

    override fun Double.pow(other: Int): Double = CoreFunctions.pow(this, other)

    override fun Double.withSign(other: Double): Double = CoreFunctions.withSign(this, other)

    override fun Double.withSign(other: Int): Double = CoreFunctions.withSign(this, other)

    override fun Double.coerceAtLeast(other: Double): Double =
        CoreFunctions.coerceAtLeast(this, other)

    override fun Double.coerceAtMost(other: Double): Double =
        CoreFunctions.coerceAtMost(this, other)

    override fun Double.coerceIn(minimumValue: Double, maximumValue: Double): Double =
        CoreFunctions.coerceIn(this, minimumValue, maximumValue)

    ///////////////////////////////////////////////////////////////////////////
    // Char
    ///////////////////////////////////////////////////////////////////////////

    override fun Char.isDigit(): Boolean = CoreFunctions.isDigit(this)

    override fun Char.isLetter(): Boolean = CoreFunctions.isLetter(this)

    override fun Char.isLetterOrDigit(): Boolean = CoreFunctions.isLetterOrDigit(this)

    override fun Char.isWhitespace(): Boolean = CoreFunctions.isWhitespace(this)

    override fun Char.isUpperCase(): Boolean = CoreFunctions.isUpperCase(this)

    override fun Char.isLowerCase(): Boolean = CoreFunctions.isLowerCase(this)

    override fun Char.uppercaseChar(): Char = CoreFunctions.uppercaseChar(this)

    override fun Char.lowercaseChar(): Char = CoreFunctions.lowercaseChar(this)

    override fun Char.uppercase(): String = CoreFunctions.uppercase(this)

    override fun Char.lowercase(): String = CoreFunctions.lowercase(this)

    override fun Char.digitToInt(): Int = CoreFunctions.digitToInt(this)

    override fun Char.digitToIntOrNull(): Int? = CoreFunctions.digitToIntOrNull(this)

    override fun Char.digitToInt(radix: Int): Int = CoreFunctions.digitToInt(this, radix)

    override fun Char.digitToIntOrNull(radix: Int): Int? =
        CoreFunctions.digitToIntOrNull(this, radix)

    override fun Char.equals(other: Char, ignoreCase: Boolean): Boolean =
        CoreFunctions.equals(this, other, ignoreCase)

    override fun Char.titlecase(): String = CoreFunctions.titlecase(this)

    ///////////////////////////////////////////////////////////////////////////
    // String
    ///////////////////////////////////////////////////////////////////////////

    override fun String.lowercase(): String = CoreFunctions.lowercase(this)

    override fun String.uppercase(): String = CoreFunctions.uppercase(this)

    override fun String.trim(): String = CoreFunctions.trim(this)

    override fun String.trimStart(): String = CoreFunctions.trimStart(this)

    override fun String.trimEnd(): String = CoreFunctions.trimEnd(this)

    override fun String.reversed(): String = CoreFunctions.reversed(this)

    override fun String.isBlank(): Boolean = CoreFunctions.isBlank(this)

    override fun String.isNotBlank(): Boolean = CoreFunctions.isNotBlank(this)

    override fun String.first(): Char = CoreFunctions.first(this)

    override fun String.last(): Char = CoreFunctions.last(this)

    override fun String.firstOrNull(): Char? = CoreFunctions.firstOrNull(this)

    override fun String.lastOrNull(): Char? = CoreFunctions.lastOrNull(this)

    override fun String.substring(other: Int): String = CoreFunctions.substring(this, other)

    override fun String.substring(startIndex: Int, endIndex: Int): String =
        CoreFunctions.substring(this, startIndex, endIndex)

    override fun String.take(other: Int): String = CoreFunctions.take(this, other)

    override fun String.drop(other: Int): String = CoreFunctions.drop(this, other)

    override fun String.takeLast(other: Int): String = CoreFunctions.takeLast(this, other)

    override fun String.dropLast(other: Int): String = CoreFunctions.dropLast(this, other)

    override fun String.repeat(other: Int): String = CoreFunctions.repeat(this, other)

    override fun String.indexOf(string: String, startIndex: Int, ignoreCase: Boolean): Int =
        CoreFunctions.indexOf(this, string, startIndex, ignoreCase)

    override fun String.indexOf(char: Char, startIndex: Int, ignoreCase: Boolean): Int =
        CoreFunctions.indexOf(this, char, startIndex, ignoreCase)

    override fun String.lastIndexOf(string: String, startIndex: Int, ignoreCase: Boolean): Int =
        CoreFunctions.lastIndexOf(this, string, startIndex, ignoreCase)

    override fun String.lastIndexOf(char: Char, startIndex: Int, ignoreCase: Boolean): Int =
        CoreFunctions.lastIndexOf(this, char, startIndex, ignoreCase)

    override fun String.removePrefix(other: String): String =
        CoreFunctions.removePrefix(this, other)

    override fun String.removeSuffix(other: String): String =
        CoreFunctions.removeSuffix(this, other)

    override fun String.replace(oldValue: String, newValue: String): String =
        CoreFunctions.replace(this, oldValue, newValue)

    override fun String.padStart(length: Int, padChar: Char): String =
        CoreFunctions.padStart(this, length, padChar)

    override fun String.padEnd(length: Int, padChar: Char): String =
        CoreFunctions.padEnd(this, length, padChar)

    override fun String.toIntOrNull(): Int? = CoreFunctions.toIntOrNull(this)

    override fun String.toLongOrNull(): Long? = CoreFunctions.toLongOrNull(this)

    override fun String.toDoubleOrNull(): Double? = CoreFunctions.toDoubleOrNull(this)

    override fun String.encodeToByteArray(): ByteArray = CoreFunctions.encodeToByteArray(this)

    override fun String.encodeToByteArray(
        startIndex: Int,
        endIndex: Int,
        throwOnInvalidSequence: Boolean
    ): ByteArray =
        CoreFunctions.encodeToByteArray(this, startIndex, endIndex, throwOnInvalidSequence)

    override fun String.equals(other: String, ignoreCase: Boolean): Boolean =
        CoreFunctions.equals(this, other, ignoreCase)

    override fun String.compareTo(other: String, ignoreCase: Boolean): Int =
        CoreFunctions.compareTo(this, other, ignoreCase)

    override fun String.substringBefore(delimiter: String): String =
        CoreFunctions.substringBefore(this, delimiter)

    override fun String.substringAfter(delimiter: String): String =
        CoreFunctions.substringAfter(this, delimiter)

    override fun String.substringBeforeLast(delimiter: String): String =
        CoreFunctions.substringBeforeLast(this, delimiter)

    override fun String.substringAfterLast(delimiter: String): String =
        CoreFunctions.substringAfterLast(this, delimiter)

    override fun String.removeSurrounding(delimiter: String): String =
        CoreFunctions.removeSurrounding(this, delimiter)

    override fun String.replace(oldChar: Char, newChar: Char): String =
        CoreFunctions.replace(this, oldChar, newChar)

    override fun String.replaceFirst(oldValue: String, newValue: String): String =
        CoreFunctions.replaceFirst(this, oldValue, newValue)

    override fun String.getOrNull(other: Int): Char? = CoreFunctions.getOrNull(this, other)

    override fun String.toInt(): Int = CoreFunctions.toInt(this)

    override fun String.toLong(): Long = CoreFunctions.toLong(this)

    override fun String.toFloat(): Float = CoreFunctions.toFloat(this)

    override fun String.toDouble(): Double = CoreFunctions.toDouble(this)

    override fun String.toFloatOrNull(): Float? = CoreFunctions.toFloatOrNull(this)

    override fun String.toInt(radix: Int): Int = CoreFunctions.toInt(this, radix)

    override fun String.toIntOrNull(radix: Int): Int? = CoreFunctions.toIntOrNull(this, radix)

    override fun String.toLong(radix: Int): Long = CoreFunctions.toLong(this, radix)

    override fun String.toLongOrNull(radix: Int): Long? = CoreFunctions.toLongOrNull(this, radix)

    override fun String.toBoolean(): Boolean = CoreFunctions.toBoolean(this)

    override fun String.toBooleanStrict(): Boolean = CoreFunctions.toBooleanStrict(this)

    override fun String.toBooleanStrictOrNull(): Boolean? =
        CoreFunctions.toBooleanStrictOrNull(this)

    override fun String.hexToInt(): Int = CoreFunctions.hexToInt(this)

    override fun String.hexToLong(): Long = CoreFunctions.hexToLong(this)

    override fun String.hexToByteArray(): ByteArray = CoreFunctions.hexToByteArray(this)

    override val String.lastIndex: Int
        get() = CoreFunctions.lastIndex(this)

    override fun String?.isNullOrEmpty(): Boolean = CoreFunctions.isNullOrEmpty(this)

    override fun String?.isNullOrBlank(): Boolean = CoreFunctions.isNullOrBlank(this)

    override fun String?.orEmpty(): String = CoreFunctions.orEmpty(this)

    override suspend fun String.splitToSequence(
        delimiter: String,
        collector: FlowCollector<String>
    ) =
        CoreFunctions.splitToSequence(this, delimiter, collector)

    override suspend fun String.lineSequence(collector: FlowCollector<String>) =
        CoreFunctions.lineSequence(this, collector)

    override suspend fun String.chunkedSequence(size: Int, collector: FlowCollector<String>) =
        CoreFunctions.chunkedSequence(this, size, collector)

    ///////////////////////////////////////////////////////////////////////////
    // ByteArray
    ///////////////////////////////////////////////////////////////////////////

    override fun ByteArray.copyOfRange(fromIndex: Int, toIndex: Int): ByteArray =
        CoreFunctions.copyOfRange(this, fromIndex, toIndex)

    override fun ByteArray.contentEquals(other: ByteArray): Boolean =
        CoreFunctions.contentEquals(this, other)

    override fun ByteArray.plus(other: ByteArray): ByteArray = CoreFunctions.plus(this, other)

    override fun ByteArray.decodeToString(): String = CoreFunctions.decodeToString(this)

    override fun ByteArray.decodeToString(
        startIndex: Int,
        endIndex: Int,
        throwOnInvalidSequence: Boolean
    ): String =
        CoreFunctions.decodeToString(this, startIndex, endIndex, throwOnInvalidSequence)

    override fun ByteArray.copyOf(): ByteArray = CoreFunctions.copyOf(this)

    override fun ByteArray.copyOf(newSize: Int): ByteArray = CoreFunctions.copyOf(this, newSize)

    override fun ByteArray.indexOf(element: Byte): Int = CoreFunctions.indexOf(this, element)

    override fun ByteArray.contains(element: Byte): Boolean = CoreFunctions.contains(this, element)

    override fun ByteArray.toHexString(): String = CoreFunctions.toHexString(this)

    override fun ByteArray.contentToString(): String = CoreFunctions.contentToString(this)

    ///////////////////////////////////////////////////////////////////////////
    // Unsigned numbers
    ///////////////////////////////////////////////////////////////////////////

    override fun UByte.plus(other: UByte): UInt = CoreFunctions.plus(this, other)

    override fun UByte.minus(other: UByte): UInt = CoreFunctions.minus(this, other)

    override fun UByte.times(other: UByte): UInt = CoreFunctions.times(this, other)

    override fun UByte.div(other: UByte): UInt = CoreFunctions.div(this, other)

    override fun UByte.rem(other: UByte): UInt = CoreFunctions.rem(this, other)

    override fun UByte.compareTo(other: UByte): Int = CoreFunctions.compareTo(this, other)

    override fun UByte.and(other: UByte): UByte = CoreFunctions.and(this, other)

    override fun UByte.or(other: UByte): UByte = CoreFunctions.or(this, other)

    override fun UByte.xor(other: UByte): UByte = CoreFunctions.xor(this, other)

    override fun UByte.inv(): UByte = CoreFunctions.inv(this)

    override fun UByte.toByte(): Byte = CoreFunctions.toByte(this)

    override fun UByte.toShort(): Short = CoreFunctions.toShort(this)

    override fun UByte.toInt(): Int = CoreFunctions.toInt(this)

    override fun UByte.toLong(): Long = CoreFunctions.toLong(this)

    override fun UByte.toDouble(): Double = CoreFunctions.toDouble(this)

    override fun UShort.plus(other: UShort): UInt = CoreFunctions.plus(this, other)

    override fun UShort.minus(other: UShort): UInt = CoreFunctions.minus(this, other)

    override fun UShort.times(other: UShort): UInt = CoreFunctions.times(this, other)

    override fun UShort.div(other: UShort): UInt = CoreFunctions.div(this, other)

    override fun UShort.rem(other: UShort): UInt = CoreFunctions.rem(this, other)

    override fun UShort.compareTo(other: UShort): Int = CoreFunctions.compareTo(this, other)

    override fun UShort.and(other: UShort): UShort = CoreFunctions.and(this, other)

    override fun UShort.or(other: UShort): UShort = CoreFunctions.or(this, other)

    override fun UShort.xor(other: UShort): UShort = CoreFunctions.xor(this, other)

    override fun UShort.inv(): UShort = CoreFunctions.inv(this)

    override fun UShort.toByte(): Byte = CoreFunctions.toByte(this)

    override fun UShort.toShort(): Short = CoreFunctions.toShort(this)

    override fun UShort.toInt(): Int = CoreFunctions.toInt(this)

    override fun UShort.toLong(): Long = CoreFunctions.toLong(this)

    override fun UShort.toDouble(): Double = CoreFunctions.toDouble(this)

    override fun UInt.plus(other: UInt): UInt = CoreFunctions.plus(this, other)

    override fun UInt.minus(other: UInt): UInt = CoreFunctions.minus(this, other)

    override fun UInt.times(other: UInt): UInt = CoreFunctions.times(this, other)

    override fun UInt.div(other: UInt): UInt = CoreFunctions.div(this, other)

    override fun UInt.rem(other: UInt): UInt = CoreFunctions.rem(this, other)

    override fun UInt.compareTo(other: UInt): Int = CoreFunctions.compareTo(this, other)

    override fun UInt.and(other: UInt): UInt = CoreFunctions.and(this, other)

    override fun UInt.or(other: UInt): UInt = CoreFunctions.or(this, other)

    override fun UInt.xor(other: UInt): UInt = CoreFunctions.xor(this, other)

    override fun UInt.inv(): UInt = CoreFunctions.inv(this)

    override fun UInt.shl(bitCount: Int): UInt = CoreFunctions.shl(this, bitCount)

    override fun UInt.shr(bitCount: Int): UInt = CoreFunctions.shr(this, bitCount)

    override fun UInt.toByte(): Byte = CoreFunctions.toByte(this)

    override fun UInt.toShort(): Short = CoreFunctions.toShort(this)

    override fun UInt.toInt(): Int = CoreFunctions.toInt(this)

    override fun UInt.toLong(): Long = CoreFunctions.toLong(this)

    override fun UInt.toDouble(): Double = CoreFunctions.toDouble(this)

    override fun ULong.plus(other: ULong): ULong = CoreFunctions.plus(this, other)

    override fun ULong.minus(other: ULong): ULong = CoreFunctions.minus(this, other)

    override fun ULong.times(other: ULong): ULong = CoreFunctions.times(this, other)

    override fun ULong.div(other: ULong): ULong = CoreFunctions.div(this, other)

    override fun ULong.rem(other: ULong): ULong = CoreFunctions.rem(this, other)

    override fun ULong.compareTo(other: ULong): Int = CoreFunctions.compareTo(this, other)

    override fun ULong.and(other: ULong): ULong = CoreFunctions.and(this, other)

    override fun ULong.or(other: ULong): ULong = CoreFunctions.or(this, other)

    override fun ULong.xor(other: ULong): ULong = CoreFunctions.xor(this, other)

    override fun ULong.inv(): ULong = CoreFunctions.inv(this)

    override fun ULong.shl(bitCount: Int): ULong = CoreFunctions.shl(this, bitCount)

    override fun ULong.shr(bitCount: Int): ULong = CoreFunctions.shr(this, bitCount)

    override fun ULong.toByte(): Byte = CoreFunctions.toByte(this)

    override fun ULong.toShort(): Short = CoreFunctions.toShort(this)

    override fun ULong.toInt(): Int = CoreFunctions.toInt(this)

    override fun ULong.toLong(): Long = CoreFunctions.toLong(this)

    override fun ULong.toDouble(): Double = CoreFunctions.toDouble(this)

    override fun Int.toUByte(): UByte = CoreFunctions.toUByte(this)

    override fun Int.toUShort(): UShort = CoreFunctions.toUShort(this)

    override fun Int.toUInt(): UInt = CoreFunctions.toUInt(this)

    override fun Int.toULong(): ULong = CoreFunctions.toULong(this)

    override fun Long.toUByte(): UByte = CoreFunctions.toUByte(this)

    override fun Long.toUShort(): UShort = CoreFunctions.toUShort(this)

    override fun Long.toUInt(): UInt = CoreFunctions.toUInt(this)

    override fun Long.toULong(): ULong = CoreFunctions.toULong(this)

    ///////////////////////////////////////////////////////////////////////////
    // Duration
    ///////////////////////////////////////////////////////////////////////////

    override val Int.nanoseconds: Duration
        get() = CoreFunctions.nanoseconds(this)

    override val Int.microseconds: Duration
        get() = CoreFunctions.microseconds(this)

    override val Int.milliseconds: Duration
        get() = CoreFunctions.milliseconds(this)

    override val Int.seconds: Duration
        get() = CoreFunctions.seconds(this)

    override val Int.minutes: Duration
        get() = CoreFunctions.minutes(this)

    override val Int.hours: Duration
        get() = CoreFunctions.hours(this)

    override val Int.days: Duration
        get() = CoreFunctions.days(this)

    override fun Int.toDuration(unit: DurationUnit): Duration = CoreFunctions.toDuration(this, unit)

    override val Long.nanoseconds: Duration
        get() = CoreFunctions.nanoseconds(this)

    override val Long.microseconds: Duration
        get() = CoreFunctions.microseconds(this)

    override val Long.milliseconds: Duration
        get() = CoreFunctions.milliseconds(this)

    override val Long.seconds: Duration
        get() = CoreFunctions.seconds(this)

    override val Long.minutes: Duration
        get() = CoreFunctions.minutes(this)

    override val Long.hours: Duration
        get() = CoreFunctions.hours(this)

    override val Long.days: Duration
        get() = CoreFunctions.days(this)

    override fun Long.toDuration(unit: DurationUnit): Duration =
        CoreFunctions.toDuration(this, unit)

    override val Double.nanoseconds: Duration
        get() = CoreFunctions.nanoseconds(this)

    override val Double.microseconds: Duration
        get() = CoreFunctions.microseconds(this)

    override val Double.milliseconds: Duration
        get() = CoreFunctions.milliseconds(this)

    override val Double.seconds: Duration
        get() = CoreFunctions.seconds(this)

    override val Double.minutes: Duration
        get() = CoreFunctions.minutes(this)

    override val Double.hours: Duration
        get() = CoreFunctions.hours(this)

    override val Double.days: Duration
        get() = CoreFunctions.days(this)

    override fun Double.toDuration(unit: DurationUnit): Duration =
        CoreFunctions.toDuration(this, unit)

    override fun Duration.plus(other: Duration): Duration = CoreFunctions.plus(this, other)

    override fun Duration.minus(other: Duration): Duration = CoreFunctions.minus(this, other)

    override fun Duration.times(other: Int): Duration = CoreFunctions.times(this, other)

    override fun Duration.times(other: Double): Duration = CoreFunctions.times(this, other)

    override fun Duration.div(other: Int): Duration = CoreFunctions.div(this, other)

    override fun Duration.div(other: Double): Duration = CoreFunctions.div(this, other)

    override fun Duration.div(other: Duration): Double = CoreFunctions.div(this, other)

    override fun Duration.unaryMinus(): Duration = CoreFunctions.unaryMinus(this)

    override fun Duration.compareTo(other: Duration): Int = CoreFunctions.compareTo(this, other)

    override fun Duration.coerceAtLeast(other: Duration): Duration =
        CoreFunctions.coerceAtLeast(this, other)

    override fun Duration.coerceAtMost(other: Duration): Duration =
        CoreFunctions.coerceAtMost(this, other)

    override fun Duration.coerceIn(minimumValue: Duration, maximumValue: Duration): Duration =
        CoreFunctions.coerceIn(this, minimumValue, maximumValue)

    override fun Duration.isNegative(): Boolean = CoreFunctions.isNegative(this)

    override fun Duration.isPositive(): Boolean = CoreFunctions.isPositive(this)

    override fun Duration.isInfinite(): Boolean = CoreFunctions.isInfinite(this)

    override fun Duration.isFinite(): Boolean = CoreFunctions.isFinite(this)

    override fun Duration.toDouble(unit: DurationUnit): Double = CoreFunctions.toDouble(this, unit)

    override fun Duration.toLong(unit: DurationUnit): Long = CoreFunctions.toLong(this, unit)

    override fun Duration.toIsoString(): String = CoreFunctions.toIsoString(this)

    override val Duration.absoluteValue: Duration
        get() = CoreFunctions.absoluteValue(this)

    override val Duration.inWholeNanoseconds: Long
        get() = CoreFunctions.inWholeNanoseconds(this)

    override val Duration.inWholeMicroseconds: Long
        get() = CoreFunctions.inWholeMicroseconds(this)

    override val Duration.inWholeMilliseconds: Long
        get() = CoreFunctions.inWholeMilliseconds(this)

    override val Duration.inWholeSeconds: Long
        get() = CoreFunctions.inWholeSeconds(this)

    override val Duration.inWholeMinutes: Long
        get() = CoreFunctions.inWholeMinutes(this)

    override val Duration.inWholeHours: Long
        get() = CoreFunctions.inWholeHours(this)

    override val Duration.inWholeDays: Long
        get() = CoreFunctions.inWholeDays(this)

    override fun Duration.Companion.parse(value: String): Duration = Duration.parse(value)

    override fun Duration.Companion.parseIsoString(value: String): Duration =
        Duration.parseIsoString(value)

    override fun Duration.Companion.parseOrNull(value: String): Duration? =
        Duration.parseOrNull(value)

    override fun Duration.Companion.parseIsoStringOrNull(value: String): Duration? =
        Duration.parseIsoStringOrNull(value)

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

    override fun Instant.Companion.parseOrNull(value: String): Instant? =
        Instant.parseOrNull(value)

    override fun Instant.toEpochMilliseconds(): Long = CoreFunctions.toEpochMilliseconds(this)

    override val Instant.epochSeconds: Long
        get() = CoreFunctions.epochSeconds(this)

    override val Instant.nanosecondsOfSecond: Int
        get() = CoreFunctions.nanosecondsOfSecond(this)

    override val Instant.isDistantPast: Boolean
        get() = CoreFunctions.isDistantPast(this)

    override val Instant.isDistantFuture: Boolean
        get() = CoreFunctions.isDistantFuture(this)

    override fun Instant.plus(other: Duration): Instant = CoreFunctions.plus(this, other)

    override fun Instant.minus(other: Duration): Instant = CoreFunctions.minus(this, other)

    override fun Instant.minus(other: Instant): Duration = CoreFunctions.minus(this, other)

    override fun Instant.compareTo(other: Instant): Int = CoreFunctions.compareTo(this, other)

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

    override fun Uuid.toHexString(): String = CoreFunctions.toHexString(this)

    override fun Uuid.toByteArray(): ByteArray = CoreFunctions.toByteArray(this)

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

///////////////////////////////////////////////////////////////////////////
// Functions
///////////////////////////////////////////////////////////////////////////

// The bodies of the extensions and properties of the core service, outside the server service.
// There, a call like value.trim() would resolve to its own member extension.
private object CoreFunctions {

    fun countOneBits(value: Int): Int = value.countOneBits()

    fun countLeadingZeroBits(value: Int): Int = value.countLeadingZeroBits()

    fun countTrailingZeroBits(value: Int): Int = value.countTrailingZeroBits()

    fun takeHighestOneBit(value: Int): Int = value.takeHighestOneBit()

    fun takeLowestOneBit(value: Int): Int = value.takeLowestOneBit()

    fun absoluteValue(value: Int): Int = value.absoluteValue

    fun sign(value: Int): Int = value.sign

    fun coerceAtLeast(value: Int, other: Int): Int = value.coerceAtLeast(other)

    fun coerceAtMost(value: Int, other: Int): Int = value.coerceAtMost(other)

    fun coerceIn(value: Int, minimumValue: Int, maximumValue: Int): Int =
        value.coerceIn(minimumValue, maximumValue)

    fun mod(value: Int, other: Int): Int = value.mod(other)

    fun floorDiv(value: Int, other: Int): Int = value.floorDiv(other)

    fun rotateLeft(value: Int, other: Int): Int = value.rotateLeft(other)

    fun rotateRight(value: Int, other: Int): Int = value.rotateRight(other)

    fun toString(value: Int, other: Int): String = value.toString(other)

    fun toHexString(value: Int): String = value.toHexString()

    fun digitToChar(value: Int): Char = value.digitToChar()

    fun countOneBits(value: Long): Int = value.countOneBits()

    fun countLeadingZeroBits(value: Long): Int = value.countLeadingZeroBits()

    fun countTrailingZeroBits(value: Long): Int = value.countTrailingZeroBits()

    fun takeHighestOneBit(value: Long): Long = value.takeHighestOneBit()

    fun takeLowestOneBit(value: Long): Long = value.takeLowestOneBit()

    fun absoluteValue(value: Long): Long = value.absoluteValue

    fun sign(value: Long): Int = value.sign

    fun coerceAtLeast(value: Long, other: Long): Long = value.coerceAtLeast(other)

    fun coerceAtMost(value: Long, other: Long): Long = value.coerceAtMost(other)

    fun coerceIn(value: Long, minimumValue: Long, maximumValue: Long): Long =
        value.coerceIn(minimumValue, maximumValue)

    fun mod(value: Long, other: Long): Long = value.mod(other)

    fun floorDiv(value: Long, other: Long): Long = value.floorDiv(other)

    fun rotateLeft(value: Long, other: Int): Long = value.rotateLeft(other)

    fun rotateRight(value: Long, other: Int): Long = value.rotateRight(other)

    fun toString(value: Long, other: Int): String = value.toString(other)

    fun toHexString(value: Long): String = value.toHexString()

    fun absoluteValue(value: Float): Float = value.absoluteValue

    fun sign(value: Float): Float = value.sign

    fun isNaN(value: Float): Boolean = value.isNaN()

    fun isInfinite(value: Float): Boolean = value.isInfinite()

    fun isFinite(value: Float): Boolean = value.isFinite()

    fun roundToInt(value: Float): Int = value.roundToInt()

    fun roundToLong(value: Float): Long = value.roundToLong()

    fun pow(value: Float, other: Float): Float = value.pow(other)

    fun pow(value: Float, other: Int): Float = value.pow(other)

    fun withSign(value: Float, other: Float): Float = value.withSign(other)

    fun withSign(value: Float, other: Int): Float = value.withSign(other)

    fun coerceAtLeast(value: Float, other: Float): Float = value.coerceAtLeast(other)

    fun coerceAtMost(value: Float, other: Float): Float = value.coerceAtMost(other)

    fun coerceIn(value: Float, minimumValue: Float, maximumValue: Float): Float =
        value.coerceIn(minimumValue, maximumValue)

    fun absoluteValue(value: Double): Double = value.absoluteValue

    fun sign(value: Double): Double = value.sign

    fun isNaN(value: Double): Boolean = value.isNaN()

    fun isInfinite(value: Double): Boolean = value.isInfinite()

    fun isFinite(value: Double): Boolean = value.isFinite()

    fun roundToInt(value: Double): Int = value.roundToInt()

    fun roundToLong(value: Double): Long = value.roundToLong()

    fun pow(value: Double, other: Double): Double = value.pow(other)

    fun pow(value: Double, other: Int): Double = value.pow(other)

    fun withSign(value: Double, other: Double): Double = value.withSign(other)

    fun withSign(value: Double, other: Int): Double = value.withSign(other)

    fun coerceAtLeast(value: Double, other: Double): Double = value.coerceAtLeast(other)

    fun coerceAtMost(value: Double, other: Double): Double = value.coerceAtMost(other)

    fun coerceIn(value: Double, minimumValue: Double, maximumValue: Double): Double =
        value.coerceIn(minimumValue, maximumValue)

    fun isDigit(value: Char): Boolean = value.isDigit()

    fun isLetter(value: Char): Boolean = value.isLetter()

    fun isLetterOrDigit(value: Char): Boolean = value.isLetterOrDigit()

    fun isWhitespace(value: Char): Boolean = value.isWhitespace()

    fun isUpperCase(value: Char): Boolean = value.isUpperCase()

    fun isLowerCase(value: Char): Boolean = value.isLowerCase()

    fun uppercaseChar(value: Char): Char = value.uppercaseChar()

    fun lowercaseChar(value: Char): Char = value.lowercaseChar()

    fun uppercase(value: Char): String = value.uppercase()

    fun lowercase(value: Char): String = value.lowercase()

    fun digitToInt(value: Char): Int = value.digitToInt()

    fun digitToIntOrNull(value: Char): Int? =
        value.digitToIntOrNull()

    fun digitToInt(value: Char, radix: Int): Int = value.digitToInt(radix)

    fun digitToIntOrNull(value: Char, radix: Int): Int? =
        value.digitToIntOrNull(radix)

    fun equals(value: Char, other: Char, ignoreCase: Boolean): Boolean =
        value.equals(other, ignoreCase)

    fun titlecase(value: Char): String = value.titlecase()

    fun lowercase(value: String): String = value.lowercase()

    fun uppercase(value: String): String = value.uppercase()

    fun trim(value: String): String = value.trim()

    fun trimStart(value: String): String = value.trimStart()

    fun trimEnd(value: String): String = value.trimEnd()

    fun reversed(value: String): String = value.reversed()

    fun isBlank(value: String): Boolean = value.isBlank()

    fun isNotBlank(value: String): Boolean = value.isNotBlank()

    fun first(value: String): Char = value.first()

    fun last(value: String): Char = value.last()

    fun firstOrNull(value: String): Char? =
        value.firstOrNull()

    fun lastOrNull(value: String): Char? =
        value.lastOrNull()

    fun substring(value: String, other: Int): String = value.substring(other)

    fun substring(value: String, startIndex: Int, endIndex: Int): String =
        value.substring(startIndex, endIndex)

    fun take(value: String, other: Int): String = value.take(other)

    fun drop(value: String, other: Int): String = value.drop(other)

    fun takeLast(value: String, other: Int): String = value.takeLast(other)

    fun dropLast(value: String, other: Int): String = value.dropLast(other)

    fun repeat(value: String, other: Int): String = value.repeat(other)

    fun indexOf(value: String, string: String, startIndex: Int, ignoreCase: Boolean): Int =
        value.indexOf(string, startIndex, ignoreCase)

    fun indexOf(value: String, char: Char, startIndex: Int, ignoreCase: Boolean): Int =
        value.indexOf(char, startIndex, ignoreCase)

    fun lastIndexOf(
        value: String,
        string: String,
        startIndex: Int,
        ignoreCase: Boolean
    ): Int = value.lastIndexOf(string, startIndex, ignoreCase)

    fun lastIndexOf(value: String, char: Char, startIndex: Int, ignoreCase: Boolean): Int =
        value.lastIndexOf(char, startIndex, ignoreCase)

    fun removePrefix(value: String, other: String): String = value.removePrefix(other)

    fun removeSuffix(value: String, other: String): String = value.removeSuffix(other)

    fun replace(value: String, oldValue: String, newValue: String): String =
        value.replace(oldValue, newValue)

    fun padStart(value: String, length: Int, padChar: Char): String =
        value.padStart(length, padChar)

    fun padEnd(value: String, length: Int, padChar: Char): String =
        value.padEnd(length, padChar)

    fun toIntOrNull(value: String): Int? =
        value.toIntOrNull()

    fun toLongOrNull(value: String): Long? =
        value.toLongOrNull()

    fun toDoubleOrNull(value: String): Double? =
        value.toDoubleOrNull()

    fun encodeToByteArray(value: String): ByteArray = value.encodeToByteArray()

    fun encodeToByteArray(
        value: String,
        startIndex: Int,
        endIndex: Int,
        throwOnInvalidSequence: Boolean
    ): ByteArray = value.encodeToByteArray(startIndex, endIndex, throwOnInvalidSequence)

    fun equals(value: String, other: String, ignoreCase: Boolean): Boolean =
        value.equals(other, ignoreCase)

    fun compareTo(value: String, other: String, ignoreCase: Boolean): Int =
        value.compareTo(other, ignoreCase)

    fun substringBefore(value: String, delimiter: String): String =
        value.substringBefore(delimiter)

    fun substringAfter(value: String, delimiter: String): String =
        value.substringAfter(delimiter)

    fun substringBeforeLast(value: String, delimiter: String): String =
        value.substringBeforeLast(delimiter)

    fun substringAfterLast(value: String, delimiter: String): String =
        value.substringAfterLast(delimiter)

    fun removeSurrounding(value: String, delimiter: String): String =
        value.removeSurrounding(delimiter)

    fun replace(value: String, oldChar: Char, newChar: Char): String =
        value.replace(oldChar, newChar)

    fun replaceFirst(value: String, oldValue: String, newValue: String): String =
        value.replaceFirst(oldValue, newValue)

    fun getOrNull(value: String, other: Int): Char? =
        value.getOrNull(other)

    fun toInt(value: String): Int = value.toInt()

    fun toLong(value: String): Long = value.toLong()

    fun toFloat(value: String): Float = value.toFloat()

    fun toDouble(value: String): Double = value.toDouble()

    fun toFloatOrNull(value: String): Float? =
        value.toFloatOrNull()

    fun toInt(value: String, radix: Int): Int = value.toInt(radix)

    fun toIntOrNull(value: String, radix: Int): Int? =
        value.toIntOrNull(radix)

    fun toLong(value: String, radix: Int): Long = value.toLong(radix)

    fun toLongOrNull(value: String, radix: Int): Long? =
        value.toLongOrNull(radix)

    fun toBoolean(value: String): Boolean = value.toBoolean()

    fun toBooleanStrict(value: String): Boolean = value.toBooleanStrict()

    fun toBooleanStrictOrNull(value: String): Boolean? =
        value.toBooleanStrictOrNull()

    fun hexToInt(value: String): Int = value.hexToInt()

    fun hexToLong(value: String): Long = value.hexToLong()

    fun hexToByteArray(value: String): ByteArray = value.hexToByteArray()

    fun lastIndex(value: String): Int = value.lastIndex

    fun isNullOrEmpty(value: String?): Boolean = value.isNullOrEmpty()

    fun isNullOrBlank(value: String?): Boolean = value.isNullOrBlank()

    fun orEmpty(value: String?): String = value.orEmpty()

    suspend fun splitToSequence(
        value: String,
        delimiter: String,
        collector: FlowCollector<String>
    ) {
        value.splitToSequence(delimiter).forEach { collector.emit(it) }
    }

    suspend fun lineSequence(value: String, collector: FlowCollector<String>) {
        value.lineSequence().forEach { collector.emit(it) }
    }

    suspend fun chunkedSequence(
        value: String,
        size: Int,
        collector: FlowCollector<String>
    ) {
        value.chunkedSequence(size).forEach { collector.emit(it) }
    }

    fun copyOfRange(value: ByteArray, fromIndex: Int, toIndex: Int): ByteArray =
        value.copyOfRange(fromIndex, toIndex)

    fun contentEquals(value: ByteArray, other: ByteArray): Boolean =
        value.contentEquals(other)

    fun plus(value: ByteArray, other: ByteArray): ByteArray = value + other

    fun decodeToString(value: ByteArray): String = value.decodeToString()

    fun decodeToString(
        value: ByteArray,
        startIndex: Int,
        endIndex: Int,
        throwOnInvalidSequence: Boolean
    ): String = value.decodeToString(startIndex, endIndex, throwOnInvalidSequence)

    fun copyOf(value: ByteArray): ByteArray = value.copyOf()

    fun copyOf(value: ByteArray, newSize: Int): ByteArray = value.copyOf(newSize)

    fun indexOf(value: ByteArray, element: Byte): Int = value.indexOf(element)

    fun contains(value: ByteArray, element: Byte): Boolean = element in value

    fun toHexString(value: ByteArray): String = value.toHexString()

    fun contentToString(value: ByteArray): String = value.contentToString()

    fun plus(value: UByte, other: UByte): UInt = value + other

    fun minus(value: UByte, other: UByte): UInt = value - other

    fun times(value: UByte, other: UByte): UInt = value * other

    fun div(value: UByte, other: UByte): UInt = value / other

    fun rem(value: UByte, other: UByte): UInt = value % other

    fun compareTo(value: UByte, other: UByte): Int = value.compareTo(other)

    fun and(value: UByte, other: UByte): UByte = value and other

    fun or(value: UByte, other: UByte): UByte = value or other

    fun xor(value: UByte, other: UByte): UByte = value xor other

    fun inv(value: UByte): UByte = value.inv()

    fun toByte(value: UByte): Byte = value.toByte()

    fun toShort(value: UByte): Short = value.toShort()

    fun toInt(value: UByte): Int = value.toInt()

    fun toLong(value: UByte): Long = value.toLong()

    fun toDouble(value: UByte): Double = value.toDouble()

    fun plus(value: UShort, other: UShort): UInt = value + other

    fun minus(value: UShort, other: UShort): UInt = value - other

    fun times(value: UShort, other: UShort): UInt = value * other

    fun div(value: UShort, other: UShort): UInt = value / other

    fun rem(value: UShort, other: UShort): UInt = value % other

    fun compareTo(value: UShort, other: UShort): Int = value.compareTo(other)

    fun and(value: UShort, other: UShort): UShort = value and other

    fun or(value: UShort, other: UShort): UShort = value or other

    fun xor(value: UShort, other: UShort): UShort = value xor other

    fun inv(value: UShort): UShort = value.inv()

    fun toByte(value: UShort): Byte = value.toByte()

    fun toShort(value: UShort): Short = value.toShort()

    fun toInt(value: UShort): Int = value.toInt()

    fun toLong(value: UShort): Long = value.toLong()

    fun toDouble(value: UShort): Double = value.toDouble()

    fun plus(value: UInt, other: UInt): UInt = value + other

    fun minus(value: UInt, other: UInt): UInt = value - other

    fun times(value: UInt, other: UInt): UInt = value * other

    fun div(value: UInt, other: UInt): UInt = value / other

    fun rem(value: UInt, other: UInt): UInt = value % other

    fun compareTo(value: UInt, other: UInt): Int = value.compareTo(other)

    fun and(value: UInt, other: UInt): UInt = value and other

    fun or(value: UInt, other: UInt): UInt = value or other

    fun xor(value: UInt, other: UInt): UInt = value xor other

    fun inv(value: UInt): UInt = value.inv()

    fun shl(value: UInt, bitCount: Int): UInt = value shl bitCount

    fun shr(value: UInt, bitCount: Int): UInt = value shr bitCount

    fun toByte(value: UInt): Byte = value.toByte()

    fun toShort(value: UInt): Short = value.toShort()

    fun toInt(value: UInt): Int = value.toInt()

    fun toLong(value: UInt): Long = value.toLong()

    fun toDouble(value: UInt): Double = value.toDouble()

    fun plus(value: ULong, other: ULong): ULong = value + other

    fun minus(value: ULong, other: ULong): ULong = value - other

    fun times(value: ULong, other: ULong): ULong = value * other

    fun div(value: ULong, other: ULong): ULong = value / other

    fun rem(value: ULong, other: ULong): ULong = value % other

    fun compareTo(value: ULong, other: ULong): Int = value.compareTo(other)

    fun and(value: ULong, other: ULong): ULong = value and other

    fun or(value: ULong, other: ULong): ULong = value or other

    fun xor(value: ULong, other: ULong): ULong = value xor other

    fun inv(value: ULong): ULong = value.inv()

    fun shl(value: ULong, bitCount: Int): ULong = value shl bitCount

    fun shr(value: ULong, bitCount: Int): ULong = value shr bitCount

    fun toByte(value: ULong): Byte = value.toByte()

    fun toShort(value: ULong): Short = value.toShort()

    fun toInt(value: ULong): Int = value.toInt()

    fun toLong(value: ULong): Long = value.toLong()

    fun toDouble(value: ULong): Double = value.toDouble()

    fun toUByte(value: Int): UByte = value.toUByte()

    fun toUShort(value: Int): UShort = value.toUShort()

    fun toUInt(value: Int): UInt = value.toUInt()

    fun toULong(value: Int): ULong = value.toULong()

    fun toUByte(value: Long): UByte = value.toUByte()

    fun toUShort(value: Long): UShort = value.toUShort()

    fun toUInt(value: Long): UInt = value.toUInt()

    fun toULong(value: Long): ULong = value.toULong()

    fun nanoseconds(value: Int): Duration = value.nanoseconds

    fun microseconds(value: Int): Duration = value.microseconds

    fun milliseconds(value: Int): Duration = value.milliseconds

    fun seconds(value: Int): Duration = value.seconds

    fun minutes(value: Int): Duration = value.minutes

    fun hours(value: Int): Duration = value.hours

    fun days(value: Int): Duration = value.days

    fun toDuration(value: Int, unit: DurationUnit): Duration = value.toDuration(unit)

    fun nanoseconds(value: Long): Duration = value.nanoseconds

    fun microseconds(value: Long): Duration = value.microseconds

    fun milliseconds(value: Long): Duration = value.milliseconds

    fun seconds(value: Long): Duration = value.seconds

    fun minutes(value: Long): Duration = value.minutes

    fun hours(value: Long): Duration = value.hours

    fun days(value: Long): Duration = value.days

    fun toDuration(value: Long, unit: DurationUnit): Duration = value.toDuration(unit)

    fun nanoseconds(value: Double): Duration = value.nanoseconds

    fun microseconds(value: Double): Duration = value.microseconds

    fun milliseconds(value: Double): Duration = value.milliseconds

    fun seconds(value: Double): Duration = value.seconds

    fun minutes(value: Double): Duration = value.minutes

    fun hours(value: Double): Duration = value.hours

    fun days(value: Double): Duration = value.days

    fun toDuration(value: Double, unit: DurationUnit): Duration = value.toDuration(unit)

    fun plus(value: Duration, other: Duration): Duration = value + other

    fun minus(value: Duration, other: Duration): Duration = value - other

    fun times(value: Duration, other: Int): Duration = value * other

    fun times(value: Duration, other: Double): Duration = value * other

    fun div(value: Duration, other: Int): Duration = value / other

    fun div(value: Duration, other: Double): Duration = value / other

    fun div(value: Duration, other: Duration): Double = value / other

    fun unaryMinus(value: Duration): Duration = -value

    fun compareTo(value: Duration, other: Duration): Int = value.compareTo(other)

    fun coerceAtLeast(value: Duration, other: Duration): Duration =
        value.coerceAtLeast(other)

    fun coerceAtMost(value: Duration, other: Duration): Duration =
        value.coerceAtMost(other)

    fun coerceIn(
        value: Duration,
        minimumValue: Duration,
        maximumValue: Duration
    ): Duration = value.coerceIn(minimumValue, maximumValue)

    fun isNegative(value: Duration): Boolean = value.isNegative()

    fun isPositive(value: Duration): Boolean = value.isPositive()

    fun isInfinite(value: Duration): Boolean = value.isInfinite()

    fun isFinite(value: Duration): Boolean = value.isFinite()

    fun toDouble(value: Duration, unit: DurationUnit): Double = value.toDouble(unit)

    fun toLong(value: Duration, unit: DurationUnit): Long = value.toLong(unit)

    fun toIsoString(value: Duration): String = value.toIsoString()

    fun absoluteValue(value: Duration): Duration = value.absoluteValue

    fun inWholeNanoseconds(value: Duration): Long = value.inWholeNanoseconds

    fun inWholeMicroseconds(value: Duration): Long = value.inWholeMicroseconds

    fun inWholeMilliseconds(value: Duration): Long = value.inWholeMilliseconds

    fun inWholeSeconds(value: Duration): Long = value.inWholeSeconds

    fun inWholeMinutes(value: Duration): Long = value.inWholeMinutes

    fun inWholeHours(value: Duration): Long = value.inWholeHours

    fun inWholeDays(value: Duration): Long = value.inWholeDays

    fun toEpochMilliseconds(value: Instant): Long = value.toEpochMilliseconds()

    fun epochSeconds(value: Instant): Long = value.epochSeconds

    fun nanosecondsOfSecond(value: Instant): Int = value.nanosecondsOfSecond

    fun isDistantPast(value: Instant): Boolean = value.isDistantPast

    fun isDistantFuture(value: Instant): Boolean = value.isDistantFuture

    fun plus(value: Instant, other: Duration): Instant = value + other

    fun minus(value: Instant, other: Duration): Instant = value - other

    fun minus(value: Instant, other: Instant): Duration = value - other

    fun compareTo(value: Instant, other: Instant): Int = value.compareTo(other)

    fun toHexString(value: Uuid): String = value.toHexString()

    fun toByteArray(value: Uuid): ByteArray = value.toByteArray()
}
