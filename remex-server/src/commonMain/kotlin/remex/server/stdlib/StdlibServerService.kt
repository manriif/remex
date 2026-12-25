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
package remex.server.stdlib

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.asFlow
import remex.annotation.HandleBinding
import remex.annotation.ServerService
import remex.server.ServerLimits
import remex.server.interpreter.RunningInvocation
import remex.server.interpreter.checkLength
import remex.server.interpreter.checkSize
import remex.server.interpreter.matched
import remex.server.interpreter.searched
import remex.server.service.ServerServiceRegistrarImpl
import remex.stdlib.STDLIB_SERVICE
import remex.stdlib.StdlibFaults
import remex.stdlib.StdlibService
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

/**
 * The stdlib service, which every session serves, and the fault fallback of every session. Each
 * session binds its own instance, which knows the limits of the session.
 */
internal val RegisteredStdlib = ServerServiceRegistrarImpl.buildService(
    STDLIB_SERVICE,
    StdlibServerService,
    stdlib = emptyList()
)

///////////////////////////////////////////////////////////////////////////
// Stdlib
///////////////////////////////////////////////////////////////////////////

@ServerService(
    StdlibService::class,
    handles = [HandleBinding(MatchResult::class, MatchResult::class)]
)
internal class StdlibServerService(private val limits: ServerLimits) : StdlibFaults {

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

    ///////////////////////////////////////////////////////////////////////////
    // Int
    ///////////////////////////////////////////////////////////////////////////

    override fun countOneBits(receiver: Int): Int = receiver.countOneBits()

    override fun countLeadingZeroBits(receiver: Int): Int = receiver.countLeadingZeroBits()

    override fun countTrailingZeroBits(receiver: Int): Int = receiver.countTrailingZeroBits()

    override fun takeHighestOneBit(receiver: Int): Int = receiver.takeHighestOneBit()

    override fun takeLowestOneBit(receiver: Int): Int = receiver.takeLowestOneBit()

    override fun absoluteValue(receiver: Int): Int = receiver.absoluteValue

    override fun sign(receiver: Int): Int = receiver.sign

    override fun coerceAtLeast(receiver: Int, other: Int): Int = receiver.coerceAtLeast(other)

    override fun coerceAtMost(receiver: Int, other: Int): Int = receiver.coerceAtMost(other)

    override fun coerceIn(receiver: Int, minimumValue: Int, maximumValue: Int): Int =
        receiver.coerceIn(minimumValue, maximumValue)

    override fun mod(receiver: Int, other: Int): Int = receiver.mod(other)

    override fun floorDiv(receiver: Int, other: Int): Int = receiver.floorDiv(other)

    override fun rotateLeft(receiver: Int, other: Int): Int = receiver.rotateLeft(other)

    override fun rotateRight(receiver: Int, other: Int): Int = receiver.rotateRight(other)

    override fun toString(receiver: Int, other: Int): String = receiver.toString(other)

    override fun toHexString(receiver: Int): String = receiver.toHexString()

    override fun digitToChar(receiver: Int): Char = receiver.digitToChar()

    ///////////////////////////////////////////////////////////////////////////
    // Long
    ///////////////////////////////////////////////////////////////////////////

    override fun countOneBits(receiver: Long): Int = receiver.countOneBits()

    override fun countLeadingZeroBits(receiver: Long): Int = receiver.countLeadingZeroBits()

    override fun countTrailingZeroBits(receiver: Long): Int = receiver.countTrailingZeroBits()

    override fun takeHighestOneBit(receiver: Long): Long = receiver.takeHighestOneBit()

    override fun takeLowestOneBit(receiver: Long): Long = receiver.takeLowestOneBit()

    override fun absoluteValue(receiver: Long): Long = receiver.absoluteValue

    override fun sign(receiver: Long): Int = receiver.sign

    override fun coerceAtLeast(receiver: Long, other: Long): Long = receiver.coerceAtLeast(other)

    override fun coerceAtMost(receiver: Long, other: Long): Long = receiver.coerceAtMost(other)

    override fun coerceIn(receiver: Long, minimumValue: Long, maximumValue: Long): Long =
        receiver.coerceIn(minimumValue, maximumValue)

    override fun mod(receiver: Long, other: Long): Long = receiver.mod(other)

    override fun floorDiv(receiver: Long, other: Long): Long = receiver.floorDiv(other)

    override fun rotateLeft(receiver: Long, other: Int): Long = receiver.rotateLeft(other)

    override fun rotateRight(receiver: Long, other: Int): Long = receiver.rotateRight(other)

    override fun toString(receiver: Long, other: Int): String = receiver.toString(other)

    override fun toHexString(receiver: Long): String = receiver.toHexString()

    ///////////////////////////////////////////////////////////////////////////
    // Float
    ///////////////////////////////////////////////////////////////////////////

