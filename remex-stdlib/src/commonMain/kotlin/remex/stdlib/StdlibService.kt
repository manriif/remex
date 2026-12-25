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
// The service mirrors members of the Kotlin types, like UByte.plus, as extensions programs call.
@file:Suppress("EXTENSION_SHADOWED_BY_MEMBER")

package remex.stdlib

import kotlinx.coroutines.flow.Flow
import remex.annotation.Composite
import remex.annotation.Crossinline
import remex.annotation.Inline
import remex.annotation.ProgramOnly
import remex.annotation.Service
import kotlin.io.encoding.Base64
import kotlin.jvm.JvmName
import kotlin.random.Random
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.DurationUnit
import kotlin.time.Instant
import kotlin.uuid.Uuid

/**
 * The id of the standard library service.
 */
public const val STDLIB_SERVICE: String = "remex.stdlib.StdlibService"

/**
 * The standard library of programs: the Kotlin functions and properties that programs call, like
 * `text.Trim()` or `Sqrt(value)`. Every client and server environment holds it.
 *
 * Each declaration behaves like its Kotlin counterpart, failures included. Its faults are the
 * Kotlin throwables that every client can rebuild.
 */
@Service(
    id = STDLIB_SERVICE,
    composites = [
        Composite(Duration::class, DurationMapper::class),
        Composite(DurationUnit::class, DurationUnitMapper::class),
        Composite(UByte::class, UByteMapper::class),
        Composite(UShort::class, UShortMapper::class),
        Composite(UInt::class, UIntMapper::class),
        Composite(ULong::class, ULongMapper::class),
        Composite(Instant::class, InstantMapper::class),
        Composite(Uuid::class, UuidMapper::class),
        Composite(Regex::class, RegexMapper::class),
        Composite(RegexOption::class, RegexOptionMapper::class)
    ],
    faults = [
        Throwable::class,
        Error::class,
        AssertionError::class,
        NotImplementedError::class,
        Exception::class,
        CharacterCodingException::class,
        RuntimeException::class,
        ArithmeticException::class,
        ClassCastException::class,
        ConcurrentModificationException::class,
        IllegalArgumentException::class,
        NumberFormatException::class,
        IllegalStateException::class,
        IndexOutOfBoundsException::class,
        NoSuchElementException::class,
        NoWhenBranchMatchedException::class,
        NullPointerException::class,
        UnsupportedOperationException::class
    ],
    handles = [MatchResult::class]
)
@ProgramOnly
public interface StdlibService {

    ///////////////////////////////////////////////////////////////////////////
    // Math
    ///////////////////////////////////////////////////////////////////////////

    // kotlin.math, on Double

    /**
     * Returns the positive square root of [value].
     */
    public fun sqrt(value: Double): Double

    /**
     * Returns the cube root of [value].
     */
    public fun cbrt(value: Double): Double

    /**
     * Returns Euler's number e raised to the power of [value].
     */
    public fun exp(value: Double): Double

    /**
     * Returns the natural logarithm of [value].
     */
    public fun ln(value: Double): Double

    /**
     * Returns the logarithm of [value] to base 10.
     */
    public fun log10(value: Double): Double

    /**
     * Returns the logarithm of [value] to base 2.
     */
    public fun log2(value: Double): Double

    /**
     * Returns the sine of the angle [value], in radians.
     */
    public fun sin(value: Double): Double

    /**
     * Returns the cosine of the angle [value], in radians.
     */
    public fun cos(value: Double): Double

    /**
     * Returns the tangent of the angle [value], in radians.
     */
    public fun tan(value: Double): Double

    /**
     * Returns the arc sine of [value], in radians.
     */
    public fun asin(value: Double): Double

    /**
     * Returns the arc cosine of [value], in radians.
     */
    public fun acos(value: Double): Double

    /**
     * Returns the arc tangent of [value], in radians.
     */
    public fun atan(value: Double): Double

    /**
     * Rounds [value] to an integer towards negative infinity.
     */
    public fun floor(value: Double): Double

    /**
     * Rounds [value] to an integer towards positive infinity.
     */
    public fun ceil(value: Double): Double

    /**
     * Rounds [value] to the closest integer, a tie to the even one.
     */
    public fun round(value: Double): Double

    /**
     * Rounds [value] to an integer towards zero.
     */
    public fun truncate(value: Double): Double

    /**
     * Returns the logarithm of [value] to the base [other].
     */
    public fun log(value: Double, other: Double): Double

    /**
     * Returns the angle of the point ([other], [value]) from the positive x axis, in radians, like
     * Kotlin's `atan2(y, x)`.
     */
    public fun atan2(value: Double, other: Double): Double

    /**
     * Returns the square root of [value] squared plus [other] squared, without an intermediate
     * overflow or underflow.
     */
    public fun hypot(value: Double, other: Double): Double

    // kotlin.math, on Float

    /**
     * Returns the positive square root of [value].
     */
    public fun sqrt(value: Float): Float

    /**
     * Returns the cube root of [value].
     */
    public fun cbrt(value: Float): Float

    /**
     * Returns Euler's number e raised to the power of [value].
     */
    public fun exp(value: Float): Float

    /**
     * Returns the natural logarithm of [value].
     */
    public fun ln(value: Float): Float

    /**
     * Returns the logarithm of [value] to base 10.
     */
    public fun log10(value: Float): Float

    /**
     * Returns the logarithm of [value] to base 2.
     */
    public fun log2(value: Float): Float

    /**
     * Returns the sine of the angle [value], in radians.
     */
    public fun sin(value: Float): Float

    /**
     * Returns the cosine of the angle [value], in radians.
     */
    public fun cos(value: Float): Float

    /**
     * Returns the tangent of the angle [value], in radians.
     */
    public fun tan(value: Float): Float

    /**
     * Returns the arc sine of [value], in radians.
     */
    public fun asin(value: Float): Float

    /**
     * Returns the arc cosine of [value], in radians.
     */
    public fun acos(value: Float): Float

    /**
     * Returns the arc tangent of [value], in radians.
     */
    public fun atan(value: Float): Float

    /**
     * Rounds [value] to an integer towards negative infinity.
     */
    public fun floor(value: Float): Float

    /**
     * Rounds [value] to an integer towards positive infinity.
     */
    public fun ceil(value: Float): Float

    /**
     * Rounds [value] to the closest integer, a tie to the even one.
     */
    public fun round(value: Float): Float

    /**
     * Rounds [value] to an integer towards zero.
     */
    public fun truncate(value: Float): Float

    /**
     * Returns the logarithm of [value] to the base [other].
     */
    public fun log(value: Float, other: Float): Float

    /**
     * Returns the angle of the point ([other], [value]) from the positive x axis, in radians, like
     * Kotlin's `atan2(y, x)`.
     */
    public fun atan2(value: Float, other: Float): Float

    /**
     * Returns the square root of [value] squared plus [other] squared, without an intermediate
     * overflow or underflow.
     */
    public fun hypot(value: Float, other: Float): Float

    // kotlin.math, on every number

    /**
     * Returns the absolute value of [value].
     */
    public fun abs(value: Int): Int

    /**
     * Returns the absolute value of [value].
     */
    public fun abs(value: Long): Long

    /**
     * Returns the absolute value of [value].
     */
    public fun abs(value: Float): Float

    /**
     * Returns the absolute value of [value].
     */
    public fun abs(value: Double): Double

    /**
     * Returns the smaller of [value] and [other].
     */
    public fun min(value: Int, other: Int): Int

    /**
     * Returns the greater of [value] and [other].
     */
    public fun max(value: Int, other: Int): Int

    /**
     * Returns the smaller of [value] and [other].
     */
    public fun min(value: Long, other: Long): Long

    /**
     * Returns the greater of [value] and [other].
     */
    public fun max(value: Long, other: Long): Long

    /**
     * Returns the smaller of [value] and [other].
     */
    public fun min(value: Float, other: Float): Float

    /**
     * Returns the greater of [value] and [other].
     */
    public fun max(value: Float, other: Float): Float

    /**
     * Returns the smaller of [value] and [other].
     */
    public fun min(value: Double, other: Double): Double

    /**
     * Returns the greater of [value] and [other].
     */
    public fun max(value: Double, other: Double): Double

    ///////////////////////////////////////////////////////////////////////////
    // Numbers
    ///////////////////////////////////////////////////////////////////////////

    // Int

    /**
     * Counts the 1 bits of the binary representation of this number.
     */
    public fun Int.countOneBits(): Int

    /**
     * Counts the 0 bits that start the binary representation of this number.
     */
    public fun Int.countLeadingZeroBits(): Int

    /**
     * Counts the 0 bits that end the binary representation of this number.
     */
    public fun Int.countTrailingZeroBits(): Int

    /**
     * Returns this number with only its highest 1 bit, or zero if it has none.
     */
    public fun Int.takeHighestOneBit(): Int

    /**
     * Returns this number with only its lowest 1 bit, or zero if it has none.
     */
    public fun Int.takeLowestOneBit(): Int

    /**
     * Returns this value if it is not less than [other], or [other] otherwise.
     */
    public fun Int.coerceAtLeast(other: Int): Int

    /**
     * Returns this value if it is not greater than [other], or [other] otherwise.
     */
    public fun Int.coerceAtMost(other: Int): Int

    /**
     * Returns this value if it is from [minimumValue] to [maximumValue], or the bound that it
     * passes otherwise.
     *
     * @throws IllegalArgumentException if [minimumValue] is greater than [maximumValue]
     */
    public fun Int.coerceIn(minimumValue: Int, maximumValue: Int): Int

    /**
     * Returns the remainder of the floored division of this number by [other], which has the sign
     * of [other].
     */
    public fun Int.mod(other: Int): Int

    /**
     * Divides this number by [other], and rounds the quotient towards negative infinity.
     */
    public fun Int.floorDiv(other: Int): Int

    /**
     * Rotates the binary representation of this number left by [other] bits.
     */
    public fun Int.rotateLeft(other: Int): Int

    /**
     * Rotates the binary representation of this number right by [other] bits.
     */
    public fun Int.rotateRight(other: Int): Int

    /**
     * Returns the text of this number in the radix [other].
     *
     * @throws IllegalArgumentException if [other] is not a valid radix
     */
    public fun Int.toString(other: Int): String

    /**
     * Returns the hexadecimal digits of this number, with its leading zeros.
     */
    public fun Int.toHexString(): String

    /**
     * Returns the character of this decimal digit.
     *
     * @throws IllegalArgumentException if it is not from 0 to 9
     */
    public fun Int.digitToChar(): Char

    // Long

    /**
     * Counts the 1 bits of the binary representation of this number.
     */
    public fun Long.countOneBits(): Int

    /**
     * Counts the 0 bits that start the binary representation of this number.
     */
    public fun Long.countLeadingZeroBits(): Int

    /**
     * Counts the 0 bits that end the binary representation of this number.
     */
    public fun Long.countTrailingZeroBits(): Int

    /**
     * Returns this number with only its highest 1 bit, or zero if it has none.
     */
    public fun Long.takeHighestOneBit(): Long

    /**
     * Returns this number with only its lowest 1 bit, or zero if it has none.
     */
    public fun Long.takeLowestOneBit(): Long

    /**
     * Returns this value if it is not less than [other], or [other] otherwise.
     */
    public fun Long.coerceAtLeast(other: Long): Long

    /**
     * Returns this value if it is not greater than [other], or [other] otherwise.
     */
    public fun Long.coerceAtMost(other: Long): Long

    /**
     * Returns this value if it is from [minimumValue] to [maximumValue], or the bound that it
     * passes otherwise.
     *
     * @throws IllegalArgumentException if [minimumValue] is greater than [maximumValue]
     */
    public fun Long.coerceIn(minimumValue: Long, maximumValue: Long): Long

    /**
     * Returns the remainder of the floored division of this number by [other], which has the sign
     * of [other].
     */
    public fun Long.mod(other: Long): Long

    /**
     * Divides this number by [other], and rounds the quotient towards negative infinity.
     */
    public fun Long.floorDiv(other: Long): Long

    /**
     * Rotates the binary representation of this number left by [other] bits.
     */
    public fun Long.rotateLeft(other: Int): Long

    /**
     * Rotates the binary representation of this number right by [other] bits.
     */
    public fun Long.rotateRight(other: Int): Long

    /**
     * Returns the text of this number in the radix [other].
     *
     * @throws IllegalArgumentException if [other] is not a valid radix
     */
    public fun Long.toString(other: Int): String

    /**
     * Returns the hexadecimal digits of this number, with its leading zeros.
     */
    public fun Long.toHexString(): String

    // Float

    /**
     * Tells whether this value is not a number.
     */
    public fun Float.isNaN(): Boolean

    /**
     * Tells whether this value is infinite.
     */
    public fun Float.isInfinite(): Boolean

    /**
     * Tells whether this value is neither infinite nor NaN.
     */
    public fun Float.isFinite(): Boolean

    /**
     * Rounds this value to the closest `Int`, a tie towards positive infinity. A value beyond the
     * range of `Int` gives its bound.
     *
     * @throws IllegalArgumentException if this value is NaN
     */
    public fun Float.roundToInt(): Int

    /**
     * Rounds this value to the closest `Long`, a tie towards positive infinity. A value beyond the
     * range of `Long` gives its bound.
     *
     * @throws IllegalArgumentException if this value is NaN
     */
    public fun Float.roundToLong(): Long

    /**
     * Raises this value to the power [other].
     */
    public fun Float.pow(other: Float): Float

    /**
     * Raises this value to the power [other].
     */
    public fun Float.pow(other: Int): Float

    /**
     * Returns this value with the sign of [other].
     */
    public fun Float.withSign(other: Float): Float

    /**
     * Returns this value with the sign of [other].
     */
    public fun Float.withSign(other: Int): Float

    /**
     * Returns this value if it is not less than [other], or [other] otherwise.
     */
    public fun Float.coerceAtLeast(other: Float): Float

    /**
     * Returns this value if it is not greater than [other], or [other] otherwise.
     */
    public fun Float.coerceAtMost(other: Float): Float

    /**
     * Returns this value if it is from [minimumValue] to [maximumValue], or the bound that it
     * passes otherwise.
     *
     * @throws IllegalArgumentException if [minimumValue] is greater than [maximumValue]
     */
    public fun Float.coerceIn(minimumValue: Float, maximumValue: Float): Float

    // Double

    /**
     * Tells whether this value is not a number.
     */
    public fun Double.isNaN(): Boolean

    /**
     * Tells whether this value is infinite.
     */
    public fun Double.isInfinite(): Boolean

    /**
     * Tells whether this value is neither infinite nor NaN.
     */
    public fun Double.isFinite(): Boolean

    /**
     * Rounds this value to the closest `Int`, a tie towards positive infinity. A value beyond the
     * range of `Int` gives its bound.
     *
     * @throws IllegalArgumentException if this value is NaN
     */
    public fun Double.roundToInt(): Int

    /**
     * Rounds this value to the closest `Long`, a tie towards positive infinity. A value beyond the
     * range of `Long` gives its bound.
     *
     * @throws IllegalArgumentException if this value is NaN
     */
    public fun Double.roundToLong(): Long

    /**
     * Raises this value to the power [other].
     */
    public fun Double.pow(other: Double): Double