    override fun absoluteValue(receiver: Float): Float = receiver.absoluteValue

    override fun sign(receiver: Float): Float = receiver.sign

    override fun isNaN(receiver: Float): Boolean = receiver.isNaN()

    override fun isInfinite(receiver: Float): Boolean = receiver.isInfinite()

    override fun isFinite(receiver: Float): Boolean = receiver.isFinite()

    override fun roundToInt(receiver: Float): Int = receiver.roundToInt()

    override fun roundToLong(receiver: Float): Long = receiver.roundToLong()

    override fun pow(receiver: Float, other: Float): Float = receiver.pow(other)

    override fun pow(receiver: Float, other: Int): Float = receiver.pow(other)

    override fun withSign(receiver: Float, other: Float): Float = receiver.withSign(other)

    override fun withSign(receiver: Float, other: Int): Float = receiver.withSign(other)

    override fun coerceAtLeast(receiver: Float, other: Float): Float = receiver.coerceAtLeast(other)

    override fun coerceAtMost(receiver: Float, other: Float): Float = receiver.coerceAtMost(other)

    override fun coerceIn(receiver: Float, minimumValue: Float, maximumValue: Float): Float =
        receiver.coerceIn(minimumValue, maximumValue)

    ///////////////////////////////////////////////////////////////////////////
    // Double
    ///////////////////////////////////////////////////////////////////////////

    override fun absoluteValue(receiver: Double): Double = receiver.absoluteValue

    override fun sign(receiver: Double): Double = receiver.sign

    override fun isNaN(receiver: Double): Boolean = receiver.isNaN()

    override fun isInfinite(receiver: Double): Boolean = receiver.isInfinite()

    override fun isFinite(receiver: Double): Boolean = receiver.isFinite()

    override fun roundToInt(receiver: Double): Int = receiver.roundToInt()

    override fun roundToLong(receiver: Double): Long = receiver.roundToLong()

    override fun pow(receiver: Double, other: Double): Double = receiver.pow(other)

    override fun pow(receiver: Double, other: Int): Double = receiver.pow(other)

    override fun withSign(receiver: Double, other: Double): Double = receiver.withSign(other)

    override fun withSign(receiver: Double, other: Int): Double = receiver.withSign(other)

    override fun coerceAtLeast(receiver: Double, other: Double): Double =
        receiver.coerceAtLeast(other)

    override fun coerceAtMost(receiver: Double, other: Double): Double =
        receiver.coerceAtMost(other)

    override fun coerceIn(receiver: Double, minimumValue: Double, maximumValue: Double): Double =
        receiver.coerceIn(minimumValue, maximumValue)

    ///////////////////////////////////////////////////////////////////////////
    // Char
    ///////////////////////////////////////////////////////////////////////////

    override fun isDigit(receiver: Char): Boolean = receiver.isDigit()

    override fun isLetter(receiver: Char): Boolean = receiver.isLetter()

    override fun isLetterOrDigit(receiver: Char): Boolean = receiver.isLetterOrDigit()

    override fun isWhitespace(receiver: Char): Boolean = receiver.isWhitespace()

    override fun isUpperCase(receiver: Char): Boolean = receiver.isUpperCase()

    override fun isLowerCase(receiver: Char): Boolean = receiver.isLowerCase()

    override fun uppercaseChar(receiver: Char): Char = receiver.uppercaseChar()

    override fun lowercaseChar(receiver: Char): Char = receiver.lowercaseChar()

    override fun uppercase(receiver: Char): String = receiver.uppercase()

    override fun lowercase(receiver: Char): String = receiver.lowercase()

    override fun digitToInt(receiver: Char): Int = receiver.digitToInt()

    override fun digitToIntOrNull(receiver: Char): Int? = receiver.digitToIntOrNull()

    override fun digitToInt(receiver: Char, radix: Int): Int = receiver.digitToInt(radix)

    override fun digitToIntOrNull(receiver: Char, radix: Int): Int? =
        receiver.digitToIntOrNull(radix)

    override fun equals(receiver: Char, other: Char, ignoreCase: Boolean): Boolean =
        receiver.equals(other, ignoreCase)

    override fun titlecase(receiver: Char): String = receiver.titlecase()

    ///////////////////////////////////////////////////////////////////////////
    // String
    ///////////////////////////////////////////////////////////////////////////

    override fun lowercase(receiver: String): String = receiver.lowercase()

    override fun uppercase(receiver: String): String = receiver.uppercase()

    override fun trim(receiver: String): String = receiver.trim()

    override fun trimStart(receiver: String): String = receiver.trimStart()

    override fun trimEnd(receiver: String): String = receiver.trimEnd()

    override fun reversed(receiver: String): String = receiver.reversed()

    override fun isBlank(receiver: String): Boolean = receiver.isBlank()

    override fun isNotBlank(receiver: String): Boolean = receiver.isNotBlank()

    override fun first(receiver: String): Char = receiver.first()

    override fun last(receiver: String): Char = receiver.last()

    override fun firstOrNull(receiver: String): Char? = receiver.firstOrNull()

    override fun lastOrNull(receiver: String): Char? = receiver.lastOrNull()

    override fun substring(receiver: String, other: Int): String = receiver.substring(other)

    override fun substring(receiver: String, startIndex: Int, endIndex: Int): String =
        receiver.substring(startIndex, endIndex)

    override fun take(receiver: String, other: Int): String = receiver.take(other)

    override fun drop(receiver: String, other: Int): String = receiver.drop(other)

    override fun takeLast(receiver: String, other: Int): String = receiver.takeLast(other)

    override fun dropLast(receiver: String, other: Int): String = receiver.dropLast(other)

    // A string longer than the limit fails before it exists.
    override fun repeat(receiver: String, other: Int): String {
        limits.checkLength(receiver.length.toLong() * other)
        return receiver.repeat(other)
    }

    override fun indexOf(
        receiver: String,
        string: String,
        startIndex: Int,
        ignoreCase: Boolean
    ): Int = searched(receiver, string).indexOf(string, startIndex, ignoreCase)

    override fun indexOf(receiver: String, char: Char, startIndex: Int, ignoreCase: Boolean): Int =
        receiver.indexOf(char, startIndex, ignoreCase)

    override fun lastIndexOf(
        receiver: String,
        string: String,
        startIndex: Int,
        ignoreCase: Boolean
    ): Int = searched(receiver, string).lastIndexOf(string, startIndex, ignoreCase)

    override fun lastIndexOf(
        receiver: String,
        char: Char,
        startIndex: Int,
        ignoreCase: Boolean
    ): Int = receiver.lastIndexOf(char, startIndex, ignoreCase)

    override fun removePrefix(receiver: String, other: String): String =
        receiver.removePrefix(other)

    override fun removeSuffix(receiver: String, other: String): String =
        receiver.removeSuffix(other)

    // A replacement may grow a string past the limit, which is refused before it exists. A long
    // search counts the occurrences first, spending as it goes, which bounds the replacement.
    override fun replace(receiver: String, oldValue: String, newValue: String): String {
        val text = searched(receiver, oldValue)

        if (newValue.length > oldValue.length || text !== receiver) {
            val count = if (oldValue.isEmpty()) {
                receiver.length + 1
            } else {
                text.occurrences(oldValue)
            }

            val growth = count.toLong() * (newValue.length - oldValue.length)
            limits.checkLength(receiver.length + growth)
        }

        return receiver.replace(oldValue, newValue)
    }

    override fun padStart(receiver: String, length: Int, padChar: Char): String {
        limits.checkLength(length.toLong())
        return receiver.padStart(length, padChar)
    }

    override fun padEnd(receiver: String, length: Int, padChar: Char): String {
        limits.checkLength(length.toLong())
        return receiver.padEnd(length, padChar)
    }

    override fun toIntOrNull(receiver: String): Int? = receiver.toIntOrNull()

    override fun toLongOrNull(receiver: String): Long? = receiver.toLongOrNull()

    override fun toDoubleOrNull(receiver: String): Double? = receiver.toDoubleOrNull()

    override fun encodeToByteArray(receiver: String): ByteArray = receiver.encodeToByteArray()

    override fun encodeToByteArray(
        receiver: String,
        startIndex: Int,
        endIndex: Int,
        throwOnInvalidSequence: Boolean
    ): ByteArray = receiver.encodeToByteArray(startIndex, endIndex, throwOnInvalidSequence)

    override fun equals(receiver: String, other: String, ignoreCase: Boolean): Boolean =
        receiver.equals(other, ignoreCase)

    override fun compareTo(receiver: String, other: String, ignoreCase: Boolean): Int =
        receiver.compareTo(other, ignoreCase)

    override fun substringBefore(receiver: String, delimiter: String): String =
        when (val index = searched(receiver, delimiter).indexOf(delimiter)) {
            -1 -> receiver
            else -> receiver.substring(0, index)
        }

    override fun substringAfter(receiver: String, delimiter: String): String =
        when (val index = searched(receiver, delimiter).indexOf(delimiter)) {
            -1 -> receiver
            else -> receiver.substring(index + delimiter.length)
        }

    override fun substringBeforeLast(receiver: String, delimiter: String): String =
        when (val index = searched(receiver, delimiter).lastIndexOf(delimiter)) {
            -1 -> receiver
            else -> receiver.substring(0, index)
        }

    override fun substringAfterLast(receiver: String, delimiter: String): String =
        when (val index = searched(receiver, delimiter).lastIndexOf(delimiter)) {
            -1 -> receiver
            else -> receiver.substring(index + delimiter.length)
        }