    /**
     * Raises this value to the power [other].
     */
    public fun Double.pow(other: Int): Double

    /**
     * Returns this value with the sign of [other].
     */
    public fun Double.withSign(other: Double): Double

    /**
     * Returns this value with the sign of [other].
     */
    public fun Double.withSign(other: Int): Double

    /**
     * Returns this value if it is not less than [other], or [other] otherwise.
     */
    public fun Double.coerceAtLeast(other: Double): Double

    /**
     * Returns this value if it is not greater than [other], or [other] otherwise.
     */
    public fun Double.coerceAtMost(other: Double): Double

    /**
     * Returns this value if it is from [minimumValue] to [maximumValue], or the bound that it
     * passes otherwise.
     *
     * @throws IllegalArgumentException if [minimumValue] is greater than [maximumValue]
     */
    public fun Double.coerceIn(minimumValue: Double, maximumValue: Double): Double

    ///////////////////////////////////////////////////////////////////////////
    // Char
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Tells whether this character is a digit.
     */
    public fun Char.isDigit(): Boolean

    /**
     * Tells whether this character is a letter.
     */
    public fun Char.isLetter(): Boolean

    /**
     * Tells whether this character is a letter or a digit.
     */
    public fun Char.isLetterOrDigit(): Boolean

    /**
     * Tells whether this character is a whitespace.
     */
    public fun Char.isWhitespace(): Boolean

    /**
     * Tells whether this character is upper case.
     */
    public fun Char.isUpperCase(): Boolean

    /**
     * Tells whether this character is lower case.
     */
    public fun Char.isLowerCase(): Boolean

    /**
     * Converts this character to upper case, by the Unicode rules of the invariant locale.
     */
    public fun Char.uppercaseChar(): Char

    /**
     * Converts this character to lower case, by the Unicode rules of the invariant locale.
     */
    public fun Char.lowercaseChar(): Char

    /**
     * Converts this character to upper case, by the Unicode rules of the invariant locale. It gives
     * a string, since a character may map to several.
     */
    public fun Char.uppercase(): String

    /**
     * Converts this character to lower case, by the Unicode rules of the invariant locale. It gives
     * a string, since a character may map to several.
     */
    public fun Char.lowercase(): String

    /**
     * Returns the value of this decimal digit.
     *
     * @throws IllegalArgumentException if it is not a decimal digit
     */
    public fun Char.digitToInt(): Int

    /**
     * Returns the value of this decimal digit, or `null` if it is not one.
     */
    public fun Char.digitToIntOrNull(): Int?

    /**
     * Returns the value of this digit in [radix].
     *
     * @throws IllegalArgumentException if it is not a digit of [radix], or [radix] is not valid
     */
    public fun Char.digitToInt(radix: Int): Int

    /**
     * Returns the value of this digit in [radix], or `null` if it is not a digit of [radix].
     *
     * @throws IllegalArgumentException if [radix] is not valid
     */
    public fun Char.digitToIntOrNull(radix: Int): Int?

    /**
     * Tells whether this character equals [other], ignoring case when [ignoreCase] is true.
     */
    public fun Char.equals(other: Char, ignoreCase: Boolean): Boolean

    /**
     * Converts this character to title case, as a string.
     */
    public fun Char.titlecase(): String

    ///////////////////////////////////////////////////////////////////////////
    // String
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Converts this string to lower case, by the Unicode rules of the invariant locale.
     */
    public fun String.lowercase(): String

    /**
     * Converts this string to upper case, by the Unicode rules of the invariant locale.
     */
    public fun String.uppercase(): String

    /**
     * Returns this string without its leading and trailing whitespace.
     */
    public fun String.trim(): String

    /**
     * Returns this string without its leading whitespace.
     */
    public fun String.trimStart(): String

    /**
     * Returns this string without its trailing whitespace.
     */
    public fun String.trimEnd(): String

    /**
     * Returns the characters of this string in reverse order.
     */
    public fun String.reversed(): String

    /**
     * Tells whether this string is empty or holds only whitespace.
     */
    public fun String.isBlank(): Boolean

    /**
     * Tells whether this string holds a character that is not a whitespace.
     */
    public fun String.isNotBlank(): Boolean

    /**
     * Returns the first character.
     *
     * @throws NoSuchElementException if it is empty
     */
    public fun String.first(): Char

    /**
     * Returns the last character.
     *
     * @throws NoSuchElementException if it is empty
     */
    public fun String.last(): Char

    /**
     * Returns the first character, or `null` if the string is empty.
     */
    public fun String.firstOrNull(): Char?

    /**
     * Returns the last character, or `null` if the string is empty.
     */
    public fun String.lastOrNull(): Char?

    /**
     * Returns the substring from the index [other] to the end.
     *
     * @throws IndexOutOfBoundsException if [other] is out of bounds
     */
    public fun String.substring(other: Int): String

    /**
     * Returns the substring from [startIndex], included, to [endIndex], excluded.
     *
     * @throws IndexOutOfBoundsException if an index is out of bounds
     */
    public fun String.substring(startIndex: Int, endIndex: Int): String

    /**
     * Returns the first [other] characters, or the whole string if it is shorter.
     *
     * @throws IllegalArgumentException if [other] is negative
     */
    public fun String.take(other: Int): String

    /**
     * Returns this string without its first [other] characters.
     *
     * @throws IllegalArgumentException if [other] is negative
     */
    public fun String.drop(other: Int): String

    /**
     * Returns the last [other] characters, or the whole string if it is shorter.
     *
     * @throws IllegalArgumentException if [other] is negative
     */
    public fun String.takeLast(other: Int): String

    /**
     * Returns this string without its last [other] characters.
     *
     * @throws IllegalArgumentException if [other] is negative
     */
    public fun String.dropLast(other: Int): String

    /**
     * Returns this string repeated [other] times.
     *
     * @throws IllegalArgumentException if [other] is negative
     */
    public fun String.repeat(other: Int): String

    /**
     * Returns the index of the first occurrence of [string] from [startIndex], or -1 if there is
     * none. Case is ignored when [ignoreCase] is true.
     */
    public fun String.indexOf(string: String, startIndex: Int = 0, ignoreCase: Boolean = false): Int

    /**
     * Returns the index of the first occurrence of [char] from [startIndex], or -1 if there is
     * none. Case is ignored when [ignoreCase] is true.
     */
    public fun String.indexOf(char: Char, startIndex: Int = 0, ignoreCase: Boolean = false): Int

    /**
     * Returns the index of the last occurrence of [string], searching backward from [startIndex],
     * or -1 if there is none. Case is ignored when [ignoreCase] is true.
     */
    public fun String.lastIndexOf(
        string: String,
        startIndex: Int = length - 1,
        ignoreCase: Boolean = false
    ): Int

    /**
     * Returns the index of the last occurrence of [char], searching backward from [startIndex], or
     * -1 if there is none. Case is ignored when [ignoreCase] is true.
     */
    public fun String.lastIndexOf(
        char: Char,
        startIndex: Int = length - 1,
        ignoreCase: Boolean = false
    ): Int

    /**
     * Returns this string without the prefix [other], if it starts with it.
     */
    public fun String.removePrefix(other: String): String

    /**
     * Returns this string without the suffix [other], if it ends with it.
     */
    public fun String.removeSuffix(other: String): String

    /**
     * Returns this string with every occurrence of [oldValue] replaced by [newValue].
     */
    public fun String.replace(oldValue: String, newValue: String): String

    /**
     * Returns this string padded at its start with [padChar], up to [length] characters.
     *
     * @throws IllegalArgumentException if [length] is negative
     */
    public fun String.padStart(length: Int, padChar: Char): String

    /**
     * Returns this string padded at its end with [padChar], up to [length] characters.
     *
     * @throws IllegalArgumentException if [length] is negative
     */
    public fun String.padEnd(length: Int, padChar: Char): String

    /**
     * Parses this string as a decimal `Int`, or returns `null` if it is not one.
     */
    public fun String.toIntOrNull(): Int?

    /**
     * Parses this string as a decimal `Long`, or returns `null` if it is not one.
     */
    public fun String.toLongOrNull(): Long?

    /**
     * Parses this string as a `Double`, or returns `null` if it is not one.
     */
    public fun String.toDoubleOrNull(): Double?

    /**
     * Encodes this string to UTF-8 bytes.
     */
    public fun String.encodeToByteArray(): ByteArray

    /**
     * Encodes the characters from [startIndex], included, to [endIndex], excluded, to UTF-8 bytes.
     * A malformed surrogate is replaced, or throws a `CharacterCodingException` when
     * [throwOnInvalidSequence] is true.
     */
    public fun String.encodeToByteArray(
        startIndex: Int,
        endIndex: Int,
        throwOnInvalidSequence: Boolean
    ): ByteArray

    /**
     * Tells whether this string equals [other], ignoring case when [ignoreCase] is true.
     */
    public fun String.equals(other: String, ignoreCase: Boolean): Boolean

    /**
     * Compares this string with [other] in lexicographic order, ignoring case when [ignoreCase] is
     * true. It gives zero when they are equal, a negative number when this one comes first, and a
     * positive number otherwise.
     */
    public fun String.compareTo(other: String, ignoreCase: Boolean): Int

    /**
     * Returns the substring before the first occurrence of [delimiter], or the whole string if it
     * holds none.
     */
    public fun String.substringBefore(delimiter: String): String

    /**
     * Returns the substring after the first occurrence of [delimiter], or the whole string if it
     * holds none.
     */
    public fun String.substringAfter(delimiter: String): String

    /**
     * Returns the substring before the last occurrence of [delimiter], or the whole string if it
     * holds none.
     */
    public fun String.substringBeforeLast(delimiter: String): String

    /**
     * Returns the substring after the last occurrence of [delimiter], or the whole string if it
     * holds none.
     */
    public fun String.substringAfterLast(delimiter: String): String

    /**
     * Returns this string without [delimiter] at its start and its end, if it starts and ends with
     * it.
     */
    public fun String.removeSurrounding(delimiter: String): String

    /**
     * Returns this string with every occurrence of [oldChar] replaced by [newChar].
     */
    public fun String.replace(oldChar: Char, newChar: Char): String

    /**
     * Returns this string with the first occurrence of [oldValue] replaced by [newValue].
     */
    public fun String.replaceFirst(oldValue: String, newValue: String): String

    /**
     * Returns the character at the index [other], or `null` if the index is out of bounds.
     */
    public fun String.getOrNull(other: Int): Char?

    /**
     * Parses this string as a decimal `Int`.
     *
     * @throws NumberFormatException if it is not one
     */
    public fun String.toInt(): Int

    /**
     * Parses this string as a decimal `Long`.
     *
     * @throws NumberFormatException if it is not one
     */
    public fun String.toLong(): Long

    /**
     * Parses this string as a `Float`.
     *
     * @throws NumberFormatException if it is not one
     */
    public fun String.toFloat(): Float

    /**
     * Parses this string as a `Double`.
     *
     * @throws NumberFormatException if it is not one
     */
    public fun String.toDouble(): Double

    /**
     * Parses this string as a `Float`, or returns `null` if it is not one.
     */
    public fun String.toFloatOrNull(): Float?

    /**
     * Parses this string as an `Int` in [radix].
     *
     * @throws NumberFormatException if it is not one
     */
    public fun String.toInt(radix: Int): Int

    /**
     * Parses this string as an `Int` in [radix], or returns `null` if it is not one.
     */
    public fun String.toIntOrNull(radix: Int): Int?

    /**
     * Parses this string as a `Long` in [radix].
     *
     * @throws NumberFormatException if it is not one
     */
    public fun String.toLong(radix: Int): Long

    /**
     * Parses this string as a `Long` in [radix], or returns `null` if it is not one.
     */
    public fun String.toLongOrNull(radix: Int): Long?

    /**
     * Tells whether this string is `true`, ignoring case.
     */
    public fun String.toBoolean(): Boolean

    /**
     * Returns `true` for the string `true`, and `false` for `false`.
     *
     * @throws IllegalArgumentException for any other string
     */
    public fun String.toBooleanStrict(): Boolean

    /**
     * Returns `true` for the string `true`, `false` for `false`, and `null` for any other string.
     */
    public fun String.toBooleanStrictOrNull(): Boolean?

    /**
     * Parses this string of hexadecimal digits as an `Int`.
     *
     * @throws IllegalArgumentException if it is not one
     */
    public fun String.hexToInt(): Int

    /**
     * Parses this string of hexadecimal digits as a `Long`.
     *
     * @throws IllegalArgumentException if it is not one
     */
    public fun String.hexToLong(): Long

    /**
     * Parses this string of hexadecimal digits as bytes.
     *
     * @throws IllegalArgumentException if it is not made of hexadecimal pairs
     */
    public fun String.hexToByteArray(): ByteArray

    // String?

    /**
     * Tells whether this string is `null` or empty.
     */
    public fun String?.isNullOrEmpty(): Boolean

    /**
     * Tells whether this string is `null`, empty, or made only of whitespace.
     */
    public fun String?.isNullOrBlank(): Boolean

    /**
     * Returns this string, or an empty string if it is `null`.
     */
    public fun String?.orEmpty(): String

    ///////////////////////////////////////////////////////////////////////////
    // Sequences
    ///////////////////////////////////////////////////////////////////////////

    // Emitted one by one, like Kotlin's sequences.

    /**
     * Splits this string around [delimiter], and emits each part.
     */
    public fun String.splitToSequence(delimiter: String): Flow<String>

    /**
     * Emits the lines of this string, split at CRLF, LF or CR.
     */
    public fun String.lineSequence(): Flow<String>

    /**
     * Emits the strings of [size] characters that this string splits into, the last one maybe
     * shorter.
     */
    public fun String.chunkedSequence(size: Int): Flow<String>

    /**
     * Splits this string around the matches of [regex], and emits each part. It gives at most
     * [limit] parts, unless [limit] is zero.
     */
    public fun String.splitToSequence(regex: Regex, limit: Int = 0): Flow<String>

    /**
     * Emits every match of this regex in [input], from [startIndex].
     */
    public fun Regex.findAll(input: String, startIndex: Int = 0): Flow<MatchResult>

    /**
     * Splits [input] around the matches of this regex, and emits each part. It gives at most
     * [limit] parts, unless [limit] is zero.
     */
    public fun Regex.splitToSequence(input: String, limit: Int = 0): Flow<String>

    ///////////////////////////////////////////////////////////////////////////
    // ByteArray
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Returns a new array of the bytes from [fromIndex], included, to [toIndex], excluded.
     *
     * @throws IndexOutOfBoundsException if an index is out of bounds
     */
    public fun ByteArray.copyOfRange(fromIndex: Int, toIndex: Int): ByteArray

    /**
     * Tells whether this array holds the same bytes as [other], in the same order.
     */
    public fun ByteArray.contentEquals(other: ByteArray): Boolean

    /**
     * Returns a new array of the bytes of this array, then those of [other].
     */
    public fun ByteArray.plus(other: ByteArray): ByteArray

    /**
     * Decodes these UTF-8 bytes to a string.
     */
    public fun ByteArray.decodeToString(): String

    /**
     * Decodes the UTF-8 bytes from [startIndex], included, to [endIndex], excluded, to a string. A
     * malformed sequence is replaced, or throws a `CharacterCodingException` when
     * [throwOnInvalidSequence] is true.
     */
    public fun ByteArray.decodeToString(
        startIndex: Int,
        endIndex: Int,
        throwOnInvalidSequence: Boolean
    ): String