    override fun removeSurrounding(receiver: String, delimiter: String): String =
        receiver.removeSurrounding(delimiter)

    override fun replace(receiver: String, oldChar: Char, newChar: Char): String =
        receiver.replace(oldChar, newChar)

    override fun replaceFirst(receiver: String, oldValue: String, newValue: String): String =
        when (val index = searched(receiver, oldValue).indexOf(oldValue)) {
            -1 -> receiver
            else -> receiver.replaceRange(index, index + oldValue.length, newValue)
        }

    override fun getOrNull(receiver: String, other: Int): Char? = receiver.getOrNull(other)

    override fun toInt(receiver: String): Int = receiver.toInt()

    override fun toLong(receiver: String): Long = receiver.toLong()

    override fun toFloat(receiver: String): Float = receiver.toFloat()

    override fun toDouble(receiver: String): Double = receiver.toDouble()

    override fun toFloatOrNull(receiver: String): Float? = receiver.toFloatOrNull()

    override fun toInt(receiver: String, radix: Int): Int = receiver.toInt(radix)

    override fun toIntOrNull(receiver: String, radix: Int): Int? = receiver.toIntOrNull(radix)

    override fun toLong(receiver: String, radix: Int): Long = receiver.toLong(radix)

    override fun toLongOrNull(receiver: String, radix: Int): Long? = receiver.toLongOrNull(radix)

    override fun toBoolean(receiver: String): Boolean = receiver.toBoolean()

    override fun toBooleanStrict(receiver: String): Boolean = receiver.toBooleanStrict()

    override fun toBooleanStrictOrNull(receiver: String): Boolean? =
        receiver.toBooleanStrictOrNull()

    override fun hexToInt(receiver: String): Int = receiver.hexToInt()

    override fun hexToLong(receiver: String): Long = receiver.hexToLong()

    override fun hexToByteArray(receiver: String): ByteArray = receiver.hexToByteArray()

    override fun lastIndex(receiver: String): Int = receiver.lastIndex

    override fun isNullOrEmpty(receiver: String?): Boolean = receiver.isNullOrEmpty()

    override fun isNullOrBlank(receiver: String?): Boolean = receiver.isNullOrBlank()

    override fun orEmpty(receiver: String?): String = receiver.orEmpty()

    override fun splitToSequence(receiver: String, delimiter: String): Flow<String> =
        searched(receiver, delimiter).splitToSequence(delimiter).asFlow()

    override fun lineSequence(receiver: String): Flow<String> = receiver.lineSequence().asFlow()

    override fun chunkedSequence(receiver: String, size: Int): Flow<String> =
        receiver.chunkedSequence(size).asFlow()

    ///////////////////////////////////////////////////////////////////////////
    // ByteArray
    ///////////////////////////////////////////////////////////////////////////

    override fun copyOfRange(receiver: ByteArray, fromIndex: Int, toIndex: Int): ByteArray =
        receiver.copyOfRange(fromIndex, toIndex)

    override fun contentEquals(receiver: ByteArray, other: ByteArray): Boolean =
        receiver.contentEquals(other)

    override fun plus(receiver: ByteArray, other: ByteArray): ByteArray {
        limits.checkSize(receiver.size.toLong() + other.size)
        return receiver + other
    }

    override fun decodeToString(receiver: ByteArray): String = receiver.decodeToString()

    override fun decodeToString(
        receiver: ByteArray,
        startIndex: Int,
        endIndex: Int,
        throwOnInvalidSequence: Boolean
    ): String = receiver.decodeToString(startIndex, endIndex, throwOnInvalidSequence)

    override fun copyOf(receiver: ByteArray): ByteArray = receiver.copyOf()

    override fun copyOf(receiver: ByteArray, newSize: Int): ByteArray {
        limits.checkSize(newSize)
        return receiver.copyOf(newSize)
    }

    override fun indexOf(receiver: ByteArray, element: Byte): Int = receiver.indexOf(element)

    override fun contains(receiver: ByteArray, element: Byte): Boolean = element in receiver

    override fun toHexString(receiver: ByteArray): String = receiver.toHexString()

    override fun contentToString(receiver: ByteArray): String = receiver.contentToString()

    ///////////////////////////////////////////////////////////////////////////
    // Unsigned numbers
    ///////////////////////////////////////////////////////////////////////////

    override fun plus(receiver: UByte, other: UByte): UInt = receiver + other

    override fun minus(receiver: UByte, other: UByte): UInt = receiver - other

    override fun times(receiver: UByte, other: UByte): UInt = receiver * other

    override fun div(receiver: UByte, other: UByte): UInt = receiver / other

    override fun rem(receiver: UByte, other: UByte): UInt = receiver % other