    /**
     * Returns a copy of this array.
     */
    public fun ByteArray.copyOf(): ByteArray

    /**
     * Returns a copy of this array, truncated or padded with zeros to [newSize] bytes.
     */
    public fun ByteArray.copyOf(newSize: Int): ByteArray

    /**
     * Returns the index of the first [element], or -1 if the array holds none.
     */
    public fun ByteArray.indexOf(element: Byte): Int

    /**
     * Tells whether this array holds [element].
     */
    public operator fun ByteArray.contains(element: Byte): Boolean

    /**
     * Returns the hexadecimal digits of these bytes.
     */
    public fun ByteArray.toHexString(): String

    /**
     * Returns the text of these bytes, like `[1, 2, 3]`.
     */
    public fun ByteArray.contentToString(): String

    ///////////////////////////////////////////////////////////////////////////
    // Unsigned numbers
    ///////////////////////////////////////////////////////////////////////////

    // UByte and UShort arithmetic gives an UInt, like Kotlin.
    // UByte

    /**
     * Adds [other] to this value, as an `UInt`.
     */
    public operator fun UByte.plus(other: UByte): UInt

    /**
     * Subtracts [other] from this value, as an `UInt`.
     */
    public operator fun UByte.minus(other: UByte): UInt

    /**
     * Multiplies this value by [other], as an `UInt`.
     */
    public operator fun UByte.times(other: UByte): UInt

    /**
     * Divides this value by [other], as an `UInt`.
     *
     * @throws ArithmeticException if [other] is zero
     */
    public operator fun UByte.div(other: UByte): UInt

    /**
     * Returns the remainder of the division of this value by [other], as an `UInt`.
     *
     * @throws ArithmeticException if [other] is zero
     */
    public operator fun UByte.rem(other: UByte): UInt

    /**
     * Performs a bitwise AND of this value and [other].
     */
    public infix fun UByte.and(other: UByte): UByte

    /**
     * Performs a bitwise OR of this value and [other].
     */
    public infix fun UByte.or(other: UByte): UByte

    /**
     * Performs a bitwise XOR of this value and [other].
     */
    public infix fun UByte.xor(other: UByte): UByte

    /**
     * Inverts the bits of this value.
     */
    public fun UByte.inv(): UByte

    /**
     * Converts this value to a `Byte` of the same bits, so a value above `Byte.MAX_VALUE` becomes
     * negative.
     */
    public fun UByte.toByte(): Byte

    /**
     * Converts this value to a `Short` of the same value.
     */
    public fun UByte.toShort(): Short

    /**
     * Converts this value to an `Int` of the same value.
     */
    public fun UByte.toInt(): Int

    /**
     * Converts this value to a `Long` of the same value.
     */
    public fun UByte.toLong(): Long

    /**
     * Converts this value to a `Double`.
     */
    public fun UByte.toDouble(): Double

    // UShort

    /**
     * Adds [other] to this value, as an `UInt`.
     */
    public operator fun UShort.plus(other: UShort): UInt

    /**
     * Subtracts [other] from this value, as an `UInt`.
     */
    public operator fun UShort.minus(other: UShort): UInt

    /**
     * Multiplies this value by [other], as an `UInt`.
     */
    public operator fun UShort.times(other: UShort): UInt

    /**
     * Divides this value by [other], as an `UInt`.
     *
     * @throws ArithmeticException if [other] is zero
     */
    public operator fun UShort.div(other: UShort): UInt

    /**
     * Returns the remainder of the division of this value by [other], as an `UInt`.
     *
     * @throws ArithmeticException if [other] is zero
     */
    public operator fun UShort.rem(other: UShort): UInt

    /**
     * Performs a bitwise AND of this value and [other].
     */
    public infix fun UShort.and(other: UShort): UShort

    /**
     * Performs a bitwise OR of this value and [other].
     */
    public infix fun UShort.or(other: UShort): UShort

    /**
     * Performs a bitwise XOR of this value and [other].
     */
    public infix fun UShort.xor(other: UShort): UShort

    /**
     * Inverts the bits of this value.
     */
    public fun UShort.inv(): UShort

    /**
     * Converts this value to a `Byte`, which keeps its lowest 8 bits.
     */
    public fun UShort.toByte(): Byte

    /**
     * Converts this value to a `Short` of the same bits, so a value above `Short.MAX_VALUE` becomes
     * negative.
     */
    public fun UShort.toShort(): Short

    /**
     * Converts this value to an `Int` of the same value.
     */
    public fun UShort.toInt(): Int

    /**
     * Converts this value to a `Long` of the same value.
     */
    public fun UShort.toLong(): Long

    /**
     * Converts this value to a `Double`.
     */
    public fun UShort.toDouble(): Double

    // UInt

    /**
     * Adds [other] to this value.
     */
    public operator fun UInt.plus(other: UInt): UInt

    /**
     * Subtracts [other] from this value.
     */
    public operator fun UInt.minus(other: UInt): UInt

    /**
     * Multiplies this value by [other].
     */
    public operator fun UInt.times(other: UInt): UInt

    /**
     * Divides this value by [other].
     *
     * @throws ArithmeticException if [other] is zero
     */
    public operator fun UInt.div(other: UInt): UInt

    /**
     * Returns the remainder of the division of this value by [other].
     *
     * @throws ArithmeticException if [other] is zero
     */
    public operator fun UInt.rem(other: UInt): UInt

    /**
     * Performs a bitwise AND of this value and [other].
     */
    public infix fun UInt.and(other: UInt): UInt

    /**
     * Performs a bitwise OR of this value and [other].
     */
    public infix fun UInt.or(other: UInt): UInt

    /**
     * Performs a bitwise XOR of this value and [other].
     */
    public infix fun UInt.xor(other: UInt): UInt

    /**
     * Inverts the bits of this value.
     */
    public fun UInt.inv(): UInt

    /**
     * Shifts the bits of this value left by [bitCount] bits.
     */
    public infix fun UInt.shl(bitCount: Int): UInt

    /**
     * Shifts the bits of this value right by [bitCount] bits, filling the left with zeros.
     */
    public infix fun UInt.shr(bitCount: Int): UInt

    /**
     * Converts this value to a `Byte`, which keeps its lowest 8 bits.
     */
    public fun UInt.toByte(): Byte

    /**
     * Converts this value to a `Short`, which keeps its lowest 16 bits.
     */
    public fun UInt.toShort(): Short

    /**
     * Converts this value to an `Int` of the same bits, so a value above `Int.MAX_VALUE` becomes
     * negative.
     */
    public fun UInt.toInt(): Int

    /**
     * Converts this value to a `Long` of the same value.
     */
    public fun UInt.toLong(): Long

    /**
     * Converts this value to a `Double`.
     */
    public fun UInt.toDouble(): Double

    // ULong

    /**
     * Adds [other] to this value.
     */
    public operator fun ULong.plus(other: ULong): ULong

    /**
     * Subtracts [other] from this value.
     */
    public operator fun ULong.minus(other: ULong): ULong

    /**
     * Multiplies this value by [other].
     */
    public operator fun ULong.times(other: ULong): ULong

    /**
     * Divides this value by [other].
     *
     * @throws ArithmeticException if [other] is zero
     */
    public operator fun ULong.div(other: ULong): ULong

    /**
     * Returns the remainder of the division of this value by [other].
     *
     * @throws ArithmeticException if [other] is zero
     */
    public operator fun ULong.rem(other: ULong): ULong

    /**
     * Performs a bitwise AND of this value and [other].
     */
    public infix fun ULong.and(other: ULong): ULong

    /**
     * Performs a bitwise OR of this value and [other].
     */
    public infix fun ULong.or(other: ULong): ULong

    /**
     * Performs a bitwise XOR of this value and [other].
     */
    public infix fun ULong.xor(other: ULong): ULong

    /**
     * Inverts the bits of this value.
     */
    public fun ULong.inv(): ULong

    /**
     * Shifts the bits of this value left by [bitCount] bits.
     */
    public infix fun ULong.shl(bitCount: Int): ULong

    /**
     * Shifts the bits of this value right by [bitCount] bits, filling the left with zeros.
     */
    public infix fun ULong.shr(bitCount: Int): ULong

    /**
     * Converts this value to a `Byte`, which keeps its lowest 8 bits.
     */
    public fun ULong.toByte(): Byte

    /**
     * Converts this value to a `Short`, which keeps its lowest 16 bits.
     */
    public fun ULong.toShort(): Short

    /**
     * Converts this value to an `Int`, which keeps its lowest 32 bits.
     */
    public fun ULong.toInt(): Int

    /**
     * Converts this value to a `Long` of the same bits, so a value above `Long.MAX_VALUE` becomes
     * negative.
     */
    public fun ULong.toLong(): Long

    /**
     * Converts this value to the closest `Double`.
     */
    public fun ULong.toDouble(): Double

    // Unsigned numbers from signed ones, like Kotlin's 5.toUInt().

    /**
     * Converts this value to an `UByte`, which keeps its lowest 8 bits.
     */
    public fun Int.toUByte(): UByte

    /**
     * Converts this value to an `UShort`, which keeps its lowest 16 bits.
     */
    public fun Int.toUShort(): UShort

    /**
     * Converts this value to an `UInt` of the same bits, so a negative value becomes a large one.
     */
    public fun Int.toUInt(): UInt

    /**
     * Converts this value to an `ULong`, extending its sign bit, so a negative value becomes a
     * large one.
     */
    public fun Int.toULong(): ULong

    /**
     * Converts this value to an `UByte`, which keeps its lowest 8 bits.
     */
    public fun Long.toUByte(): UByte

    /**
     * Converts this value to an `UShort`, which keeps its lowest 16 bits.
     */
    public fun Long.toUShort(): UShort

    /**
     * Converts this value to an `UInt`, which keeps its lowest 32 bits.
     */
    public fun Long.toUInt(): UInt

    /**
     * Converts this value to an `ULong` of the same bits, so a negative value becomes a large one.
     */
    public fun Long.toULong(): ULong

    ///////////////////////////////////////////////////////////////////////////
    // Duration
    ///////////////////////////////////////////////////////////////////////////

    // Created like in Kotlin: 2.5.toDuration(DurationUnit.HOURS).

    /**
     * Returns a duration of this value in [unit].
     */
    public fun Int.toDuration(unit: DurationUnit): Duration

    /**
     * Returns a duration of this value in [unit].
     */
    public fun Long.toDuration(unit: DurationUnit): Duration

    /**
     * Returns a duration of this value in [unit].
     */
    public fun Double.toDuration(unit: DurationUnit): Duration

    /**
     * Adds [other] to this duration.
     *
     * @throws IllegalArgumentException if both are infinite with opposite signs
     */
    public operator fun Duration.plus(other: Duration): Duration

    /**
     * Subtracts [other] from this duration.
     *
     * @throws IllegalArgumentException if both are infinite with the same sign
     */
    public operator fun Duration.minus(other: Duration): Duration

    /**
     * Multiplies this duration by [other].
     */
    public operator fun Duration.times(other: Int): Duration

    /**
     * Multiplies this duration by [other].
     */
    public operator fun Duration.times(other: Double): Duration

    /**
     * Divides this duration by [other].
     */
    public operator fun Duration.div(other: Int): Duration

    /**
     * Divides this duration by [other].
     */
    public operator fun Duration.div(other: Double): Duration

    /**
     * Returns how many times [other] fits in this duration.
     */
    public operator fun Duration.div(other: Duration): Double

    /**
     * Returns this duration with the opposite sign.
     */
    public operator fun Duration.unaryMinus(): Duration

    /**
     * Returns this value if it is not less than [other], or [other] otherwise.
     */
    public fun Duration.coerceAtLeast(other: Duration): Duration

    /**
     * Returns this value if it is not greater than [other], or [other] otherwise.
     */
    public fun Duration.coerceAtMost(other: Duration): Duration

    /**
     * Returns this value if it is from [minimumValue] to [maximumValue], or the bound that it
     * passes otherwise.
     *
     * @throws IllegalArgumentException if [minimumValue] is greater than [maximumValue]
     */
    public fun Duration.coerceIn(minimumValue: Duration, maximumValue: Duration): Duration

    /**
     * Tells whether this duration is less than zero.
     */
    public fun Duration.isNegative(): Boolean

    /**
     * Tells whether this duration is greater than zero.
     */
    public fun Duration.isPositive(): Boolean

    /**
     * Tells whether this duration is infinite.
     */
    public fun Duration.isInfinite(): Boolean

    /**
     * Tells whether this duration is finite.
     */
    public fun Duration.isFinite(): Boolean

    /**
     * Returns this duration in [unit], as a `Double`.
     */
    public fun Duration.toDouble(unit: DurationUnit): Double

    /**
     * Returns this duration in [unit], rounded towards zero. An infinite duration gives
     * `Long.MAX_VALUE` or `Long.MIN_VALUE`.
     */
    public fun Duration.toLong(unit: DurationUnit): Long

    /**
     * Returns this duration in the ISO-8601 format, like `PT1H30M`.
     */
    public fun Duration.toIsoString(): String

    /**
     * Parses a duration in the format of `Duration.toString` or in ISO-8601, or returns `null` if
     * [value] is neither.
     */
    public fun Duration.Companion.parseOrNull(value: String): Duration?

    /**
     * Parses a duration in the ISO-8601 format, or returns `null` if [value] is not one.
     */
    public fun Duration.Companion.parseIsoStringOrNull(value: String): Duration?

    ///////////////////////////////////////////////////////////////////////////
    // Instant
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Returns the instant [other] after this one.
     */
    public operator fun Instant.plus(other: Duration): Instant

    /**
     * Returns the instant [other] before this one.
     */
    public operator fun Instant.minus(other: Duration): Instant

    /**
     * Returns the duration from [other] to this instant.
     */
    public operator fun Instant.minus(other: Instant): Duration

    /**
     * Returns the milliseconds from the epoch, 1970-01-01T00:00:00Z, to this instant.
     */
    public fun Instant.toEpochMilliseconds(): Long

    /**
     * Parses an instant in the ISO-8601 format, like `2026-11-25T10:15:30Z`, or returns `null` if
     * [value] is not one.
     */
    public fun Instant.Companion.parseOrNull(value: String): Instant?

    ///////////////////////////////////////////////////////////////////////////
    // Uuid
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Returns the 32 hexadecimal digits of this UUID, without hyphens.
     */
    public fun Uuid.toHexString(): String

    /**
     * Returns the 16 bytes of this UUID.
     */
    public fun Uuid.toByteArray(): ByteArray

    ///////////////////////////////////////////////////////////////////////////
    // Regex
    ///////////////////////////////////////////////////////////////////////////

    // Created like in Kotlin: "[a-z]+".toRegex().

    /**
     * Compiles this string as a regex.
     */
    public fun String.toRegex(): Regex

    /**
     * Compiles this string as a regex with [option].
     */
    public fun String.toRegex(option: RegexOption): Regex

    /**
     * Compiles this string as a regex with [options].
     */
    public fun String.toRegex(options: Set<RegexOption>): Regex

    /**
     * Returns a regex that matches [literal] as it is.
     */
    public fun Regex.Companion.fromLiteral(literal: String): Regex