    override fun and(receiver: UByte, other: UByte): UByte = receiver and other

    override fun or(receiver: UByte, other: UByte): UByte = receiver or other

    override fun xor(receiver: UByte, other: UByte): UByte = receiver xor other

    override fun inv(receiver: UByte): UByte = receiver.inv()

    override fun toByte(receiver: UByte): Byte = receiver.toByte()

    override fun toShort(receiver: UByte): Short = receiver.toShort()

    override fun toInt(receiver: UByte): Int = receiver.toInt()

    override fun toLong(receiver: UByte): Long = receiver.toLong()

    override fun toDouble(receiver: UByte): Double = receiver.toDouble()

    override fun plus(receiver: UShort, other: UShort): UInt = receiver + other

    override fun minus(receiver: UShort, other: UShort): UInt = receiver - other

    override fun times(receiver: UShort, other: UShort): UInt = receiver * other

    override fun div(receiver: UShort, other: UShort): UInt = receiver / other

    override fun rem(receiver: UShort, other: UShort): UInt = receiver % other

    override fun and(receiver: UShort, other: UShort): UShort = receiver and other

    override fun or(receiver: UShort, other: UShort): UShort = receiver or other

    override fun xor(receiver: UShort, other: UShort): UShort = receiver xor other

    override fun inv(receiver: UShort): UShort = receiver.inv()

    override fun toByte(receiver: UShort): Byte = receiver.toByte()

    override fun toShort(receiver: UShort): Short = receiver.toShort()

    override fun toInt(receiver: UShort): Int = receiver.toInt()

    override fun toLong(receiver: UShort): Long = receiver.toLong()

    override fun toDouble(receiver: UShort): Double = receiver.toDouble()

    override fun plus(receiver: UInt, other: UInt): UInt = receiver + other

    override fun minus(receiver: UInt, other: UInt): UInt = receiver - other

    override fun times(receiver: UInt, other: UInt): UInt = receiver * other

    override fun div(receiver: UInt, other: UInt): UInt = receiver / other

    override fun rem(receiver: UInt, other: UInt): UInt = receiver % other

    override fun and(receiver: UInt, other: UInt): UInt = receiver and other

    override fun or(receiver: UInt, other: UInt): UInt = receiver or other

    override fun xor(receiver: UInt, other: UInt): UInt = receiver xor other

    override fun inv(receiver: UInt): UInt = receiver.inv()

    override fun shl(receiver: UInt, bitCount: Int): UInt = receiver shl bitCount

    override fun shr(receiver: UInt, bitCount: Int): UInt = receiver shr bitCount

    override fun toByte(receiver: UInt): Byte = receiver.toByte()

    override fun toShort(receiver: UInt): Short = receiver.toShort()

    override fun toInt(receiver: UInt): Int = receiver.toInt()

    override fun toLong(receiver: UInt): Long = receiver.toLong()

    override fun toDouble(receiver: UInt): Double = receiver.toDouble()

    override fun plus(receiver: ULong, other: ULong): ULong = receiver + other

    override fun minus(receiver: ULong, other: ULong): ULong = receiver - other

    override fun times(receiver: ULong, other: ULong): ULong = receiver * other

    override fun div(receiver: ULong, other: ULong): ULong = receiver / other

    override fun rem(receiver: ULong, other: ULong): ULong = receiver % other

    override fun and(receiver: ULong, other: ULong): ULong = receiver and other

    override fun or(receiver: ULong, other: ULong): ULong = receiver or other

    override fun xor(receiver: ULong, other: ULong): ULong = receiver xor other

    override fun inv(receiver: ULong): ULong = receiver.inv()

    override fun shl(receiver: ULong, bitCount: Int): ULong = receiver shl bitCount

    override fun shr(receiver: ULong, bitCount: Int): ULong = receiver shr bitCount

    override fun toByte(receiver: ULong): Byte = receiver.toByte()

    override fun toShort(receiver: ULong): Short = receiver.toShort()

    override fun toInt(receiver: ULong): Int = receiver.toInt()

    override fun toLong(receiver: ULong): Long = receiver.toLong()

    override fun toDouble(receiver: ULong): Double = receiver.toDouble()

    override fun toUByte(receiver: Int): UByte = receiver.toUByte()

    override fun toUShort(receiver: Int): UShort = receiver.toUShort()

    override fun toUInt(receiver: Int): UInt = receiver.toUInt()

    override fun toULong(receiver: Int): ULong = receiver.toULong()

    override fun toUByte(receiver: Long): UByte = receiver.toUByte()

    override fun toUShort(receiver: Long): UShort = receiver.toUShort()

    override fun toUInt(receiver: Long): UInt = receiver.toUInt()

    override fun toULong(receiver: Long): ULong = receiver.toULong()

    ///////////////////////////////////////////////////////////////////////////
    // Duration
    ///////////////////////////////////////////////////////////////////////////

    override fun nanoseconds(receiver: Int): Duration = receiver.nanoseconds

    override fun microseconds(receiver: Int): Duration = receiver.microseconds

    override fun milliseconds(receiver: Int): Duration = receiver.milliseconds

    override fun seconds(receiver: Int): Duration = receiver.seconds

    override fun minutes(receiver: Int): Duration = receiver.minutes

    override fun hours(receiver: Int): Duration = receiver.hours

    override fun days(receiver: Int): Duration = receiver.days

    override fun toDuration(receiver: Int, unit: DurationUnit): Duration = receiver.toDuration(unit)

    override fun nanoseconds(receiver: Long): Duration = receiver.nanoseconds

    override fun microseconds(receiver: Long): Duration = receiver.microseconds

    override fun milliseconds(receiver: Long): Duration = receiver.milliseconds

    override fun seconds(receiver: Long): Duration = receiver.seconds

    override fun minutes(receiver: Long): Duration = receiver.minutes

    override fun hours(receiver: Long): Duration = receiver.hours

    override fun days(receiver: Long): Duration = receiver.days

    override fun toDuration(receiver: Long, unit: DurationUnit): Duration =
        receiver.toDuration(unit)

    override fun nanoseconds(receiver: Double): Duration = receiver.nanoseconds

    override fun microseconds(receiver: Double): Duration = receiver.microseconds

    override fun milliseconds(receiver: Double): Duration = receiver.milliseconds

    override fun seconds(receiver: Double): Duration = receiver.seconds

    override fun minutes(receiver: Double): Duration = receiver.minutes

    override fun hours(receiver: Double): Duration = receiver.hours

    override fun days(receiver: Double): Duration = receiver.days

    override fun toDuration(receiver: Double, unit: DurationUnit): Duration =
        receiver.toDuration(unit)

    override fun plus(receiver: Duration, other: Duration): Duration = receiver + other

    override fun minus(receiver: Duration, other: Duration): Duration = receiver - other

    override fun times(receiver: Duration, other: Int): Duration = receiver * other

    override fun times(receiver: Duration, other: Double): Duration = receiver * other

    override fun div(receiver: Duration, other: Int): Duration = receiver / other

    override fun div(receiver: Duration, other: Double): Duration = receiver / other

    override fun div(receiver: Duration, other: Duration): Double = receiver / other

    override fun unaryMinus(receiver: Duration): Duration = -receiver

    override fun coerceAtLeast(receiver: Duration, other: Duration): Duration =
        receiver.coerceAtLeast(other)

    override fun coerceAtMost(receiver: Duration, other: Duration): Duration =
        receiver.coerceAtMost(other)

    override fun coerceIn(
        receiver: Duration,
        minimumValue: Duration,
        maximumValue: Duration
    ): Duration = receiver.coerceIn(minimumValue, maximumValue)

    override fun isNegative(receiver: Duration): Boolean = receiver.isNegative()

    override fun isPositive(receiver: Duration): Boolean = receiver.isPositive()

    override fun isInfinite(receiver: Duration): Boolean = receiver.isInfinite()

    override fun isFinite(receiver: Duration): Boolean = receiver.isFinite()

    override fun toDouble(receiver: Duration, unit: DurationUnit): Double = receiver.toDouble(unit)

    override fun toLong(receiver: Duration, unit: DurationUnit): Long = receiver.toLong(unit)

    override fun toIsoString(receiver: Duration): String = receiver.toIsoString()

    override fun absoluteValue(receiver: Duration): Duration = receiver.absoluteValue

    override fun inWholeNanoseconds(receiver: Duration): Long = receiver.inWholeNanoseconds

    override fun inWholeMicroseconds(receiver: Duration): Long = receiver.inWholeMicroseconds

    override fun inWholeMilliseconds(receiver: Duration): Long = receiver.inWholeMilliseconds

    override fun inWholeSeconds(receiver: Duration): Long = receiver.inWholeSeconds

    override fun inWholeMinutes(receiver: Duration): Long = receiver.inWholeMinutes

    override fun inWholeHours(receiver: Duration): Long = receiver.inWholeHours

    override fun inWholeDays(receiver: Duration): Long = receiver.inWholeDays

    override fun parse(receiver: Duration.Companion, value: String): Duration =
        receiver.parse(value)

    override fun parseIsoString(receiver: Duration.Companion, value: String): Duration =
        receiver.parseIsoString(value)

    override fun parseOrNull(receiver: Duration.Companion, value: String): Duration? =
        receiver.parseOrNull(value)

    override fun parseIsoStringOrNull(receiver: Duration.Companion, value: String): Duration? =
        receiver.parseIsoStringOrNull(value)