    /**
     * Returns a pattern that matches [literal] as it is.
     */
    public fun Regex.Companion.escape(literal: String): String

    /**
     * Returns a replacement that inserts [literal] as it is.
     */
    public fun Regex.Companion.escapeReplacement(literal: String): String

    /**
     * The pattern of this regex.
     */
    public val Regex.pattern: String

    /**
     * The options of this regex.
     */
    public val Regex.options: Set<RegexOption>

    /**
     * Tells whether this regex matches all of [input].
     */
    public infix fun Regex.matches(input: String): Boolean

    /**
     * Tells whether this regex matches a part of [input].
     */
    public fun Regex.containsMatchIn(input: String): Boolean

    /**
     * Tells whether this regex matches a part of [input] that starts at [index].
     */
    public fun Regex.matchesAt(input: String, index: Int): Boolean

    // A match stays on the server, programs read it through its members, like value.

    /**
     * Returns the first match of this regex in [input] from [startIndex], or `null` if there is
     * none.
     */
    public fun Regex.find(input: String, startIndex: Int = 0): MatchResult?

    /**
     * Returns the match of this regex with all of [input], or `null` if it does not match.
     */
    public fun Regex.matchEntire(input: String): MatchResult?

    /**
     * Returns the match of this regex at [index] of [input], or `null` if it does not match there.
     */
    public fun Regex.matchAt(input: String, index: Int): MatchResult?

    /**
     * Replaces every match of this regex in [input] by [replacement], in which `$1` stands for a
     * group.
     */
    public fun Regex.replace(input: String, replacement: String): String

    /**
     * Replaces every match of this regex in [input] by what [transform] gives for it.
     */
    public fun Regex.replace(input: String, transform: (MatchResult) -> String): String

    /**
     * Replaces the first match of this regex in [input] by [replacement], in which `$1` stands for
     * a group.
     */
    public fun Regex.replaceFirst(input: String, replacement: String): String

    /**
     * Splits [input] around the matches of this regex. It gives at most [limit] parts, unless
     * [limit] is zero.
     */
    public fun Regex.split(input: String, limit: Int = 0): List<String>

    // MatchResult, mirrored like the members of any Kotlin type. Its range and groups are not.

    /**
     * The text that the regex matched.
     */
    public val MatchResult.value: String

    /**
     * The values of the groups of the match, the whole match first. A group that matched nothing
     * has an empty value.
     */
    public val MatchResult.groupValues: List<String>

    /**
     * Returns the next match in the same input, from the end of this one, or `null` if there is
     * none.
     */
    public fun MatchResult.next(): MatchResult?

    // String, with a regex

    /**
     * Tells whether [regex] matches all of this string.
     */
    public infix fun String.matches(regex: Regex): Boolean

    /**
     * Tells whether [regex] matches a part of this string.
     */
    public operator fun String.contains(regex: Regex): Boolean

    /**
     * Returns this string with every match of [regex] replaced by [replacement], in which `$1`
     * stands for a group.
     */
    public fun String.replace(regex: Regex, replacement: String): String

    /**
     * Returns this string with every match of [regex] replaced by what [transform] gives for it.
     */
    public fun String.replace(regex: Regex, transform: (MatchResult) -> String): String

    /**
     * Returns this string with the first match of [regex] replaced by [replacement], in which `$1`
     * stands for a group.
     */
    public fun String.replaceFirst(regex: Regex, replacement: String): String

    /**
     * Splits this string around the matches of [regex]. It gives at most [limit] parts, unless
     * [limit] is zero.
     */
    public fun String.split(regex: Regex, limit: Int = 0): List<String>

    ///////////////////////////////////////////////////////////////////////////
    // Clock, Random and Base64
    ///////////////////////////////////////////////////////////////////////////

    // Clock.System.now()

    /**
     * Returns the current instant of the system clock of the server.
     */
    public fun Clock.System.now(): Instant

    // Random.Default, like Random.nextInt(until)

    /**
     * Returns a random `Int`.
     */
    public fun Random.Default.nextInt(): Int

    /**
     * Returns a random `Int` from zero, included, to [value], excluded.
     *
     * @throws IllegalArgumentException if [value] is not positive
     */
    public fun Random.Default.nextInt(value: Int): Int

    /**
     * Returns a random `Int` from [from], included, to [until], excluded.
     *
     * @throws IllegalArgumentException if [until] is not greater than [from]
     */
    public fun Random.Default.nextInt(from: Int, until: Int): Int

    /**
     * Returns a random `Long`.
     */
    public fun Random.Default.nextLong(): Long

    /**
     * Returns a random `Long` from zero, included, to [value], excluded.
     *
     * @throws IllegalArgumentException if [value] is not positive
     */
    public fun Random.Default.nextLong(value: Long): Long

    /**
     * Returns a random `Long` from [from], included, to [until], excluded.
     *
     * @throws IllegalArgumentException if [until] is not greater than [from]
     */
    public fun Random.Default.nextLong(from: Long, until: Long): Long

    /**
     * Returns a random `Double` from zero, included, to one, excluded.
     */
    public fun Random.Default.nextDouble(): Double

    /**
     * Returns a random `Double` from zero, included, to [value], excluded.
     *
     * @throws IllegalArgumentException if [value] is not positive
     */
    public fun Random.Default.nextDouble(value: Double): Double

    /**
     * Returns a random `Double` from [from], included, to [until], excluded.
     *
     * @throws IllegalArgumentException if [until] is not greater than [from]
     */
    public fun Random.Default.nextDouble(from: Double, until: Double): Double

    /**
     * Returns a random `Boolean`.
     */
    public fun Random.Default.nextBoolean(): Boolean

    /**
     * Returns [value] random bytes.
     */
    public fun Random.Default.nextBytes(value: Int): ByteArray

    // Base64.Default

    /**
     * Encodes [value] to a Base64 string.
     */
    public fun Base64.Default.encode(value: ByteArray): String

    /**
     * Decodes the Base64 string [value] to bytes.
     *
     * @throws IllegalArgumentException if [value] is not Base64
     */
    public fun Base64.Default.decode(value: String): ByteArray

    ///////////////////////////////////////////////////////////////////////////
    // Properties
    ///////////////////////////////////////////////////////////////////////////

    // Int

    /**
     * The absolute value of this value.
     */
    public val Int.absoluteValue: Int

    /**
     * The sign of this value: -1 when it is negative, 0 when it is zero, and 1 when it is positive.
     */
    public val Int.sign: Int

    // Long

    /**
     * The absolute value of this value.
     */
    public val Long.absoluteValue: Long

    /**
     * The sign of this value: -1 when it is negative, 0 when it is zero, and 1 when it is positive.
     */
    public val Long.sign: Int

    // Float

    /**
     * The absolute value of this value.
     */
    public val Float.absoluteValue: Float

    /**
     * The sign of this value: -1.0 when it is negative, 0.0 when it is zero, 1.0 when it is
     * positive, and NaN for NaN.
     */
    public val Float.sign: Float

    // Double

    /**
     * The absolute value of this value.
     */
    public val Double.absoluteValue: Double

    /**
     * The sign of this value: -1.0 when it is negative, 0.0 when it is zero, 1.0 when it is
     * positive, and NaN for NaN.
     */
    public val Double.sign: Double

    // String

    /**
     * The index of the last character, or -1 if the string is empty.
     */
    public val String.lastIndex: Int

    // Duration

    /**
     * This duration without its sign.
     */
    public val Duration.absoluteValue: Duration

    /**
     * This duration in whole nanoseconds, rounded towards zero.
     */
    public val Duration.inWholeNanoseconds: Long

    /**
     * This duration in whole microseconds, rounded towards zero.
     */
    public val Duration.inWholeMicroseconds: Long

    /**
     * This duration in whole milliseconds, rounded towards zero.
     */
    public val Duration.inWholeMilliseconds: Long

    /**
     * This duration in whole seconds, rounded towards zero.
     */
    public val Duration.inWholeSeconds: Long

    /**
     * This duration in whole minutes, rounded towards zero.
     */
    public val Duration.inWholeMinutes: Long

    /**
     * This duration in whole hours, rounded towards zero.
     */
    public val Duration.inWholeHours: Long

    /**
     * This duration in whole days, rounded towards zero.
     */
    public val Duration.inWholeDays: Long

    // Instant

    /**
     * The seconds from the epoch, 1970-01-01T00:00:00Z, to this instant, rounded down.
     */
    public val Instant.epochSeconds: Long

    /**
     * The nanoseconds of this instant within its second.
     */
    public val Instant.nanosecondsOfSecond: Int

    /**
     * Tells whether this instant is at or before `Instant.DISTANT_PAST`.
     */
    public val Instant.isDistantPast: Boolean

    /**
     * Tells whether this instant is at or after `Instant.DISTANT_FUTURE`.
     */
    public val Instant.isDistantFuture: Boolean

    // Created like in Kotlin: 5.seconds.

    /**
     * A duration of this value in nanoseconds.
     */
    public val Int.nanoseconds: Duration

    /**
     * A duration of this value in microseconds.
     */
    public val Int.microseconds: Duration

    /**
     * A duration of this value in milliseconds.
     */
    public val Int.milliseconds: Duration

    /**
     * A duration of this value in seconds.
     */
    public val Int.seconds: Duration

    /**
     * A duration of this value in minutes.
     */
    public val Int.minutes: Duration

    /**
     * A duration of this value in hours.
     */
    public val Int.hours: Duration

    /**
     * A duration of this value in days.
     */
    public val Int.days: Duration

    /**
     * A duration of this value in nanoseconds.
     */
    public val Long.nanoseconds: Duration

    /**
     * A duration of this value in microseconds.
     */
    public val Long.microseconds: Duration

    /**
     * A duration of this value in milliseconds.
     */
    public val Long.milliseconds: Duration

    /**
     * A duration of this value in seconds.
     */
    public val Long.seconds: Duration

    /**
     * A duration of this value in minutes.
     */
    public val Long.minutes: Duration

    /**
     * A duration of this value in hours.
     */
    public val Long.hours: Duration

    /**
     * A duration of this value in days.
     */
    public val Long.days: Duration

    /**
     * A duration of this value in nanoseconds.
     */
    public val Double.nanoseconds: Duration

    /**
     * A duration of this value in microseconds.
     */
    public val Double.microseconds: Duration

    /**
     * A duration of this value in milliseconds.
     */
    public val Double.milliseconds: Duration

    /**
     * A duration of this value in seconds.
     */
    public val Double.seconds: Duration

    /**
     * A duration of this value in minutes.
     */
    public val Double.minutes: Duration

    /**
     * A duration of this value in hours.
     */
    public val Double.hours: Duration

    /**
     * A duration of this value in days.
     */
    public val Double.days: Duration

    ///////////////////////////////////////////////////////////////////////////
    // Companions
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Parses a duration in the format of `Duration.toString` or in ISO-8601.
     *
     * @throws IllegalArgumentException if [value] is neither
     */
    public fun Duration.Companion.parse(value: String): Duration

    /**
     * Parses a duration in the ISO-8601 format.
     *
     * @throws IllegalArgumentException if [value] is not one
     */
    public fun Duration.Companion.parseIsoString(value: String): Duration

    /**
     * Returns the instant [epochSeconds] seconds and [nanosecondAdjustment] nanoseconds after the
     * epoch, 1970-01-01T00:00:00Z.
     */
    public fun Instant.Companion.fromEpochSeconds(
        epochSeconds: Long,
        nanosecondAdjustment: Int
    ): Instant

    /**
     * Returns the instant [value] milliseconds after the epoch, 1970-01-01T00:00:00Z.
     */
    public fun Instant.Companion.fromEpochMilliseconds(value: Long): Instant

    /**
     * Parses an instant in the ISO-8601 format, like `2026-11-25T10:15:30Z`.
     *
     * @throws IllegalArgumentException if [value] is not one
     */
    public fun Instant.Companion.parse(value: String): Instant

    /**
     * Parses a UUID in its usual format, like `550e8400-e29b-41d4-a716-446655440000`.
     *
     * @throws IllegalArgumentException if [value] is not one
     */
    public fun Uuid.Companion.parse(value: String): Uuid

    /**
     * Returns the UUID of these 128 bits.
     */
    public fun Uuid.Companion.fromLongs(mostSignificantBits: Long, leastSignificantBits: Long): Uuid

    /**
     * Returns a random UUID of version 4.
     */
    public fun Uuid.Companion.random(): Uuid

    /**
     * Parses a UUID of 32 hexadecimal digits, without hyphens.
     *
     * @throws IllegalArgumentException if [value] is not one
     */
    public fun Uuid.Companion.parseHex(value: String): Uuid

    /**
     * Returns the UUID of these 16 bytes.
     *
     * @throws IllegalArgumentException if [value] does not hold 16 bytes
     */
    public fun Uuid.Companion.fromByteArray(value: ByteArray): Uuid

    ///////////////////////////////////////////////////////////////////////////
    // Collections
    ///////////////////////////////////////////////////////////////////////////

    // Like kotlin.collections. A lambda runs in the block, like the lambda of a Kotlin inline
    // function, so it may return from the program.

    /**
     * Runs [action] on each element.
     */
    @Inline
    public fun <T> Iterable<T>.forEach(action: (T) -> Unit)

    /**
     * Runs [action] on each element, with its index.
     */
    @Inline
    public fun <T> Iterable<T>.forEachIndexed(action: (index: Int, T) -> Unit)

    /**
     * Returns a list of what [transform] gives for each element.
     */
    @Inline
    public fun <T, R> Iterable<T>.map(transform: (T) -> R): List<R>

    /**
     * Returns a list of what [transform] gives for each element, with its index.
     */
    @Inline
    public fun <T, R> Iterable<T>.mapIndexed(transform: (index: Int, T) -> R): List<R>

    /**
     * Returns a list of the results of [transform] on each element that are not `null`.
     */
    @Inline
    public fun <T, R : Any> Iterable<T>.mapNotNull(transform: (T) -> R?): List<R>

    /**
     * Returns a list of all the elements that [transform] gives for each element.
     */
    @Inline
    public fun <T, R> Iterable<T>.flatMap(transform: (T) -> Iterable<R>): List<R>

    /**
     * Returns a list of the elements that [predicate] holds for.
     */
    @Inline
    public fun <T> Iterable<T>.filter(predicate: (T) -> Boolean): List<T>

    /**
     * Returns a list of the elements that [predicate] does not hold for.
     */
    @Inline
    public fun <T> Iterable<T>.filterNot(predicate: (T) -> Boolean): List<T>

    /**
     * Returns a list of the elements that [predicate] holds for, given their index.
     */
    @Inline
    public fun <T> Iterable<T>.filterIndexed(predicate: (index: Int, T) -> Boolean): List<T>

    /**
     * Accumulates the elements into a value from [initial], applying [operation] to the value so
     * far and each element in order.
     */
    @Inline
    public fun <T, R> Iterable<T>.fold(initial: R, operation: (acc: R, T) -> R): R

    /**
     * Accumulates the elements into a value from the first one, applying [operation] to the value
     * so far and each next element.
     *
     * @throws UnsupportedOperationException if it is empty
     */
    @Inline
    public fun <S, T : S> Iterable<T>.reduce(operation: (acc: S, T) -> S): S

    /**
     * Accumulates the elements into a value from the first one, applying [operation] to the value
     * so far and each next element. It gives `null` if there is no element.
     */
    @Inline
    public fun <S, T : S> Iterable<T>.reduceOrNull(operation: (acc: S, T) -> S): S?

    /**
     * Joins the elements into a string, separated by [separator], between [prefix] and [postfix].
     * When [limit] is not negative, only the first [limit] elements appear, then [truncated].
     * [transform] gives the text of each element, or its own text when it is `null`.
     */
    @Inline
    public fun <T> Iterable<T>.joinToString(
        separator: String = ", ",
        prefix: String = "",
        postfix: String = "",
        limit: Int = -1,
        truncated: String = "...",
        transform: ((T) -> String)? = null
    ): String

    /**
     * Tells whether [predicate] holds for an element. The search stops at the first one that does.
     */
    @Inline
    public fun <T> Iterable<T>.any(predicate: (T) -> Boolean): Boolean

    /**
     * Tells whether [predicate] holds for every element, which an empty one does. The search stops
     * at the first element that it does not hold for.
     */
    @Inline
    public fun <T> Iterable<T>.all(predicate: (T) -> Boolean): Boolean

    /**
     * Tells whether [predicate] holds for no element. The search stops at the first one that it
     * holds for.
     */
    @Inline
    public fun <T> Iterable<T>.none(predicate: (T) -> Boolean): Boolean

    /**
     * Returns the number of elements that [predicate] holds for.
     */
    @Inline
    public fun <T> Iterable<T>.count(predicate: (T) -> Boolean): Int

    /**
     * Returns the first element that [predicate] holds for, or `null` if there is none.
     */
    @Inline
    public fun <T> Iterable<T>.find(predicate: (T) -> Boolean): T?

    /**
     * Returns the first element that [predicate] holds for.
     *
     * @throws NoSuchElementException if there is none
     */
    @Inline
    public fun <T> Iterable<T>.first(predicate: (T) -> Boolean): T

    /**
     * Returns the first element that [predicate] holds for, or `null` if there is none.
     */
    @Inline
    public fun <T> Iterable<T>.firstOrNull(predicate: (T) -> Boolean): T?

    /**
     * Returns the last element that [predicate] holds for.
     *
     * @throws NoSuchElementException if there is none
     */
    @Inline
    public fun <T> Iterable<T>.last(predicate: (T) -> Boolean): T

    /**
     * Returns the last element that [predicate] holds for, or `null` if there is none.
     */
    @Inline
    public fun <T> Iterable<T>.lastOrNull(predicate: (T) -> Boolean): T?

    /**
     * Returns the index of the first element that [predicate] holds for, or -1 if there is none.
     */
    @Inline
    public fun <T> Iterable<T>.indexOfFirst(predicate: (T) -> Boolean): Int

    /**
     * Returns the index of the last element that [predicate] holds for, or -1 if there is none.
     */
    @Inline
    public fun <T> Iterable<T>.indexOfLast(predicate: (T) -> Boolean): Int

    /**
     * Returns the first element whose key, which [selector] gives, is the greatest.
     *
     * @throws NoSuchElementException if it is empty
     */
    @Inline
    public fun <T, R : Comparable<R>> Iterable<T>.maxBy(selector: (T) -> R): T

    /**
     * Returns the first element whose key, which [selector] gives, is the greatest, or `null` if
     * there is none.
     */
    @Inline
    public fun <T, R : Comparable<R>> Iterable<T>.maxByOrNull(selector: (T) -> R): T?

    /**
     * Returns the first element whose key, which [selector] gives, is the least.
     *
     * @throws NoSuchElementException if it is empty
     */
    @Inline
    public fun <T, R : Comparable<R>> Iterable<T>.minBy(selector: (T) -> R): T

    /**
     * Returns the first element whose key, which [selector] gives, is the least, or `null` if there
     * is none.
     */
    @Inline
    public fun <T, R : Comparable<R>> Iterable<T>.minByOrNull(selector: (T) -> R): T?

    /**
     * Returns the greatest key that [selector] gives for the elements.
     *
     * @throws NoSuchElementException if it is empty
     */
    @Inline
    public fun <T, R : Comparable<R>> Iterable<T>.maxOf(selector: (T) -> R): R

    /**
     * Returns the least key that [selector] gives for the elements.
     *
     * @throws NoSuchElementException if it is empty
     */
    @Inline
    public fun <T, R : Comparable<R>> Iterable<T>.minOf(selector: (T) -> R): R

    /**
     * Returns the sum of the elements. Bytes and shorts sum to an `Int`, like in Kotlin.
     */
    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("sumOfByte")
    @Inline(member = "sumOfByte")
    public fun Iterable<Byte>.sum(): Int

    /**
     * Returns the sum of the elements. Bytes and shorts sum to an `Int`, like in Kotlin.
     */
    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("sumOfShort")
    @Inline(member = "sumOfShort")
    public fun Iterable<Short>.sum(): Int

    /**
     * Returns the sum of the elements. Bytes and shorts sum to an `Int`, like in Kotlin.
     */
    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("sumOfInt")
    @Inline(member = "sumOfInt")
    public fun Iterable<Int>.sum(): Int

    /**
     * Returns the sum of the elements. Bytes and shorts sum to an `Int`, like in Kotlin.
     */
    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("sumOfLong")
    @Inline(member = "sumOfLong")
    public fun Iterable<Long>.sum(): Long

    /**
     * Returns the sum of the elements. Bytes and shorts sum to an `Int`, like in Kotlin.
     */
    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("sumOfFloat")
    @Inline(member = "sumOfFloat")
    public fun Iterable<Float>.sum(): Float

    /**
     * Returns the sum of the elements. Bytes and shorts sum to an `Int`, like in Kotlin.
     */
    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("sumOfDouble")
    @Inline(member = "sumOfDouble")
    public fun Iterable<Double>.sum(): Double

    /**
     * Returns the sum of what [selector] gives for each element.
     */
    @Inline
    public fun <T, N : Number> Iterable<T>.sumOf(selector: (T) -> N): N

    /**
     * Returns the average of the elements, or NaN if there is none.
     */
    @Inline
    public fun <N : Number> Iterable<N>.average(): Double

    /**
     * Returns a list of the elements whose key, which [selector] gives, was not seen before, in
     * order.
     */
    @Inline
    public fun <T, K> Iterable<T>.distinctBy(selector: (T) -> K): List<T>

    /**
     * Returns a list of the first elements that [predicate] holds for.
     */
    @Inline
    public fun <T> Iterable<T>.takeWhile(predicate: (T) -> Boolean): List<T>

    /**
     * Returns a list of the elements after the first ones that [predicate] holds for.
     */
    @Inline
    public fun <T> Iterable<T>.dropWhile(predicate: (T) -> Boolean): List<T>

    /**
     * Splits the elements into a pair of lists: those that [predicate] holds for, then the others.
     */
    @Inline
    public fun <T> Iterable<T>.partition(predicate: (T) -> Boolean): Pair<List<T>, List<T>>

    /**
     * Returns a list of what [transform] gives for the elements at the same index here and in
     * [other], as long as the shorter one.
     */
    @Inline
    public fun <T, R, V> Iterable<T>.zip(other: Iterable<R>, transform: (a: T, b: R) -> V): List<V>

    /**
     * Groups the elements by the key that [keySelector] gives, into a map of lists in the order of
     * their first occurrence.
     */
    @Inline
    public fun <T, K> Iterable<T>.groupBy(keySelector: (T) -> K): Map<K, List<T>>

    /**
     * Returns a map of the pairs that [transform] gives for each element. A repeated key keeps its
     * first place and takes the last value.
     */
    @Inline
    public fun <T, K, V> Iterable<T>.associate(transform: (T) -> Pair<K, V>): Map<K, V>

    /**
     * Returns a map of the elements by the key that [keySelector] gives. A repeated key keeps its
     * first place and takes the last element.
     */
    @Inline
    public fun <T, K> Iterable<T>.associateBy(keySelector: (T) -> K): Map<K, T>

    /**
     * Returns a map of the elements to the value that [valueSelector] gives. A repeated key keeps
     * its first place and takes the last value.
     */
    @Inline
    public fun <K, V> Iterable<K>.associateWith(valueSelector: (K) -> V): Map<K, V>

    /**
     * Returns a list of the elements sorted by the key that [selector] gives, which is stable.
     * [selector] cannot return from the program.
     */
    @Inline
    public fun <T, R : Comparable<R>> Iterable<T>.sortedBy(@Crossinline selector: (T) -> R): List<T>

    /**
     * Returns a list of the elements sorted by the key that [selector] gives, in descending order,
     * which is stable.
     * [selector] cannot return from the program.
     */
    @Inline
    public fun <T, R : Comparable<R>> Iterable<T>.sortedByDescending(
        @Crossinline selector: (T) -> R
    ): List<T>

    /**
     * Returns a list of the elements sorted by [comparator], which is stable.
     */
    @Inline
    public fun <T> Iterable<T>.sortedWith(comparator: Comparator<in T>): List<T>

    /**
     * Returns the first greatest element by [comparator].
     *
     * @throws NoSuchElementException if it is empty
     */
    @Inline
    public fun <T> Iterable<T>.maxWith(comparator: Comparator<in T>): T

    /**
     * Returns the first greatest element by [comparator], or `null` if there is none.
     */
    @Inline
    public fun <T> Iterable<T>.maxWithOrNull(comparator: Comparator<in T>): T?

    /**
     * Returns the first least element by [comparator].
     *
     * @throws NoSuchElementException if it is empty
     */
    @Inline
    public fun <T> Iterable<T>.minWith(comparator: Comparator<in T>): T

    /**
     * Returns the first least element by [comparator], or `null` if there is none.
     */
    @Inline
    public fun <T> Iterable<T>.minWithOrNull(comparator: Comparator<in T>): T?

    ///////////////////////////////////////////////////////////////////////////
    // Comparators
    ///////////////////////////////////////////////////////////////////////////

    // Like kotlin.comparisons. The first key decides, the next ones break its ties, and a null
    // key comes first. A selector cannot return from the program.

    /**
     * Returns a comparator that compares values by the key that [selector] gives, a `null` key
     * first.
     */
    @Inline
    public fun <T> compareBy(@Crossinline selector: (T) -> Comparable<*>?): Comparator<T>

    /**
     * Returns a comparator that compares values by the keys of [selectors]. The first key decides,
     * and the next ones break its ties. A `null` key comes first.
     */
    @Inline
    public fun <T> compareBy(vararg selectors: (T) -> Comparable<*>?): Comparator<T>

    /**
     * Returns a comparator that compares values by the key that [selector] gives, in descending
     * order.
     */
    @Inline
    public fun <T> compareByDescending(@Crossinline selector: (T) -> Comparable<*>?): Comparator<T>

    /**
     * Returns a comparator that breaks the ties of this one by the key that [selector] gives.
     */
    @Inline
    public fun <T> Comparator<T>.thenBy(@Crossinline selector: (T) -> Comparable<*>?): Comparator<T>

    /**
     * Returns a comparator that breaks the ties of this one by the key that [selector] gives, in
     * descending order.
     */
    @Inline
    public fun <T> Comparator<T>.thenByDescending(
        @Crossinline selector: (T) -> Comparable<*>?
    ): Comparator<T>

    /**
     * Returns a comparator that breaks the ties of this one with [comparator].
     */
    @Inline
    public infix fun <T> Comparator<T>.then(comparator: Comparator<in T>): Comparator<T>

    /**
     * Returns a comparator that breaks the ties of this one with [comparator], reversed.
     */
    @Inline
    public infix fun <T> Comparator<T>.thenDescending(comparator: Comparator<in T>): Comparator<T>

    /**
     * Returns a comparator in the reverse order of this one.
     */
    @Inline
    public fun <T> Comparator<T>.reversed(): Comparator<T>

    /**
     * Returns a comparator in the natural order of comparable values.
     */
    @Inline
    public fun <T : Comparable<T>> naturalOrder(): Comparator<T>

    /**
     * Returns a comparator in the reverse natural order of comparable values.
     */
    @Inline
    public fun <T : Comparable<T>> reverseOrder(): Comparator<T>

    // A comparator with its own comparison, like Kotlin's Comparator { a, b -> }, negative when the
    // first value comes first. Sorting with one compares the elements in the program.

    /**
     * Returns a comparator with its own [comparison]. It gives a negative number when its first
     * value comes first, zero when both are equal, and a positive number otherwise.
     */
    @Inline
    public fun <T> Comparator(@Crossinline comparison: (a: T, b: T) -> Int): Comparator<T>

    /**
     * Compares two comparable values, `null` first. It gives zero when they are equal, a negative
     * number when [a] comes first, and a positive number otherwise.
     */
    @Inline
    public fun <T : Comparable<*>> compareValues(a: T?, b: T?): Int

    ///////////////////////////////////////////////////////////////////////////
    // Collections, continued
    ///////////////////////////////////////////////////////////////////////////

    // Like Kotlin, each result goes into the destination when its element is reached, and the
    // destination is given back.

    /**
     * Adds the elements that [predicate] holds for to [destination], and returns it.
     */
    @IgnorableReturnValue
    @Inline
    public fun <T, C : MutableCollection<in T>> Iterable<T>.filterTo(
        destination: C,
        predicate: (T) -> Boolean
    ): C

    /**
     * Adds the elements that [predicate] does not hold for to [destination], and returns it.
     */
    @IgnorableReturnValue
    @Inline
    public fun <T, C : MutableCollection<in T>> Iterable<T>.filterNotTo(
        destination: C,
        predicate: (T) -> Boolean
    ): C

    /**
     * Adds the elements that [predicate] holds for, given their index, to [destination], and
     * returns it.
     */
    @IgnorableReturnValue
    @Inline
    public fun <T, C : MutableCollection<in T>> Iterable<T>.filterIndexedTo(
        destination: C,
        predicate: (index: Int, T) -> Boolean
    ): C

    /**
     * Adds what [transform] gives for each element to [destination], and returns it.
     */
    @IgnorableReturnValue
    @Inline
    public fun <T, R, C : MutableCollection<in R>> Iterable<T>.mapTo(
        destination: C,
        transform: (T) -> R
    ): C

    /**
     * Adds what [transform] gives for each element and its index to [destination], and returns it.
     */
    @IgnorableReturnValue
    @Inline
    public fun <T, R, C : MutableCollection<in R>> Iterable<T>.mapIndexedTo(
        destination: C,
        transform: (index: Int, T) -> R
    ): C

    /**
     * Adds the results of [transform] on each element that are not `null` to [destination], and
     * returns it.
     */
    @IgnorableReturnValue
    @Inline
    public fun <T, R : Any, C : MutableCollection<in R>> Iterable<T>.mapNotNullTo(
        destination: C,
        transform: (T) -> R?
    ): C

    /**
     * Adds all the elements that [transform] gives for each element to [destination], and returns
     * it.
     */
    @IgnorableReturnValue
    @Inline
    public fun <T, R, C : MutableCollection<in R>> Iterable<T>.flatMapTo(
        destination: C,
        transform: (T) -> Iterable<R>
    ): C

    /**
     * Puts the pairs that [transform] gives for each element into [destination], and returns it.
     */
    @IgnorableReturnValue
    @Inline
    public fun <T, K, V, M : MutableMap<in K, in V>> Iterable<T>.associateTo(
        destination: M,
        transform: (T) -> Pair<K, V>
    ): M