    ///////////////////////////////////////////////////////////////////////////
    // Instant
    ///////////////////////////////////////////////////////////////////////////

    override fun fromEpochSeconds(
        receiver: Instant.Companion,
        epochSeconds: Long,
        nanosecondAdjustment: Int
    ): Instant = receiver.fromEpochSeconds(epochSeconds, nanosecondAdjustment)

    override fun fromEpochMilliseconds(receiver: Instant.Companion, value: Long): Instant =
        receiver.fromEpochMilliseconds(value)

    override fun parse(receiver: Instant.Companion, value: String): Instant = receiver.parse(value)

    override fun parseOrNull(receiver: Instant.Companion, value: String): Instant? =
        receiver.parseOrNull(value)

    override fun toEpochMilliseconds(receiver: Instant): Long = receiver.toEpochMilliseconds()

    override fun epochSeconds(receiver: Instant): Long = receiver.epochSeconds

    override fun nanosecondsOfSecond(receiver: Instant): Int = receiver.nanosecondsOfSecond

    override fun isDistantPast(receiver: Instant): Boolean = receiver.isDistantPast

    override fun isDistantFuture(receiver: Instant): Boolean = receiver.isDistantFuture

    override fun plus(receiver: Instant, other: Duration): Instant = receiver + other

    override fun minus(receiver: Instant, other: Duration): Instant = receiver - other

    override fun minus(receiver: Instant, other: Instant): Duration = receiver - other

    override fun now(receiver: Clock.System): Instant = receiver.now()

    ///////////////////////////////////////////////////////////////////////////
    // Uuid
    ///////////////////////////////////////////////////////////////////////////

    override fun parse(receiver: Uuid.Companion, value: String): Uuid = receiver.parse(value)

    override fun fromLongs(
        receiver: Uuid.Companion,
        mostSignificantBits: Long,
        leastSignificantBits: Long
    ): Uuid = receiver.fromLongs(mostSignificantBits, leastSignificantBits)

    override fun random(receiver: Uuid.Companion): Uuid = receiver.random()

    override fun parseHex(receiver: Uuid.Companion, value: String): Uuid = receiver.parseHex(value)

    override fun fromByteArray(receiver: Uuid.Companion, value: ByteArray): Uuid =
        receiver.fromByteArray(value)

    override fun toHexString(receiver: Uuid): String = receiver.toHexString()

    override fun toByteArray(receiver: Uuid): ByteArray = receiver.toByteArray()

    ///////////////////////////////////////////////////////////////////////////
    // Regex
    ///////////////////////////////////////////////////////////////////////////

    override fun toRegex(receiver: String): Regex = receiver.toRegex()

    override fun toRegex(receiver: String, option: RegexOption): Regex = receiver.toRegex(option)

    override fun toRegex(receiver: String, options: Set<RegexOption>): Regex =
        receiver.toRegex(options)

    override fun fromLiteral(receiver: Regex.Companion, literal: String): Regex =
        receiver.fromLiteral(literal)

    override fun escape(receiver: Regex.Companion, literal: String): String =
        receiver.escape(literal)

    override fun escapeReplacement(receiver: Regex.Companion, literal: String): String =
        receiver.escapeReplacement(literal)

    override fun pattern(receiver: Regex): String = receiver.pattern

    override fun options(receiver: Regex): Set<RegexOption> = receiver.options

    override fun matches(receiver: Regex, input: String): Boolean =
        receiver.matches(matched(input))

    override fun containsMatchIn(receiver: Regex, input: String): Boolean =
        receiver.containsMatchIn(matched(input))

    override fun matchesAt(receiver: Regex, input: String, index: Int): Boolean =
        receiver.matchesAt(matched(input), index)

    override fun find(receiver: Regex, input: String, startIndex: Int): MatchResult? =
        receiver.find(matched(input), startIndex)

    override fun findAll(receiver: Regex, input: String, startIndex: Int): Flow<MatchResult> =
        receiver.findAll(matched(input), startIndex).asFlow()

    override fun matchEntire(receiver: Regex, input: String): MatchResult? =
        receiver.matchEntire(matched(input))

    override fun matchAt(receiver: Regex, input: String, index: Int): MatchResult? =
        receiver.matchAt(matched(input), index)

    override fun replace(receiver: Regex, input: String, replacement: String): String {
        receiver.checkReplaced(input, replacement)
        return receiver.replace(matched(input), replacement)
    }

    override fun replace(
        receiver: Regex,
        input: String,
        transform: (MatchResult) -> String
    ): String = receiver.replace(matched(input), checked(input, transform))

    override fun replaceFirst(receiver: Regex, input: String, replacement: String): String {
        receiver.checkReplaced(input, replacement, matches = 1)
        return receiver.replaceFirst(matched(input), replacement)
    }