    /**
     * Puts the elements by the key that [keySelector] gives into [destination], and returns it.
     */
    @IgnorableReturnValue
    @Inline
    public fun <T, K, M : MutableMap<in K, in T>> Iterable<T>.associateByTo(
        destination: M,
        keySelector: (T) -> K
    ): M

    /**
     * Puts the elements with the value that [valueSelector] gives into [destination], and returns
     * it.
     */
    @IgnorableReturnValue
    @Inline
    public fun <K, V, M : MutableMap<in K, in V>> Iterable<K>.associateWithTo(
        destination: M,
        valueSelector: (K) -> V
    ): M

    /**
     * Adds every element to [destination], and returns it.
     */
    @IgnorableReturnValue
    @Inline
    public fun <T, C : MutableCollection<in T>> Iterable<T>.toCollection(destination: C): C

    /**
     * Returns the last element that [predicate] holds for, or `null` if there is none.
     */
    @Inline
    public fun <T> Iterable<T>.findLast(predicate: (T) -> Boolean): T?

    /**
     * Returns the greatest key that [selector] gives for the elements, or `null` if there is none.
     */
    @Inline
    public fun <T, R : Comparable<R>> Iterable<T>.maxOfOrNull(selector: (T) -> R): R?

    /**
     * Returns the least key that [selector] gives for the elements, or `null` if there is none.
     */
    @Inline
    public fun <T, R : Comparable<R>> Iterable<T>.minOfOrNull(selector: (T) -> R): R?

    /**
     * Accumulates the elements into a value from [initial], applying [operation] to the index of
     * each element, the value so far and the element, in order.
     */
    @Inline
    public fun <T, R> Iterable<T>.foldIndexed(
        initial: R,
        operation: (index: Int, acc: R, T) -> R
    ): R

    /**
     * Accumulates the elements into a value from the first one, applying [operation] to the index
     * of each next element, the value so far and the element.
     *
     * @throws UnsupportedOperationException if it is empty
     */
    @Inline
    public fun <S, T : S> Iterable<T>.reduceIndexed(operation: (index: Int, acc: S, T) -> S): S

    /**
     * Accumulates the elements into a value from the first one, applying [operation] to the index
     * of each next element, the value so far and the element. It gives `null` if there is no
     * element.
     */
    @Inline
    public fun <S, T : S> Iterable<T>.reduceIndexedOrNull(
        operation: (index: Int, acc: S, T) -> S
    ): S?

    /**
     * Accumulates the elements into a value from the last one, applying [operation] to each
     * previous element and the value so far.
     *
     * @throws UnsupportedOperationException if it is empty
     */
    @Inline
    public fun <S, T : S> List<T>.reduceRight(operation: (T, acc: S) -> S): S

    /**
     * Accumulates the elements into a value from the last one, applying [operation] to each
     * previous element and the value so far. It gives `null` if there is no element.
     */
    @Inline
    public fun <S, T : S> List<T>.reduceRightOrNull(operation: (T, acc: S) -> S): S?

    /**
     * Groups the elements by the key that [keySelector] gives into [destination], and returns it.
     */
    @IgnorableReturnValue
    @Inline
    public fun <T, K, M : MutableMap<K, MutableList<T>>> Iterable<T>.groupByTo(
        destination: M,
        keySelector: (T) -> K
    ): M

    /**
     * Returns a list of the values that accumulating the elements from [initial] goes through,
     * [initial] first.
     */
    @Inline
    public fun <T, R> Iterable<T>.runningFold(initial: R, operation: (acc: R, T) -> R): List<R>

    /**
     * Runs [action] on each element, and returns the collection itself.
     */
    @IgnorableReturnValue
    @Inline
    public fun <T, C : Iterable<T>> C.onEach(action: (T) -> Unit): C

    // Like Kotlin, its transform is not inline, so it may not return from the program.

    /**
     * Returns what [transform] gives for each window of [size] elements, each [step] elements after
     * the previous one. The last windows may be smaller when [partialWindows] is true.
     */
    @Inline
    public fun <T, R> Iterable<T>.windowed(
        size: Int,
        step: Int = 1,
        partialWindows: Boolean = false,
        @Crossinline transform: (List<T>) -> R
    ): List<R>

    /**
     * Removes the elements that [predicate] holds for, and tells whether there was any.
     */
    @IgnorableReturnValue
    @Inline
    public fun <T> MutableIterable<T>.removeAll(predicate: (T) -> Boolean): Boolean

    /**
     * Keeps only the elements that [predicate] holds for, and tells whether others were removed.
     */
    @IgnorableReturnValue
    @Inline
    public fun <T> MutableIterable<T>.retainAll(predicate: (T) -> Boolean): Boolean

    /**
     * Tells whether there is an element.
     */
    @Inline
    public fun <T> Collection<T>.isNotEmpty(): Boolean

    /**
     * Tells whether there is an element.
     */
    @Inline
    public fun <T> Iterable<T>.any(): Boolean

    /**
     * Tells whether there is no element.
     */
    @Inline
    public fun <T> Iterable<T>.none(): Boolean

    /**
     * Returns the number of elements.
     */
    @Inline
    public fun <T> Iterable<T>.count(): Int

    /**
     * Returns the first element.
     *
     * @throws NoSuchElementException if it is empty
     */
    @Inline
    public fun <T> Iterable<T>.first(): T

    /**
     * Returns the last element.
     *
     * @throws NoSuchElementException if it is empty
     */
    @Inline
    public fun <T> Iterable<T>.last(): T

    /**
     * Returns the first element, or `null` if there is none.
     */
    @Inline
    public fun <T> Iterable<T>.firstOrNull(): T?

    /**
     * Returns the last element, or `null` if there is none.
     */
    @Inline
    public fun <T> Iterable<T>.lastOrNull(): T?

    /**
     * Returns a random element.
     *
     * @throws NoSuchElementException if it is empty
     */
    @Inline
    public fun <T> Iterable<T>.random(): T

    /**
     * Returns the first greatest element.
     *
     * @throws NoSuchElementException if it is empty
     */
    @Inline
    public fun <T : Comparable<T>> Iterable<T>.max(): T

    /**
     * Returns the first least element.
     *
     * @throws NoSuchElementException if it is empty
     */
    @Inline
    public fun <T : Comparable<T>> Iterable<T>.min(): T

    /**
     * Returns the first greatest element, or `null` if there is none.
     */
    @Inline
    public fun <T : Comparable<T>> Iterable<T>.maxOrNull(): T?

    /**
     * Returns the first least element, or `null` if there is none.
     */
    @Inline
    public fun <T : Comparable<T>> Iterable<T>.minOrNull(): T?

    /**
     * Returns a new list of the elements, which later changes of the collection do not reach.
     */
    @Inline
    public fun <T> Iterable<T>.toList(): List<T>

    /**
     * Returns a new set of the distinct elements, in the order of their first occurrence.
     */
    @Inline
    public fun <T> Iterable<T>.toSet(): Set<T>

    /**
     * Returns the elements as a flow, for a function that takes one.
     */
    @Inline
    public fun <T> Iterable<T>.asFlow(): Flow<T>

    /**
     * Returns a list of the distinct elements, in the order of their first occurrence.
     */
    @Inline
    public fun <T> Iterable<T>.distinct(): List<T>

    /**
     * Returns a set of the elements that [other] holds too.
     */
    @Inline
    public infix fun <T> Iterable<T>.intersect(other: Iterable<T>): Set<T>

    /**
     * Returns a set of the elements, then those of [other].
     */
    @Inline
    public infix fun <T> Iterable<T>.union(other: Iterable<T>): Set<T>

    /**
     * Returns a set of the elements that [other] does not hold.
     */
    @Inline
    public infix fun <T> Iterable<T>.subtract(other: Iterable<T>): Set<T>

    /**
     * Returns a list of pairs of the elements at the same index here and in [other], as long as the
     * shorter one.
     */
    @Inline
    public infix fun <T, R> Iterable<T>.zip(other: Iterable<R>): List<Pair<T, R>>

    /**
     * Splits the elements into lists of [size], the last one maybe shorter.
     */
    @Inline
    public fun <T> Iterable<T>.chunked(size: Int): List<List<T>>

    /**
     * Returns the windows of [size] elements, each [step] elements after the previous one. The last
     * windows may be smaller when [partialWindows] is true.
     */
    @Inline
    public fun <T> Iterable<T>.windowed(
        size: Int,
        step: Int = 1,
        partialWindows: Boolean = false
    ): List<List<T>>

    /**
     * Returns a list of the first [n] elements.
     *
     * @throws IllegalArgumentException if [n] is negative
     */
    @Inline
    public fun <T> Iterable<T>.take(n: Int): List<T>

    /**
     * Returns a list of the elements after the first [n].
     *
     * @throws IllegalArgumentException if [n] is negative
     */
    @Inline
    public fun <T> Iterable<T>.drop(n: Int): List<T>

    /**
     * Returns a list of the elements in a random order.
     */
    @Inline
    public fun <T> Iterable<T>.shuffled(): List<T>

    /**
     * Returns a list of the elements in reverse order.
     */
    @Inline
    public fun <T> Iterable<T>.reversed(): List<T>

    // A new list in natural order. Sorting by a lambda runs in a block.

    /**
     * Returns a list of the elements in their natural order.
     */
    @Inline
    public fun <T : Comparable<T>> Iterable<T>.sorted(): List<T>

    /**
     * Returns a list of the elements in their reverse natural order.
     */
    @Inline
    public fun <T : Comparable<T>> Iterable<T>.sortedDescending(): List<T>

    /**
     * Returns a map of the pairs. A repeated key keeps its first place and takes the last value.
     */
    @Inline
    public fun <K, V> Iterable<Pair<K, V>>.toMap(): Map<K, V>

    /**
     * Returns the element at [index], or `null` if the index is out of bounds.
     */
    @Inline
    public fun <T> List<T>.getOrNull(index: Int): T?

    /**
     * Returns a list of the last [n] elements.
     *
     * @throws IllegalArgumentException if [n] is negative
     */
    @Inline
    public fun <T> List<T>.takeLast(n: Int): List<T>

    /**
     * Returns a list of the elements before the last [n].
     *
     * @throws IllegalArgumentException if [n] is negative
     */
    @Inline
    public fun <T> List<T>.dropLast(n: Int): List<T>

    ///////////////////////////////////////////////////////////////////////////
    // Arrays
    ///////////////////////////////////////////////////////////////////////////

    // Like the collections.

    /**
     * Runs [action] on each element.
     */
    @Inline
    public fun <T> Array<T>.forEach(action: (T) -> Unit)

    /**
     * Runs [action] on each element, with its index.
     */
    @Inline
    public fun <T> Array<T>.forEachIndexed(action: (index: Int, T) -> Unit)

    /**
     * Returns a list of what [transform] gives for each element.
     */
    @Inline
    public fun <T, R> Array<T>.map(transform: (T) -> R): List<R>

    /**
     * Returns a list of what [transform] gives for each element, with its index.
     */
    @Inline
    public fun <T, R> Array<T>.mapIndexed(transform: (index: Int, T) -> R): List<R>

    /**
     * Returns a list of the results of [transform] on each element that are not `null`.
     */
    @Inline
    public fun <T, R : Any> Array<T>.mapNotNull(transform: (T) -> R?): List<R>

    /**
     * Returns a list of all the elements that [transform] gives for each element.
     */
    @Inline
    public fun <T, R> Array<T>.flatMap(transform: (T) -> Iterable<R>): List<R>

    /**
     * Returns a list of the elements that [predicate] holds for.
     */
    @Inline
    public fun <T> Array<T>.filter(predicate: (T) -> Boolean): List<T>

    /**
     * Returns a list of the elements that [predicate] does not hold for.
     */
    @Inline
    public fun <T> Array<T>.filterNot(predicate: (T) -> Boolean): List<T>

    /**
     * Returns a list of the elements that [predicate] holds for, given their index.
     */
    @Inline
    public fun <T> Array<T>.filterIndexed(predicate: (index: Int, T) -> Boolean): List<T>

    /**
     * Accumulates the elements into a value from [initial], applying [operation] to the value so
     * far and each element in order.
     */
    @Inline
    public fun <T, R> Array<T>.fold(initial: R, operation: (acc: R, T) -> R): R

    /**
     * Accumulates the elements into a value from the first one, applying [operation] to the value
     * so far and each next element.
     *
     * @throws UnsupportedOperationException if it is empty
     */
    @Inline
    public fun <S, T : S> Array<T>.reduce(operation: (acc: S, T) -> S): S

    /**
     * Accumulates the elements into a value from the first one, applying [operation] to the value
     * so far and each next element. It gives `null` if there is no element.
     */
    @Inline
    public fun <S, T : S> Array<T>.reduceOrNull(operation: (acc: S, T) -> S): S?

    /**
     * Joins the elements into a string, separated by [separator], between [prefix] and [postfix].
     * When [limit] is not negative, only the first [limit] elements appear, then [truncated].
     * [transform] gives the text of each element, or its own text when it is `null`.
     */
    @Inline
    public fun <T> Array<T>.joinToString(
        separator: String = ", ",
        prefix: String = "",
        postfix: String = "",
        limit: Int = -1,
        truncated: String = "...",
        transform: ((T) -> String)? = null
    ): String

    /**
     * Tells whether [predicate] holds for an element. The search stops at the first one that does.
     */
    @Inline
    public fun <T> Array<T>.any(predicate: (T) -> Boolean): Boolean

    /**
     * Tells whether [predicate] holds for every element, which an empty one does. The search stops
     * at the first element that it does not hold for.
     */
    @Inline
    public fun <T> Array<T>.all(predicate: (T) -> Boolean): Boolean

    /**
     * Tells whether [predicate] holds for no element. The search stops at the first one that it
     * holds for.
     */
    @Inline
    public fun <T> Array<T>.none(predicate: (T) -> Boolean): Boolean

    /**
     * Returns the number of elements that [predicate] holds for.
     */
    @Inline
    public fun <T> Array<T>.count(predicate: (T) -> Boolean): Int

    /**
     * Returns the first element that [predicate] holds for, or `null` if there is none.
     */
    @Inline
    public fun <T> Array<T>.find(predicate: (T) -> Boolean): T?

    /**
     * Returns the first element that [predicate] holds for.
     *
     * @throws NoSuchElementException if there is none
     */
    @Inline
    public fun <T> Array<T>.first(predicate: (T) -> Boolean): T

    /**
     * Returns the first element that [predicate] holds for, or `null` if there is none.
     */
    @Inline
    public fun <T> Array<T>.firstOrNull(predicate: (T) -> Boolean): T?

    /**
     * Returns the last element that [predicate] holds for.
     *
     * @throws NoSuchElementException if there is none
     */
    @Inline
    public fun <T> Array<T>.last(predicate: (T) -> Boolean): T

    /**
     * Returns the last element that [predicate] holds for, or `null` if there is none.
     */
    @Inline
    public fun <T> Array<T>.lastOrNull(predicate: (T) -> Boolean): T?

    /**
     * Returns the index of the first element that [predicate] holds for, or -1 if there is none.
     */
    @Inline
    public fun <T> Array<T>.indexOfFirst(predicate: (T) -> Boolean): Int

    /**
     * Returns the index of the last element that [predicate] holds for, or -1 if there is none.
     */
    @Inline
    public fun <T> Array<T>.indexOfLast(predicate: (T) -> Boolean): Int

    /**
     * Returns the first element whose key, which [selector] gives, is the greatest.
     *
     * @throws NoSuchElementException if it is empty
     */
    @Inline
    public fun <T, R : Comparable<R>> Array<T>.maxBy(selector: (T) -> R): T

    /**
     * Returns the first element whose key, which [selector] gives, is the greatest, or `null` if
     * there is none.
     */
    @Inline
    public fun <T, R : Comparable<R>> Array<T>.maxByOrNull(selector: (T) -> R): T?

    /**
     * Returns the first element whose key, which [selector] gives, is the least.
     *
     * @throws NoSuchElementException if it is empty
     */
    @Inline
    public fun <T, R : Comparable<R>> Array<T>.minBy(selector: (T) -> R): T

    /**
     * Returns the first element whose key, which [selector] gives, is the least, or `null` if there
     * is none.
     */
    @Inline
    public fun <T, R : Comparable<R>> Array<T>.minByOrNull(selector: (T) -> R): T?

    /**
     * Returns the greatest key that [selector] gives for the elements.
     *
     * @throws NoSuchElementException if it is empty
     */
    @Inline
    public fun <T, R : Comparable<R>> Array<T>.maxOf(selector: (T) -> R): R

    /**
     * Returns the least key that [selector] gives for the elements.
     *
     * @throws NoSuchElementException if it is empty
     */
    @Inline
    public fun <T, R : Comparable<R>> Array<T>.minOf(selector: (T) -> R): R

    /**
     * Returns the sum of the elements. Bytes and shorts sum to an `Int`, like in Kotlin.
     */
    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("sumOfByte")
    @Inline(member = "sumOfByte")
    public fun Array<Byte>.sum(): Int

    /**
     * Returns the sum of the elements. Bytes and shorts sum to an `Int`, like in Kotlin.
     */
    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("sumOfShort")
    @Inline(member = "sumOfShort")
    public fun Array<Short>.sum(): Int

    /**
     * Returns the sum of the elements. Bytes and shorts sum to an `Int`, like in Kotlin.
     */
    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("sumOfInt")
    @Inline(member = "sumOfInt")
    public fun Array<Int>.sum(): Int

    /**
     * Returns the sum of the elements. Bytes and shorts sum to an `Int`, like in Kotlin.
     */
    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("sumOfLong")
    @Inline(member = "sumOfLong")
    public fun Array<Long>.sum(): Long

    /**
     * Returns the sum of the elements. Bytes and shorts sum to an `Int`, like in Kotlin.
     */
    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("sumOfFloat")
    @Inline(member = "sumOfFloat")
    public fun Array<Float>.sum(): Float

    /**
     * Returns the sum of the elements. Bytes and shorts sum to an `Int`, like in Kotlin.
     */
    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("sumOfDouble")
    @Inline(member = "sumOfDouble")
    public fun Array<Double>.sum(): Double

    /**
     * Returns the sum of what [selector] gives for each element.
     */
    @Inline
    public fun <T, N : Number> Array<T>.sumOf(selector: (T) -> N): N

    /**
     * Returns the average of the elements, or NaN if there is none.
     */
    @Inline
    public fun <N : Number> Array<N>.average(): Double

    /**
     * Returns a list of the elements whose key, which [selector] gives, was not seen before, in
     * order.
     */
    @Inline
    public fun <T, K> Array<T>.distinctBy(selector: (T) -> K): List<T>

    /**
     * Returns a list of the first elements that [predicate] holds for.
     */
    @Inline
    public fun <T> Array<T>.takeWhile(predicate: (T) -> Boolean): List<T>

    /**
     * Returns a list of the elements after the first ones that [predicate] holds for.
     */
    @Inline
    public fun <T> Array<T>.dropWhile(predicate: (T) -> Boolean): List<T>

    /**
     * Splits the elements into a pair of lists: those that [predicate] holds for, then the others.
     */
    @Inline
    public fun <T> Array<T>.partition(predicate: (T) -> Boolean): Pair<List<T>, List<T>>

    /**
     * Returns a list of what [transform] gives for the elements at the same index here and in
     * [other], as long as the shorter one.
     */
    @Inline
    public fun <T, R, V> Array<T>.zip(other: Iterable<R>, transform: (a: T, b: R) -> V): List<V>

    /**
     * Groups the elements by the key that [keySelector] gives, into a map of lists in the order of
     * their first occurrence.
     */
    @Inline
    public fun <T, K> Array<T>.groupBy(keySelector: (T) -> K): Map<K, List<T>>

    /**
     * Returns a map of the pairs that [transform] gives for each element. A repeated key keeps its
     * first place and takes the last value.
     */
    @Inline
    public fun <T, K, V> Array<T>.associate(transform: (T) -> Pair<K, V>): Map<K, V>

    /**
     * Returns a map of the elements by the key that [keySelector] gives. A repeated key keeps its
     * first place and takes the last element.
     */
    @Inline
    public fun <T, K> Array<T>.associateBy(keySelector: (T) -> K): Map<K, T>

    /**
     * Returns a map of the elements to the value that [valueSelector] gives. A repeated key keeps
     * its first place and takes the last value.
     */
    @Inline
    public fun <K, V> Array<K>.associateWith(valueSelector: (K) -> V): Map<K, V>

    /**
     * Returns a list of the elements sorted by the key that [selector] gives, which is stable.
     * [selector] cannot return from the program.
     */
    @Inline
    public fun <T, R : Comparable<R>> Array<T>.sortedBy(
        @Crossinline selector: (T) -> R
    ): List<T>

    /**
     * Returns a list of the elements sorted by the key that [selector] gives, in descending order,
     * which is stable.
     * [selector] cannot return from the program.
     */
    @Inline
    public fun <T, R : Comparable<R>> Array<T>.sortedByDescending(
        @Crossinline selector: (T) -> R
    ): List<T>

    /**
     * Returns a list of the elements sorted by [comparator], which is stable.
     */
    @Inline
    public fun <T> Array<T>.sortedWith(comparator: Comparator<in T>): List<T>

    /**
     * Returns the first greatest element by [comparator].
     *
     * @throws NoSuchElementException if it is empty
     */
    @Inline
    public fun <T> Array<T>.maxWith(comparator: Comparator<in T>): T

    /**
     * Returns the first greatest element by [comparator], or `null` if there is none.
     */
    @Inline
    public fun <T> Array<T>.maxWithOrNull(comparator: Comparator<in T>): T?

    /**
     * Returns the first least element by [comparator].
     *
     * @throws NoSuchElementException if it is empty
     */
    @Inline
    public fun <T> Array<T>.minWith(comparator: Comparator<in T>): T

    /**
     * Returns the first least element by [comparator], or `null` if there is none.
     */
    @Inline
    public fun <T> Array<T>.minWithOrNull(comparator: Comparator<in T>): T?

    // Like Kotlin, each result goes into the destination when its element is reached, and the
    // destination is given back.

    /**
     * Adds the elements that [predicate] holds for to [destination], and returns it.
     */
    @IgnorableReturnValue
    @Inline
    public fun <T, C : MutableCollection<in T>> Array<T>.filterTo(
        destination: C,
        predicate: (T) -> Boolean
    ): C

    /**
     * Adds the elements that [predicate] does not hold for to [destination], and returns it.
     */
    @IgnorableReturnValue
    @Inline
    public fun <T, C : MutableCollection<in T>> Array<T>.filterNotTo(
        destination: C,
        predicate: (T) -> Boolean
    ): C

    /**
     * Adds the elements that [predicate] holds for, given their index, to [destination], and
     * returns it.
     */
    @IgnorableReturnValue
    @Inline
    public fun <T, C : MutableCollection<in T>> Array<T>.filterIndexedTo(
        destination: C,
        predicate: (index: Int, T) -> Boolean
    ): C

    /**
     * Adds what [transform] gives for each element to [destination], and returns it.
     */
    @IgnorableReturnValue
    @Inline
    public fun <T, R, C : MutableCollection<in R>> Array<T>.mapTo(
        destination: C,
        transform: (T) -> R
    ): C

    /**
     * Adds what [transform] gives for each element and its index to [destination], and returns it.
     */
    @IgnorableReturnValue
    @Inline
    public fun <T, R, C : MutableCollection<in R>> Array<T>.mapIndexedTo(
        destination: C,
        transform: (index: Int, T) -> R
    ): C

    /**
     * Adds the results of [transform] on each element that are not `null` to [destination], and
     * returns it.
     */
    @IgnorableReturnValue
    @Inline
    public fun <T, R : Any, C : MutableCollection<in R>> Array<T>.mapNotNullTo(
        destination: C,
        transform: (T) -> R?
    ): C

    /**
     * Adds all the elements that [transform] gives for each element to [destination], and returns
     * it.
     */
    @IgnorableReturnValue
    @Inline
    public fun <T, R, C : MutableCollection<in R>> Array<T>.flatMapTo(
        destination: C,
        transform: (T) -> Iterable<R>
    ): C

    /**
     * Puts the pairs that [transform] gives for each element into [destination], and returns it.
     */
    @IgnorableReturnValue
    @Inline
    public fun <T, K, V, M : MutableMap<in K, in V>> Array<T>.associateTo(
        destination: M,
        transform: (T) -> Pair<K, V>
    ): M

    /**
     * Puts the elements by the key that [keySelector] gives into [destination], and returns it.
     */
    @IgnorableReturnValue
    @Inline
    public fun <T, K, M : MutableMap<in K, in T>> Array<T>.associateByTo(
        destination: M,
        keySelector: (T) -> K
    ): M

    /**
     * Puts the elements with the value that [valueSelector] gives into [destination], and returns
     * it.
     */
    @IgnorableReturnValue
    @Inline
    public fun <K, V, M : MutableMap<in K, in V>> Array<K>.associateWithTo(
        destination: M,
        valueSelector: (K) -> V
    ): M

    /**
     * Adds every element to [destination], and returns it.
     */
    @IgnorableReturnValue
    @Inline
    public fun <T, C : MutableCollection<in T>> Array<T>.toCollection(destination: C): C

    /**
     * Tells whether there is no element.
     */
    @Inline
    public fun <T> Array<T>.isEmpty(): Boolean

    /**
     * Tells whether there is an element.
     */
    @Inline
    public fun <T> Array<T>.isNotEmpty(): Boolean

    /**
     * Tells whether there is an element.
     */
    @Inline
    public fun <T> Array<T>.any(): Boolean

    /**
     * Tells whether there is no element.
     */
    @Inline
    public fun <T> Array<T>.none(): Boolean

    /**
     * Returns the number of elements.
     */
    @Inline
    public fun <T> Array<T>.count(): Int

    /**
     * Returns the element at [index], or `null` if the index is out of bounds.
     */
    @Inline
    public fun <T> Array<T>.getOrNull(index: Int): T?

    /**
     * Returns the first element.
     *
     * @throws NoSuchElementException if it is empty
     */
    @Inline
    public fun <T> Array<T>.first(): T

    /**
     * Returns the last element.
     *
     * @throws NoSuchElementException if it is empty
     */
    @Inline
    public fun <T> Array<T>.last(): T

    /**
     * Returns the first element, or `null` if there is none.
     */
    @Inline
    public fun <T> Array<T>.firstOrNull(): T?

    /**
     * Returns the last element, or `null` if there is none.
     */
    @Inline
    public fun <T> Array<T>.lastOrNull(): T?

    /**
     * Returns a random element.
     *
     * @throws NoSuchElementException if it is empty
     */
    @Inline
    public fun <T> Array<T>.random(): T

    // Elements are equal when every field is, like models.

    /**
     * Tells whether the array holds [element]. Elements are equal when every field is, like models.
     */
    @Inline
    public infix operator fun <T> Array<T>.contains(element: T): Boolean

    /**
     * Returns the index of the first [element], or -1 if the array holds none.
     */
    @Inline
    public fun <T> Array<T>.indexOf(element: T): Int

    /**
     * Returns the index of the last [element], or -1 if the array holds none.
     */
    @Inline
    public fun <T> Array<T>.lastIndexOf(element: T): Int

    /**
     * Returns the first greatest element.
     *
     * @throws NoSuchElementException if it is empty
     */
    @Inline
    public fun <T : Comparable<T>> Array<T>.max(): T

    /**
     * Returns the first least element.
     *
     * @throws NoSuchElementException if it is empty
     */
    @Inline
    public fun <T : Comparable<T>> Array<T>.min(): T

    /**
     * Returns the first greatest element, or `null` if there is none.
     */
    @Inline
    public fun <T : Comparable<T>> Array<T>.maxOrNull(): T?

    /**
     * Returns the first least element, or `null` if there is none.
     */
    @Inline
    public fun <T : Comparable<T>> Array<T>.minOrNull(): T?

    /**
     * Returns a new list of the elements, which later writes of the array do not reach.
     */
    @Inline
    public fun <T> Array<T>.toList(): List<T>

    /**
     * Returns the elements as a list, which later writes of the array reach.
     */
    @Inline
    public fun <T> Array<T>.asList(): List<T>

    /**
     * Returns a new set of the distinct elements, in the order of their first occurrence.
     */
    @Inline
    public fun <T> Array<T>.toSet(): Set<T>

    /**
     * Returns the elements as a flow, read as they are when it is collected.
     */
    @Inline
    public fun <T> Array<T>.asFlow(): Flow<T>

    /**
     * Returns a list of the distinct elements, in the order of their first occurrence.
     */
    @Inline
    public fun <T> Array<T>.distinct(): List<T>

    /**
     * Returns a set of the elements that [other] holds too.
     */
    @Inline
    public infix fun <T> Array<T>.intersect(other: Iterable<T>): Set<T>

    /**
     * Returns a set of the elements, then those of [other].
     */
    @Inline
    public infix fun <T> Array<T>.union(other: Iterable<T>): Set<T>

    /**
     * Returns a set of the elements that [other] does not hold.
     */
    @Inline
    public infix fun <T> Array<T>.subtract(other: Iterable<T>): Set<T>

    /**
     * Returns a list of pairs of the elements at the same index here and in [other], as long as the
     * shorter one.
     */
    @Inline
    public infix fun <T, R> Array<T>.zip(other: Iterable<R>): List<Pair<T, R>>

    /**
     * Splits the elements into lists of [size], the last one maybe shorter.
     */
    @Inline
    public fun <T> Array<T>.chunked(size: Int): List<List<T>>

    /**
     * Returns the windows of [size] elements, each [step] elements after the previous one. The last
     * windows may be smaller when [partialWindows] is true.
     */
    @Inline
    public fun <T> Array<T>.windowed(
        size: Int,
        step: Int = 1,
        partialWindows: Boolean = false
    ): List<List<T>>

    /**
     * Returns a list of the first [n] elements.
     *
     * @throws IllegalArgumentException if [n] is negative
     */
    @Inline
    public fun <T> Array<T>.take(n: Int): List<T>

    /**
     * Returns a list of the last [n] elements.
     *
     * @throws IllegalArgumentException if [n] is negative
     */
    @Inline
    public fun <T> Array<T>.takeLast(n: Int): List<T>