    override fun split(receiver: Regex, input: String, limit: Int): List<String> =
        receiver.splitToSequence(matched(input), limit).parts()

    override fun splitToSequence(receiver: Regex, input: String, limit: Int): Flow<String> =
        receiver.splitToSequence(matched(input), limit).asFlow()

    override fun matches(receiver: String, regex: Regex): Boolean =
        regex.matches(matched(receiver))

    override fun contains(receiver: String, regex: Regex): Boolean =
        regex.containsMatchIn(matched(receiver))

    override fun replace(receiver: String, regex: Regex, replacement: String): String {
        regex.checkReplaced(receiver, replacement)
        return regex.replace(matched(receiver), replacement)
    }

    override fun replace(
        receiver: String,
        regex: Regex,
        transform: (MatchResult) -> String
    ): String = regex.replace(matched(receiver), checked(receiver, transform))

    override fun replaceFirst(receiver: String, regex: Regex, replacement: String): String {
        regex.checkReplaced(receiver, replacement, matches = 1)
        return regex.replaceFirst(matched(receiver), replacement)
    }

    // The replaced text may grow past the limit, which is refused before it exists. A group
    // reference stands for at most its whole match, so the bound may refuse a text that fits.
    private fun Regex.checkReplaced(
        input: String,
        replacement: String,
        matches: Int = Int.MAX_VALUE
    ) {
        val references = replacement.count { it == '$' }
        var length = input.length.toLong()

        findAll(matched(input)).take(matches).forEach { match ->
            val matched = match.range.last - match.range.first + 1
            length += replacement.length - matched + references.toLong() * matched
        }

        limits.checkLength(length)
    }

    // Checks the length of the text as each match is replaced.
    private fun checked(
        input: String,
        transform: (MatchResult) -> String
    ): (MatchResult) -> String {
        var length = input.length.toLong()

        return { match ->
            val replaced = transform(match)
            length += replaced.length - match.value.length
            limits.checkLength(length)
            replaced
        }
    }

    override fun split(receiver: String, regex: Regex, limit: Int): List<String> =
        regex.splitToSequence(matched(receiver), limit).parts()

    override fun splitToSequence(receiver: String, regex: Regex, limit: Int): Flow<String> =
        regex.splitToSequence(matched(receiver), limit).asFlow()

    // The parts of a split, checked as they come, so a text cut in more parts than a list holds
    // fails before it is cut whole.
    private fun Sequence<String>.parts(): List<String> {
        val parts = ArrayList<String>()

        forEach { part ->
            limits.checkSize(parts.size + 1)
            parts += part
        }

        return parts
    }

    // The text that a regex reads, which spends the instructions of the invocation as it goes.
    private fun matched(input: String): CharSequence = RunningInvocation.matched(input)

    // The text that a search for the pattern reads, which spends as it goes when long.
    private fun searched(text: String, pattern: String): CharSequence =
        RunningInvocation.searched(text, pattern.length)

    ///////////////////////////////////////////////////////////////////////////
    // MatchResult
    ///////////////////////////////////////////////////////////////////////////

    override fun value(receiver: MatchResult): String = receiver.value

    override fun groupValues(receiver: MatchResult): List<String> = receiver.groupValues

    override fun next(receiver: MatchResult): MatchResult? = receiver.next()

    ///////////////////////////////////////////////////////////////////////////
    // Random
    ///////////////////////////////////////////////////////////////////////////

    override fun nextInt(receiver: Random.Default): Int = receiver.nextInt()

    override fun nextInt(receiver: Random.Default, value: Int): Int = receiver.nextInt(value)

    override fun nextInt(receiver: Random.Default, from: Int, until: Int): Int =
        receiver.nextInt(from, until)

    override fun nextLong(receiver: Random.Default): Long = receiver.nextLong()

    override fun nextLong(receiver: Random.Default, value: Long): Long = receiver.nextLong(value)

    override fun nextLong(receiver: Random.Default, from: Long, until: Long): Long =
        receiver.nextLong(from, until)

    override fun nextDouble(receiver: Random.Default): Double = receiver.nextDouble()

    override fun nextDouble(receiver: Random.Default, value: Double): Double =
        receiver.nextDouble(value)

    override fun nextDouble(receiver: Random.Default, from: Double, until: Double): Double =
        receiver.nextDouble(from, until)

    override fun nextBoolean(receiver: Random.Default): Boolean = receiver.nextBoolean()

    override fun nextBytes(receiver: Random.Default, value: Int): ByteArray {
        limits.checkSize(value)
        return receiver.nextBytes(value)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Base64
    ///////////////////////////////////////////////////////////////////////////

    override fun encode(receiver: Base64.Default, value: ByteArray): String = receiver.encode(value)

    override fun decode(receiver: Base64.Default, value: String): ByteArray = receiver.decode(value)
}