    /**
     * Returns a list of the elements after the first [n].
     *
     * @throws IllegalArgumentException if [n] is negative
     */
    @Inline
    public fun <T> Array<T>.drop(n: Int): List<T>

    /**
     * Returns a list of the elements before the last [n].
     *
     * @throws IllegalArgumentException if [n] is negative
     */
    @Inline
    public fun <T> Array<T>.dropLast(n: Int): List<T>

    /**
     * Returns a list of the elements in a random order.
     */
    @Inline
    public fun <T> Array<T>.shuffled(): List<T>

    /**
     * Returns a list of the elements in reverse order.
     */
    @Inline
    public fun <T> Array<T>.reversed(): List<T>

    /**
     * Returns a list of the elements in their natural order.
     */
    @Inline
    public fun <T : Comparable<T>> Array<T>.sorted(): List<T>

    /**
     * Returns a list of the elements in their reverse natural order.
     */
    @Inline
    public fun <T : Comparable<T>> Array<T>.sortedDescending(): List<T>

    /**
     * Returns the text of the elements, like `[a, b]`.
     */
    @Inline
    public fun <T> Array<T>.contentToString(): String

    /**
     * Tells whether this array holds the same elements as [other], in the same order.
     */
    @Inline
    public infix fun <T> Array<T>.contentEquals(other: Array<T>): Boolean

    /**
     * Tells whether this array holds no byte.
     */
    @Inline
    public fun ByteArray.isEmpty(): Boolean

    /**
     * Tells whether this array holds bytes.
     */
    @Inline
    public fun ByteArray.isNotEmpty(): Boolean

    /**
     * Returns a list of the bytes of this array.
     */
    @Inline
    public fun ByteArray.toList(): List<Byte>

    ///////////////////////////////////////////////////////////////////////////
    // Maps
    ///////////////////////////////////////////////////////////////////////////

    // Like kotlin.collections.

    /**
     * Runs [action] on each entry.
     */
    @Inline
    public fun <K, V> Map<K, V>.forEach(action: (Map.Entry<K, V>) -> Unit)

    /**
     * Returns a list of what [transform] gives for each entry.
     */
    @Inline
    public fun <K, V, R> Map<K, V>.map(transform: (Map.Entry<K, V>) -> R): List<R>

    /**
     * Returns a list of the results of [transform] on each entry that are not `null`.
     */
    @Inline
    public fun <K, V, R : Any> Map<K, V>.mapNotNull(
        transform: (Map.Entry<K, V>) -> R?
    ): List<R>

    /**
     * Returns a list of all the elements that [transform] gives for each entry.
     */
    @Inline
    public fun <K, V, R> Map<K, V>.flatMap(transform: (Map.Entry<K, V>) -> Iterable<R>): List<R>

    /**
     * Adds all the elements that [transform] gives for each entry to [destination], and returns it.
     */
    @IgnorableReturnValue
    @Inline
    public fun <K, V, R, C : MutableCollection<in R>> Map<K, V>.flatMapTo(
        destination: C,
        transform: (Map.Entry<K, V>) -> Iterable<R>
    ): C

    /**
     * Returns a new map with the same keys and the values that [transform] gives.
     */
    @Inline
    public fun <K, V, R> Map<K, V>.mapValues(transform: (Map.Entry<K, V>) -> R): Map<K, R>

    /**
     * Returns a new map with the keys that [transform] gives and the same values. A repeated key
     * takes the last value.
     */
    @Inline
    public fun <K, V, R> Map<K, V>.mapKeys(transform: (Map.Entry<K, V>) -> R): Map<R, V>

    /**
     * Returns a new map of the entries that [predicate] holds for.
     */
    @Inline
    public fun <K, V> Map<K, V>.filter(predicate: (Map.Entry<K, V>) -> Boolean): Map<K, V>

    /**
     * Returns a new map of the entries that [predicate] does not hold for.
     */
    @Inline
    public fun <K, V> Map<K, V>.filterNot(
        predicate: (Map.Entry<K, V>) -> Boolean
    ): Map<K, V>

    /**
     * Returns a new map of the entries whose key [predicate] holds for.
     */
    @Inline
    public fun <K, V> Map<K, V>.filterKeys(predicate: (K) -> Boolean): Map<K, V>

    /**
     * Returns a new map of the entries whose value [predicate] holds for.
     */
    @Inline
    public fun <K, V> Map<K, V>.filterValues(predicate: (V) -> Boolean): Map<K, V>

    /**
     * Tells whether [predicate] holds for an entry. The search stops at the first one that does.
     */
    @Inline
    public fun <K, V> Map<K, V>.any(predicate: (Map.Entry<K, V>) -> Boolean): Boolean

    /**
     * Tells whether [predicate] holds for every entry, which an empty map does. The search stops at
     * the first entry that it does not hold for.
     */
    @Inline
    public fun <K, V> Map<K, V>.all(predicate: (Map.Entry<K, V>) -> Boolean): Boolean

    /**
     * Tells whether [predicate] holds for no entry. The search stops at the first one that it holds
     * for.
     */
    @Inline
    public fun <K, V> Map<K, V>.none(predicate: (Map.Entry<K, V>) -> Boolean): Boolean

    /**
     * Returns the number of entries that [predicate] holds for.
     */
    @Inline
    public fun <K, V> Map<K, V>.count(predicate: (Map.Entry<K, V>) -> Boolean): Int

    /**
     * Returns the first entry whose key, which [selector] gives, is the greatest.
     *
     * @throws NoSuchElementException if it is empty
     */
    @Inline
    public fun <K, V, R : Comparable<R>> Map<K, V>.maxBy(
        selector: (Map.Entry<K, V>) -> R
    ): Map.Entry<K, V>

    /**
     * Returns the first entry whose key, which [selector] gives, is the greatest, or `null` if
     * there is none.
     */
    @Inline
    public fun <K, V, R : Comparable<R>> Map<K, V>.maxByOrNull(
        selector: (Map.Entry<K, V>) -> R
    ): Map.Entry<K, V>?

    /**
     * Returns the first entry whose key, which [selector] gives, is the least.
     *
     * @throws NoSuchElementException if it is empty
     */
    @Inline
    public fun <K, V, R : Comparable<R>> Map<K, V>.minBy(
        selector: (Map.Entry<K, V>) -> R
    ): Map.Entry<K, V>

    /**
     * Returns the first entry whose key, which [selector] gives, is the least, or `null` if there
     * is none.
     */
    @Inline
    public fun <K, V, R : Comparable<R>> Map<K, V>.minByOrNull(
        selector: (Map.Entry<K, V>) -> R
    ): Map.Entry<K, V>?

    /**
     * Returns the value of [key], or the one that [defaultValue] gives when the map has no such
     * key.
     */
    @Inline
    public fun <K, V> Map<K, V>.getOrElse(key: K, defaultValue: () -> V): V

    /**
     * Returns the value of [key]. When the map has none, it puts the one that [defaultValue] gives
     * first.
     */
    @Inline
    public fun <K, V> MutableMap<K, V>.getOrPut(key: K, defaultValue: () -> V): V

    /**
     * Returns the value of [key].
     *
     * @throws NoSuchElementException if the map has no such key
     */
    @Inline
    public fun <K, V> Map<K, V>.getValue(key: K): V

    // Like Kotlin, each result goes into the destination when its entry is reached, and the
    // destination is given back.

    /**
     * Puts the entries that [predicate] holds for into [destination], and returns it.
     */
    @IgnorableReturnValue
    @Inline
    public fun <K, V, M : MutableMap<in K, in V>> Map<K, V>.filterTo(
        destination: M,
        predicate: (Map.Entry<K, V>) -> Boolean
    ): M

    /**
     * Puts the entries that [predicate] does not hold for into [destination], and returns it.
     */
    @IgnorableReturnValue
    @Inline
    public fun <K, V, M : MutableMap<in K, in V>> Map<K, V>.filterNotTo(
        destination: M,
        predicate: (Map.Entry<K, V>) -> Boolean
    ): M

    /**
     * Adds what [transform] gives for each entry to [destination], and returns it.
     */
    @IgnorableReturnValue
    @Inline
    public fun <K, V, R, C : MutableCollection<in R>> Map<K, V>.mapTo(
        destination: C,
        transform: (Map.Entry<K, V>) -> R
    ): C

    /**
     * Adds the results of [transform] on each entry that are not `null` to [destination], and
     * returns it.
     */
    @IgnorableReturnValue
    @Inline
    public fun <K, V, R : Any, C : MutableCollection<in R>> Map<K, V>.mapNotNullTo(
        destination: C,
        transform: (Map.Entry<K, V>) -> R?
    ): C

    /**
     * Puts the entries with the keys that [transform] gives into [destination], and returns it.
     */
    @IgnorableReturnValue
    @Inline
    public fun <K, V, R, M : MutableMap<in R, in V>> Map<K, V>.mapKeysTo(
        destination: M,
        transform: (Map.Entry<K, V>) -> R
    ): M

    /**
     * Puts the entries with the values that [transform] gives into [destination], and returns it.
     */
    @IgnorableReturnValue
    @Inline
    public fun <K, V, R, M : MutableMap<in K, in R>> Map<K, V>.mapValuesTo(
        destination: M,
        transform: (Map.Entry<K, V>) -> R
    ): M

    /**
     * Tells whether the map holds an entry.
     */
    @Inline
    public fun <K, V> Map<K, V>.isNotEmpty(): Boolean

    /**
     * Returns a list of the entries, as pairs.
     */
    @Inline
    public fun <K, V> Map<K, V>.toList(): List<Pair<K, V>>

    ///////////////////////////////////////////////////////////////////////////
    // Text
    ///////////////////////////////////////////////////////////////////////////

    // Like kotlin.text. A limit of 0 splits at every delimiter.

    /**
     * Tells whether the string holds no character.
     */
    @Inline
    public fun String.isEmpty(): Boolean

    /**
     * Tells whether the string holds a character.
     */
    @Inline
    public fun String.isNotEmpty(): Boolean

    /**
     * Tells whether this string holds [other], ignoring case when [ignoreCase] is true.
     */
    @Inline
    public fun String.contains(other: String, ignoreCase: Boolean = false): Boolean

    /**
     * Tells whether this string starts with [prefix], ignoring case when [ignoreCase] is true.
     */
    @Inline
    public fun String.startsWith(prefix: String, ignoreCase: Boolean = false): Boolean

    /**
     * Tells whether this string ends with [suffix], ignoring case when [ignoreCase] is true.
     */
    @Inline
    public fun String.endsWith(suffix: String, ignoreCase: Boolean = false): Boolean

    /**
     * Splits this string around [delimiters]. At each position, the first delimiter that matches
     * splits it. It gives at most [limit] parts, unless [limit] is zero.
     */
    @Inline
    public fun String.split(
        vararg delimiters: String,
        ignoreCase: Boolean = false,
        limit: Int = 0
    ): List<String>

    /**
     * Splits this string around [delimiters]. At each position, the first delimiter that matches
     * splits it. It gives at most [limit] parts, unless [limit] is zero.
     */
    @Inline(member = "splitByChars")
    public fun String.split(
        vararg delimiters: Char,
        ignoreCase: Boolean = false,
        limit: Int = 0
    ): List<String>

    /**
     * Splits this string into lines, at CRLF, LF or CR.
     */
    @Inline
    public fun String.lines(): List<String>

    /**
     * Returns a list of the characters of this string.
     */
    @Inline
    public fun String.toList(): List<Char>

    ///////////////////////////////////////////////////////////////////////////
    // Preconditions
    ///////////////////////////////////////////////////////////////////////////

    // They throw with the messages of Kotlin.

    /**
     * Throws an `IllegalArgumentException` if [value] is false.
     */
    @Inline
    public fun require(value: Boolean)

    /**
     * Throws an `IllegalArgumentException` with the message that [lazyMessage] gives if [value] is
     * false.
     */
    @Inline
    public fun require(value: Boolean, lazyMessage: () -> String)

    /**
     * Throws an `IllegalStateException` if [value] is false.
     */
    @Inline
    public fun check(value: Boolean)

    /**
     * Throws an `IllegalStateException` with the message that [lazyMessage] gives if [value] is
     * false.
     */
    @Inline
    public fun check(value: Boolean, lazyMessage: () -> String)

    /**
     * Returns [value], or throws an `IllegalArgumentException` if it is `null`.
     */
    @Inline
    public fun <T> requireNotNull(value: T?): T

    /**
     * Returns [value], or throws an `IllegalArgumentException` with the message that [lazyMessage]
     * gives if it is `null`.
     */
    @Inline
    public fun <T> requireNotNull(value: T?, lazyMessage: () -> String): T

    /**
     * Returns [value], or throws an `IllegalStateException` if it is `null`.
     */
    @Inline
    public fun <T> checkNotNull(value: T?): T

    /**
     * Returns [value], or throws an `IllegalStateException` with the message that [lazyMessage]
     * gives if it is `null`.
     */
    @Inline
    public fun <T> checkNotNull(value: T?, lazyMessage: () -> String): T

    ///////////////////////////////////////////////////////////////////////////
    // Loops
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Runs [action] [value] times, with the index of each run.
     */
    @Inline
    public fun repeat(value: Int, action: (Int) -> Unit)

    ///////////////////////////////////////////////////////////////////////////
    // Text, continued
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Tells whether [predicate] holds for a character. The search stops at the first one that does.
     */
    @Inline
    public fun String.any(predicate: (Char) -> Boolean): Boolean

    /**
     * Tells whether [predicate] holds for every character, which an empty string does. The search
     * stops at the first character that it does not hold for.
     */
    @Inline
    public fun String.all(predicate: (Char) -> Boolean): Boolean

    /**
     * Tells whether [predicate] holds for no character. The search stops at the first one that it
     * holds for.
     */
    @Inline
    public fun String.none(predicate: (Char) -> Boolean): Boolean

    /**
     * Returns the number of characters that [predicate] holds for.
     */
    @Inline
    public fun String.count(predicate: (Char) -> Boolean): Int

    /**
     * Returns the index of the first character that [predicate] holds for, or -1 if there is none.
     */
    @Inline
    public fun String.indexOfFirst(predicate: (Char) -> Boolean): Int

    /**
     * Returns the index of the last character that [predicate] holds for, or -1 if there is none.
     */
    @Inline
    public fun String.indexOfLast(predicate: (Char) -> Boolean): Int

    /**
     * Returns a string of the characters that [predicate] holds for.
     */
    @Inline
    public fun String.filter(predicate: (Char) -> Boolean): String

    /**
     * Returns a string of the characters that [predicate] does not hold for.
     */
    @Inline
    public fun String.filterNot(predicate: (Char) -> Boolean): String

    /**
     * Returns the first characters that [predicate] holds for.
     */
    @Inline
    public fun String.takeWhile(predicate: (Char) -> Boolean): String

    /**
     * Returns the characters after the first ones that [predicate] holds for.
     */
    @Inline
    public fun String.dropWhile(predicate: (Char) -> Boolean): String

    /**
     * Runs [action] on each character.
     */
    @Inline
    public fun String.forEach(action: (Char) -> Unit)

    /**
     * Runs [action] on each character, with its index.
     */
    @Inline
    public fun String.forEachIndexed(action: (Int, Char) -> Unit)
}