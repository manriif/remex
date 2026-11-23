// The service mirrors members of the Kotlin types, like UByte.plus, as extensions programs call.
@file:Suppress("EXTENSION_SHADOWED_BY_MEMBER")

package shuttle.stdlib

import kotlinx.coroutines.flow.Flow
import shuttle.annotation.Composite
import shuttle.annotation.Crossinline
import shuttle.annotation.Inline
import shuttle.annotation.ProgramOnly
import shuttle.annotation.Service
import kotlin.io.encoding.Base64
import kotlin.jvm.JvmName
import kotlin.random.Random
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.DurationUnit
import kotlin.time.Instant
import kotlin.uuid.Uuid

public const val STDLIB_SERVICE: String = "shuttle.stdlib.StdlibService"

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
    public fun sqrt(value: Double): Double

    public fun cbrt(value: Double): Double

    public fun exp(value: Double): Double

    public fun ln(value: Double): Double

    public fun log10(value: Double): Double

    public fun log2(value: Double): Double

    public fun sin(value: Double): Double

    public fun cos(value: Double): Double

    public fun tan(value: Double): Double

    public fun asin(value: Double): Double

    public fun acos(value: Double): Double

    public fun atan(value: Double): Double

    public fun floor(value: Double): Double

    public fun ceil(value: Double): Double

    public fun round(value: Double): Double

    public fun truncate(value: Double): Double

    public fun log(value: Double, other: Double): Double

    public fun atan2(value: Double, other: Double): Double

    public fun hypot(value: Double, other: Double): Double

    // kotlin.math, on Float
    public fun sqrt(value: Float): Float

    public fun cbrt(value: Float): Float

    public fun exp(value: Float): Float

    public fun ln(value: Float): Float

    public fun log10(value: Float): Float

    public fun log2(value: Float): Float

    public fun sin(value: Float): Float

    public fun cos(value: Float): Float

    public fun tan(value: Float): Float

    public fun asin(value: Float): Float

    public fun acos(value: Float): Float

    public fun atan(value: Float): Float

    public fun floor(value: Float): Float

    public fun ceil(value: Float): Float

    public fun round(value: Float): Float

    public fun truncate(value: Float): Float

    public fun log(value: Float, other: Float): Float

    public fun atan2(value: Float, other: Float): Float

    public fun hypot(value: Float, other: Float): Float

    // kotlin.math, on every number
    public fun abs(value: Int): Int

    public fun abs(value: Long): Long

    public fun abs(value: Float): Float

    public fun abs(value: Double): Double

    public fun min(value: Int, other: Int): Int

    public fun max(value: Int, other: Int): Int

    public fun min(value: Long, other: Long): Long

    public fun max(value: Long, other: Long): Long

    public fun min(value: Float, other: Float): Float

    public fun max(value: Float, other: Float): Float

    public fun min(value: Double, other: Double): Double

    public fun max(value: Double, other: Double): Double

    ///////////////////////////////////////////////////////////////////////////
    // Numbers
    ///////////////////////////////////////////////////////////////////////////

    // Int
    public fun Int.countOneBits(): Int

    public fun Int.countLeadingZeroBits(): Int

    public fun Int.countTrailingZeroBits(): Int

    public fun Int.takeHighestOneBit(): Int

    public fun Int.takeLowestOneBit(): Int

    public fun Int.coerceAtLeast(other: Int): Int

    public fun Int.coerceAtMost(other: Int): Int

    public fun Int.coerceIn(minimumValue: Int, maximumValue: Int): Int

    public fun Int.mod(other: Int): Int

    public fun Int.floorDiv(other: Int): Int

    public fun Int.rotateLeft(other: Int): Int

    public fun Int.rotateRight(other: Int): Int

    public fun Int.toString(other: Int): String

    public fun Int.toHexString(): String

    public fun Int.digitToChar(): Char

    // Long
    public fun Long.countOneBits(): Int

    public fun Long.countLeadingZeroBits(): Int

    public fun Long.countTrailingZeroBits(): Int

    public fun Long.takeHighestOneBit(): Long

    public fun Long.takeLowestOneBit(): Long

    public fun Long.coerceAtLeast(other: Long): Long

    public fun Long.coerceAtMost(other: Long): Long

    public fun Long.coerceIn(minimumValue: Long, maximumValue: Long): Long

    public fun Long.mod(other: Long): Long

    public fun Long.floorDiv(other: Long): Long

    public fun Long.rotateLeft(other: Int): Long

    public fun Long.rotateRight(other: Int): Long

    public fun Long.toString(other: Int): String

    public fun Long.toHexString(): String

    // Float
    public fun Float.isNaN(): Boolean

    public fun Float.isInfinite(): Boolean

    public fun Float.isFinite(): Boolean

    public fun Float.roundToInt(): Int

    public fun Float.roundToLong(): Long

    public fun Float.pow(other: Float): Float

    public fun Float.pow(other: Int): Float

    public fun Float.withSign(other: Float): Float

    public fun Float.withSign(other: Int): Float

    public fun Float.coerceAtLeast(other: Float): Float

    public fun Float.coerceAtMost(other: Float): Float

    public fun Float.coerceIn(minimumValue: Float, maximumValue: Float): Float

    // Double
    public fun Double.isNaN(): Boolean

    public fun Double.isInfinite(): Boolean

    public fun Double.isFinite(): Boolean

    public fun Double.roundToInt(): Int

    public fun Double.roundToLong(): Long

    public fun Double.pow(other: Double): Double

    public fun Double.pow(other: Int): Double

    public fun Double.withSign(other: Double): Double

    public fun Double.withSign(other: Int): Double

    public fun Double.coerceAtLeast(other: Double): Double

    public fun Double.coerceAtMost(other: Double): Double

    public fun Double.coerceIn(minimumValue: Double, maximumValue: Double): Double

    ///////////////////////////////////////////////////////////////////////////
    // Char
    ///////////////////////////////////////////////////////////////////////////

    public fun Char.isDigit(): Boolean

    public fun Char.isLetter(): Boolean

    public fun Char.isLetterOrDigit(): Boolean

    public fun Char.isWhitespace(): Boolean

    public fun Char.isUpperCase(): Boolean

    public fun Char.isLowerCase(): Boolean

    public fun Char.uppercaseChar(): Char

    public fun Char.lowercaseChar(): Char

    public fun Char.uppercase(): String

    public fun Char.lowercase(): String

    public fun Char.digitToInt(): Int

    public fun Char.digitToIntOrNull(): Int?

    public fun Char.digitToInt(radix: Int): Int

    public fun Char.digitToIntOrNull(radix: Int): Int?

    public fun Char.equals(other: Char, ignoreCase: Boolean): Boolean

    public fun Char.titlecase(): String

    ///////////////////////////////////////////////////////////////////////////
    // String
    ///////////////////////////////////////////////////////////////////////////

    public fun String.lowercase(): String

    public fun String.uppercase(): String

    public fun String.trim(): String

    public fun String.trimStart(): String

    public fun String.trimEnd(): String

    public fun String.reversed(): String

    public fun String.isBlank(): Boolean

    public fun String.isNotBlank(): Boolean

    public fun String.first(): Char

    public fun String.last(): Char

    public fun String.firstOrNull(): Char?

    public fun String.lastOrNull(): Char?

    public fun String.substring(other: Int): String

    public fun String.substring(startIndex: Int, endIndex: Int): String

    public fun String.take(other: Int): String

    public fun String.drop(other: Int): String

    public fun String.takeLast(other: Int): String

    public fun String.dropLast(other: Int): String

    public fun String.repeat(other: Int): String

    public fun String.indexOf(string: String, startIndex: Int = 0, ignoreCase: Boolean = false): Int

    public fun String.indexOf(char: Char, startIndex: Int = 0, ignoreCase: Boolean = false): Int

    public fun String.lastIndexOf(
        string: String,
        startIndex: Int = length - 1,
        ignoreCase: Boolean = false
    ): Int

    public fun String.lastIndexOf(
        char: Char,
        startIndex: Int = length - 1,
        ignoreCase: Boolean = false
    ): Int

    public fun String.removePrefix(other: String): String

    public fun String.removeSuffix(other: String): String

    public fun String.replace(oldValue: String, newValue: String): String

    public fun String.padStart(length: Int, padChar: Char): String

    public fun String.padEnd(length: Int, padChar: Char): String

    public fun String.toIntOrNull(): Int?

    public fun String.toLongOrNull(): Long?

    public fun String.toDoubleOrNull(): Double?

    public fun String.encodeToByteArray(): ByteArray

    public fun String.encodeToByteArray(
        startIndex: Int,
        endIndex: Int,
        throwOnInvalidSequence: Boolean
    ): ByteArray

    public fun String.equals(other: String, ignoreCase: Boolean): Boolean

    public fun String.compareTo(other: String, ignoreCase: Boolean): Int

    public fun String.substringBefore(delimiter: String): String

    public fun String.substringAfter(delimiter: String): String

    public fun String.substringBeforeLast(delimiter: String): String

    public fun String.substringAfterLast(delimiter: String): String

    public fun String.removeSurrounding(delimiter: String): String

    public fun String.replace(oldChar: Char, newChar: Char): String

    public fun String.replaceFirst(oldValue: String, newValue: String): String

    public fun String.getOrNull(other: Int): Char?

    public fun String.toInt(): Int

    public fun String.toLong(): Long

    public fun String.toFloat(): Float

    public fun String.toDouble(): Double

    public fun String.toFloatOrNull(): Float?

    public fun String.toInt(radix: Int): Int

    public fun String.toIntOrNull(radix: Int): Int?

    public fun String.toLong(radix: Int): Long

    public fun String.toLongOrNull(radix: Int): Long?

    public fun String.toBoolean(): Boolean

    public fun String.toBooleanStrict(): Boolean

    public fun String.toBooleanStrictOrNull(): Boolean?

    public fun String.hexToInt(): Int

    public fun String.hexToLong(): Long

    public fun String.hexToByteArray(): ByteArray

    // String?
    public fun String?.isNullOrEmpty(): Boolean

    public fun String?.isNullOrBlank(): Boolean

    public fun String?.orEmpty(): String

    ///////////////////////////////////////////////////////////////////////////
    // Sequences
    ///////////////////////////////////////////////////////////////////////////

    // Emitted one by one, like Kotlin's sequences.
    public fun String.splitToSequence(delimiter: String): Flow<String>

    public fun String.lineSequence(): Flow<String>

    public fun String.chunkedSequence(size: Int): Flow<String>

    public fun String.splitToSequence(regex: Regex, limit: Int = 0): Flow<String>

    public fun Regex.findAll(input: String, startIndex: Int = 0): Flow<MatchResult>

    public fun Regex.splitToSequence(input: String, limit: Int = 0): Flow<String>

    ///////////////////////////////////////////////////////////////////////////
    // ByteArray
    ///////////////////////////////////////////////////////////////////////////

    public fun ByteArray.copyOfRange(fromIndex: Int, toIndex: Int): ByteArray

    public fun ByteArray.contentEquals(other: ByteArray): Boolean

    public fun ByteArray.plus(other: ByteArray): ByteArray

    public fun ByteArray.decodeToString(): String

    public fun ByteArray.decodeToString(
        startIndex: Int,
        endIndex: Int,
        throwOnInvalidSequence: Boolean
    ): String

    public fun ByteArray.copyOf(): ByteArray

    public fun ByteArray.copyOf(newSize: Int): ByteArray

    public fun ByteArray.indexOf(element: Byte): Int

    public operator fun ByteArray.contains(element: Byte): Boolean

    public fun ByteArray.toHexString(): String

    public fun ByteArray.contentToString(): String

    ///////////////////////////////////////////////////////////////////////////
    // Unsigned numbers
    ///////////////////////////////////////////////////////////////////////////

    // UByte and UShort arithmetic gives an UInt, like Kotlin.
    // UByte
    public operator fun UByte.plus(other: UByte): UInt

    public operator fun UByte.minus(other: UByte): UInt

    public operator fun UByte.times(other: UByte): UInt

    public operator fun UByte.div(other: UByte): UInt

    public operator fun UByte.rem(other: UByte): UInt

    public infix fun UByte.and(other: UByte): UByte

    public infix fun UByte.or(other: UByte): UByte

    public infix fun UByte.xor(other: UByte): UByte

    public fun UByte.inv(): UByte

    public fun UByte.toByte(): Byte

    public fun UByte.toShort(): Short

    public fun UByte.toInt(): Int

    public fun UByte.toLong(): Long

    public fun UByte.toDouble(): Double

    // UShort
    public operator fun UShort.plus(other: UShort): UInt

    public operator fun UShort.minus(other: UShort): UInt

    public operator fun UShort.times(other: UShort): UInt

    public operator fun UShort.div(other: UShort): UInt

    public operator fun UShort.rem(other: UShort): UInt

    public infix fun UShort.and(other: UShort): UShort

    public infix fun UShort.or(other: UShort): UShort

    public infix fun UShort.xor(other: UShort): UShort

    public fun UShort.inv(): UShort

    public fun UShort.toByte(): Byte

    public fun UShort.toShort(): Short

    public fun UShort.toInt(): Int

    public fun UShort.toLong(): Long

    public fun UShort.toDouble(): Double

    // UInt
    public operator fun UInt.plus(other: UInt): UInt

    public operator fun UInt.minus(other: UInt): UInt

    public operator fun UInt.times(other: UInt): UInt

    public operator fun UInt.div(other: UInt): UInt

    public operator fun UInt.rem(other: UInt): UInt

    public infix fun UInt.and(other: UInt): UInt

    public infix fun UInt.or(other: UInt): UInt

    public infix fun UInt.xor(other: UInt): UInt

    public fun UInt.inv(): UInt

    public infix fun UInt.shl(bitCount: Int): UInt

    public infix fun UInt.shr(bitCount: Int): UInt

    public fun UInt.toByte(): Byte

    public fun UInt.toShort(): Short

    public fun UInt.toInt(): Int

    public fun UInt.toLong(): Long

    public fun UInt.toDouble(): Double

    // ULong
    public operator fun ULong.plus(other: ULong): ULong

    public operator fun ULong.minus(other: ULong): ULong

    public operator fun ULong.times(other: ULong): ULong

    public operator fun ULong.div(other: ULong): ULong

    public operator fun ULong.rem(other: ULong): ULong

    public infix fun ULong.and(other: ULong): ULong

    public infix fun ULong.or(other: ULong): ULong

    public infix fun ULong.xor(other: ULong): ULong

    public fun ULong.inv(): ULong

    public infix fun ULong.shl(bitCount: Int): ULong

    public infix fun ULong.shr(bitCount: Int): ULong

    public fun ULong.toByte(): Byte

    public fun ULong.toShort(): Short

    public fun ULong.toInt(): Int

    public fun ULong.toLong(): Long

    public fun ULong.toDouble(): Double

    // Unsigned numbers from signed ones, like Kotlin's 5.toUInt().
    public fun Int.toUByte(): UByte

    public fun Int.toUShort(): UShort

    public fun Int.toUInt(): UInt

    public fun Int.toULong(): ULong

    public fun Long.toUByte(): UByte

    public fun Long.toUShort(): UShort

    public fun Long.toUInt(): UInt

    public fun Long.toULong(): ULong

    ///////////////////////////////////////////////////////////////////////////
    // Duration
    ///////////////////////////////////////////////////////////////////////////

    // Created like in Kotlin: 2.5.toDuration(DurationUnit.HOURS).
    public fun Int.toDuration(unit: DurationUnit): Duration

    public fun Long.toDuration(unit: DurationUnit): Duration

    public fun Double.toDuration(unit: DurationUnit): Duration

    public operator fun Duration.plus(other: Duration): Duration

    public operator fun Duration.minus(other: Duration): Duration

    public operator fun Duration.times(other: Int): Duration

    public operator fun Duration.times(other: Double): Duration

    public operator fun Duration.div(other: Int): Duration

    public operator fun Duration.div(other: Double): Duration

    public operator fun Duration.div(other: Duration): Double

    public operator fun Duration.unaryMinus(): Duration

    public fun Duration.coerceAtLeast(other: Duration): Duration

    public fun Duration.coerceAtMost(other: Duration): Duration

    public fun Duration.coerceIn(minimumValue: Duration, maximumValue: Duration): Duration

    public fun Duration.isNegative(): Boolean

    public fun Duration.isPositive(): Boolean

    public fun Duration.isInfinite(): Boolean

    public fun Duration.isFinite(): Boolean

    public fun Duration.toDouble(unit: DurationUnit): Double

    public fun Duration.toLong(unit: DurationUnit): Long

    public fun Duration.toIsoString(): String

    public fun Duration.Companion.parseOrNull(value: String): Duration?

    public fun Duration.Companion.parseIsoStringOrNull(value: String): Duration?

    ///////////////////////////////////////////////////////////////////////////
    // Instant
    ///////////////////////////////////////////////////////////////////////////

    public operator fun Instant.plus(other: Duration): Instant

    public operator fun Instant.minus(other: Duration): Instant

    public operator fun Instant.minus(other: Instant): Duration

    public fun Instant.toEpochMilliseconds(): Long

    public fun Instant.Companion.parseOrNull(value: String): Instant?

    ///////////////////////////////////////////////////////////////////////////
    // Uuid
    ///////////////////////////////////////////////////////////////////////////

    public fun Uuid.toHexString(): String

    public fun Uuid.toByteArray(): ByteArray

    ///////////////////////////////////////////////////////////////////////////
    // Regex
    ///////////////////////////////////////////////////////////////////////////

    // Created like in Kotlin: "[a-z]+".toRegex().
    public fun String.toRegex(): Regex

    public fun String.toRegex(option: RegexOption): Regex

    public fun String.toRegex(options: Set<RegexOption>): Regex

    public fun Regex.Companion.fromLiteral(literal: String): Regex

    public fun Regex.Companion.escape(literal: String): String

    public fun Regex.Companion.escapeReplacement(literal: String): String

    public val Regex.pattern: String

    public val Regex.options: Set<RegexOption>

    public fun Regex.matches(input: String): Boolean

    public fun Regex.containsMatchIn(input: String): Boolean

    public fun Regex.matchesAt(input: String, index: Int): Boolean

    // A match stays on the server, programs read it through its members, like value.
    public fun Regex.find(input: String, startIndex: Int = 0): MatchResult?

    public fun Regex.matchEntire(input: String): MatchResult?

    public fun Regex.matchAt(input: String, index: Int): MatchResult?

    public fun Regex.replace(input: String, replacement: String): String

    public fun Regex.replace(input: String, transform: (MatchResult) -> String): String

    public fun Regex.replaceFirst(input: String, replacement: String): String

    public fun Regex.split(input: String, limit: Int = 0): List<String>

    // MatchResult, mirrored like the members of any Kotlin type. Its range and groups are not.
    public val MatchResult.value: String

    public val MatchResult.groupValues: List<String>

    public fun MatchResult.next(): MatchResult?

    // String, with a regex
    public fun String.matches(regex: Regex): Boolean

    public operator fun String.contains(regex: Regex): Boolean

    public fun String.replace(regex: Regex, replacement: String): String

    public fun String.replace(regex: Regex, transform: (MatchResult) -> String): String

    public fun String.replaceFirst(regex: Regex, replacement: String): String

    public fun String.split(regex: Regex, limit: Int = 0): List<String>

    ///////////////////////////////////////////////////////////////////////////
    // Clock, Random and Base64
    ///////////////////////////////////////////////////////////////////////////

    // Clock.System.now()
    public fun Clock.System.now(): Instant

    // Random.Default, like Random.nextInt(until)
    public fun Random.Default.nextInt(): Int

    public fun Random.Default.nextInt(value: Int): Int

    public fun Random.Default.nextInt(from: Int, until: Int): Int

    public fun Random.Default.nextLong(): Long

    public fun Random.Default.nextLong(value: Long): Long

    public fun Random.Default.nextLong(from: Long, until: Long): Long

    public fun Random.Default.nextDouble(): Double

    public fun Random.Default.nextDouble(value: Double): Double

    public fun Random.Default.nextDouble(from: Double, until: Double): Double

    public fun Random.Default.nextBoolean(): Boolean

    public fun Random.Default.nextBytes(value: Int): ByteArray

    // Base64.Default
    public fun Base64.Default.encode(value: ByteArray): String

    public fun Base64.Default.decode(value: String): ByteArray

    ///////////////////////////////////////////////////////////////////////////
    // Properties
    ///////////////////////////////////////////////////////////////////////////

    // Int
    public val Int.absoluteValue: Int

    public val Int.sign: Int

    // Long
    public val Long.absoluteValue: Long

    public val Long.sign: Int

    // Float
    public val Float.absoluteValue: Float

    public val Float.sign: Float

    // Double
    public val Double.absoluteValue: Double

    public val Double.sign: Double

    // String
    public val String.lastIndex: Int

    // Duration
    public val Duration.absoluteValue: Duration

    public val Duration.inWholeNanoseconds: Long

    public val Duration.inWholeMicroseconds: Long

    public val Duration.inWholeMilliseconds: Long

    public val Duration.inWholeSeconds: Long

    public val Duration.inWholeMinutes: Long

    public val Duration.inWholeHours: Long

    public val Duration.inWholeDays: Long

    // Instant
    public val Instant.epochSeconds: Long

    public val Instant.nanosecondsOfSecond: Int

    public val Instant.isDistantPast: Boolean

    public val Instant.isDistantFuture: Boolean

    // Created like in Kotlin: 5.seconds.
    public val Int.nanoseconds: Duration

    public val Int.microseconds: Duration

    public val Int.milliseconds: Duration

    public val Int.seconds: Duration

    public val Int.minutes: Duration

    public val Int.hours: Duration

    public val Int.days: Duration

    public val Long.nanoseconds: Duration

    public val Long.microseconds: Duration

    public val Long.milliseconds: Duration

    public val Long.seconds: Duration

    public val Long.minutes: Duration

    public val Long.hours: Duration

    public val Long.days: Duration

    public val Double.nanoseconds: Duration

    public val Double.microseconds: Duration

    public val Double.milliseconds: Duration

    public val Double.seconds: Duration

    public val Double.minutes: Duration

    public val Double.hours: Duration

    public val Double.days: Duration

    ///////////////////////////////////////////////////////////////////////////
    // Companions
    ///////////////////////////////////////////////////////////////////////////

    public fun Duration.Companion.parse(value: String): Duration

    public fun Duration.Companion.parseIsoString(value: String): Duration

    public fun Instant.Companion.fromEpochSeconds(
        epochSeconds: Long,
        nanosecondAdjustment: Int
    ): Instant

    public fun Instant.Companion.fromEpochMilliseconds(value: Long): Instant

    public fun Instant.Companion.parse(value: String): Instant

    public fun Uuid.Companion.parse(value: String): Uuid

    public fun Uuid.Companion.fromLongs(mostSignificantBits: Long, leastSignificantBits: Long): Uuid

    public fun Uuid.Companion.random(): Uuid

    public fun Uuid.Companion.parseHex(value: String): Uuid

    public fun Uuid.Companion.fromByteArray(value: ByteArray): Uuid

    ///////////////////////////////////////////////////////////////////////////
    // Collections
    ///////////////////////////////////////////////////////////////////////////

    // Like kotlin.collections. A lambda runs in the block, like the lambda of a Kotlin inline
    // function, so it may return from the program.
    @Inline
    public fun <T> Iterable<T>.forEach(action: (T) -> Unit)

    @Inline
    public fun <T> Iterable<T>.forEachIndexed(action: (index: Int, T) -> Unit)

    @Inline
    public fun <T, R> Iterable<T>.map(transform: (T) -> R): List<R>

    @Inline
    public fun <T, R> Iterable<T>.mapIndexed(transform: (index: Int, T) -> R): List<R>

    @Inline
    public fun <T, R : Any> Iterable<T>.mapNotNull(transform: (T) -> R?): List<R>

    @Inline
    public fun <T, R> Iterable<T>.flatMap(transform: (T) -> Iterable<R>): List<R>

    @Inline
    public fun <T> Iterable<T>.filter(predicate: (T) -> Boolean): List<T>

    @Inline
    public fun <T> Iterable<T>.filterNot(predicate: (T) -> Boolean): List<T>

    @Inline
    public fun <T> Iterable<T>.filterIndexed(predicate: (index: Int, T) -> Boolean): List<T>

    @Inline
    public fun <T, R> Iterable<T>.fold(initial: R, operation: (acc: R, T) -> R): R

    // Like Kotlin, an empty one throws UnsupportedOperationException.
    @Inline
    public fun <S, T : S> Iterable<T>.reduce(operation: (acc: S, T) -> S): S

    @Inline
    public fun <S, T : S> Iterable<T>.reduceOrNull(operation: (acc: S, T) -> S): S?

    @Inline
    public fun <T> Iterable<T>.joinToString(
        separator: String = ", ",
        prefix: String = "",
        postfix: String = "",
        limit: Int = -1,
        truncated: String = "...",
        transform: ((T) -> String)? = null
    ): String

    // Like Kotlin, the search stops at the first element that decides.
    @Inline
    public fun <T> Iterable<T>.any(predicate: (T) -> Boolean): Boolean

    @Inline
    public fun <T> Iterable<T>.all(predicate: (T) -> Boolean): Boolean

    @Inline
    public fun <T> Iterable<T>.none(predicate: (T) -> Boolean): Boolean

    @Inline
    public fun <T> Iterable<T>.count(predicate: (T) -> Boolean): Int

    @Inline
    public fun <T> Iterable<T>.find(predicate: (T) -> Boolean): T?

    // Like Kotlin, a missing element throws NoSuchElementException.
    @Inline
    public fun <T> Iterable<T>.first(predicate: (T) -> Boolean): T

    @Inline
    public fun <T> Iterable<T>.firstOrNull(predicate: (T) -> Boolean): T?

    @Inline
    public fun <T> Iterable<T>.last(predicate: (T) -> Boolean): T

    @Inline
    public fun <T> Iterable<T>.lastOrNull(predicate: (T) -> Boolean): T?

    @Inline
    public fun <T> Iterable<T>.indexOfFirst(predicate: (T) -> Boolean): Int

    @Inline
    public fun <T> Iterable<T>.indexOfLast(predicate: (T) -> Boolean): Int

    // The first element whose key is the greatest or the least. Like Kotlin, an empty one
    // throws NoSuchElementException.
    @Inline
    public fun <T, R : Comparable<R>> Iterable<T>.maxBy(selector: (T) -> R): T

    @Inline
    public fun <T, R : Comparable<R>> Iterable<T>.maxByOrNull(selector: (T) -> R): T?

    @Inline
    public fun <T, R : Comparable<R>> Iterable<T>.minBy(selector: (T) -> R): T

    @Inline
    public fun <T, R : Comparable<R>> Iterable<T>.minByOrNull(selector: (T) -> R): T?

    @Inline
    public fun <T, R : Comparable<R>> Iterable<T>.maxOf(selector: (T) -> R): R

    @Inline
    public fun <T, R : Comparable<R>> Iterable<T>.minOf(selector: (T) -> R): R

    // Like Kotlin, bytes and shorts sum to an Int.
    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("sumOfByte")
    @Inline(member = "sumOfByte")
    public fun Iterable<Byte>.sum(): Int

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("sumOfShort")
    @Inline(member = "sumOfShort")
    public fun Iterable<Short>.sum(): Int

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("sumOfInt")
    @Inline(member = "sumOfInt")
    public fun Iterable<Int>.sum(): Int

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("sumOfLong")
    @Inline(member = "sumOfLong")
    public fun Iterable<Long>.sum(): Long

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("sumOfFloat")
    @Inline(member = "sumOfFloat")
    public fun Iterable<Float>.sum(): Float

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("sumOfDouble")
    @Inline(member = "sumOfDouble")
    public fun Iterable<Double>.sum(): Double

    @Inline
    public fun <T, N : Number> Iterable<T>.sumOf(selector: (T) -> N): N

    // NaN for an empty one, like Kotlin.
    @Inline
    public fun <N : Number> Iterable<N>.average(): Double

    // The elements whose key is seen first.
    @Inline
    public fun <T, K> Iterable<T>.distinctBy(selector: (T) -> K): List<T>

    @Inline
    public fun <T> Iterable<T>.takeWhile(predicate: (T) -> Boolean): List<T>

    @Inline
    public fun <T> Iterable<T>.dropWhile(predicate: (T) -> Boolean): List<T>

    // The elements the predicate holds for, then the others.
    @Inline
    public fun <T> Iterable<T>.partition(predicate: (T) -> Boolean): Pair<List<T>, List<T>>

    @Inline
    public fun <T, R, V> Iterable<T>.zip(other: Iterable<R>, transform: (a: T, b: R) -> V): List<V>

    // Lists of the elements of each key, in order of first occurrence.
    @Inline
    public fun <T, K> Iterable<T>.groupBy(keySelector: (T) -> K): Map<K, List<T>>

    // Like Kotlin, a repeated key keeps its first place and takes the last value.
    @Inline
    public fun <T, K, V> Iterable<T>.associate(transform: (T) -> Pair<K, V>): Map<K, V>

    @Inline
    public fun <T, K> Iterable<T>.associateBy(keySelector: (T) -> K): Map<K, T>

    @Inline
    public fun <K, V> Iterable<K>.associateWith(valueSelector: (K) -> V): Map<K, V>

    // A stable sort by the key the selector gives each element, which may not return from the
    // program, like Kotlin's crossinline one.
    @Inline
    public fun <T, R : Comparable<R>> Iterable<T>.sortedBy(@Crossinline selector: (T) -> R): List<T>

    @Inline
    public fun <T, R : Comparable<R>> Iterable<T>.sortedByDescending(
        @Crossinline selector: (T) -> R
    ): List<T>

    @Inline
    public fun <T> Iterable<T>.sortedWith(comparator: Comparator<in T>): List<T>

    // The first greatest or least element by the comparator. Like Kotlin, an empty collection
    // throws NoSuchElementException, or gives null for the OrNull ones.
    @Inline
    public fun <T> Iterable<T>.maxWith(comparator: Comparator<in T>): T

    @Inline
    public fun <T> Iterable<T>.maxWithOrNull(comparator: Comparator<in T>): T?

    @Inline
    public fun <T> Iterable<T>.minWith(comparator: Comparator<in T>): T

    @Inline
    public fun <T> Iterable<T>.minWithOrNull(comparator: Comparator<in T>): T?

    ///////////////////////////////////////////////////////////////////////////
    // Comparators
    ///////////////////////////////////////////////////////////////////////////

    // Like kotlin.comparisons. The first key decides, the next ones break its ties, and a null
    // key comes first. A selector cannot return from the program.
    @Inline
    public fun <T> compareBy(@Crossinline selector: (T) -> Comparable<*>?): Comparator<T>

    @Inline
    public fun <T> compareBy(vararg selectors: (T) -> Comparable<*>?): Comparator<T>

    @Inline
    public fun <T> compareByDescending(@Crossinline selector: (T) -> Comparable<*>?): Comparator<T>

    @Inline
    public fun <T> Comparator<T>.thenBy(@Crossinline selector: (T) -> Comparable<*>?): Comparator<T>

    @Inline
    public fun <T> Comparator<T>.thenByDescending(
        @Crossinline selector: (T) -> Comparable<*>?
    ): Comparator<T>

    @Inline
    public infix fun <T> Comparator<T>.then(comparator: Comparator<in T>): Comparator<T>

    @Inline
    public infix fun <T> Comparator<T>.thenDescending(comparator: Comparator<in T>): Comparator<T>

    @Inline
    public fun <T> Comparator<T>.reversed(): Comparator<T>

    @Inline
    public fun <T : Comparable<T>> naturalOrder(): Comparator<T>

    @Inline
    public fun <T : Comparable<T>> reverseOrder(): Comparator<T>

    // A comparator with its own comparison, like Kotlin's Comparator { a, b -> }, negative when the
    // first value comes first. Sorting with one compares the elements in the program.
    @Inline
    public fun <T> Comparator(@Crossinline comparison: (a: T, b: T) -> Int): Comparator<T>

    // Like Kotlin, a null value comes first.
    @Inline
    public fun <T : Comparable<*>> compareValues(a: T?, b: T?): Int

    ///////////////////////////////////////////////////////////////////////////
    // Collections, continued
    ///////////////////////////////////////////////////////////////////////////

    // Like Kotlin, each result goes into the destination when its element is reached, and the
    // destination is given back.
    @IgnorableReturnValue
    @Inline
    public fun <T, C : MutableCollection<in T>> Iterable<T>.filterTo(
        destination: C,
        predicate: (T) -> Boolean
    ): C

    @IgnorableReturnValue
    @Inline
    public fun <T, C : MutableCollection<in T>> Iterable<T>.filterNotTo(
        destination: C,
        predicate: (T) -> Boolean
    ): C

    @IgnorableReturnValue
    @Inline
    public fun <T, C : MutableCollection<in T>> Iterable<T>.filterIndexedTo(
        destination: C,
        predicate: (index: Int, T) -> Boolean
    ): C

    @IgnorableReturnValue
    @Inline
    public fun <T, R, C : MutableCollection<in R>> Iterable<T>.mapTo(
        destination: C,
        transform: (T) -> R
    ): C

    @IgnorableReturnValue
    @Inline
    public fun <T, R, C : MutableCollection<in R>> Iterable<T>.mapIndexedTo(
        destination: C,
        transform: (index: Int, T) -> R
    ): C

    @IgnorableReturnValue
    @Inline
    public fun <T, R : Any, C : MutableCollection<in R>> Iterable<T>.mapNotNullTo(
        destination: C,
        transform: (T) -> R?
    ): C

    @IgnorableReturnValue
    @Inline
    public fun <T, R, C : MutableCollection<in R>> Iterable<T>.flatMapTo(
        destination: C,
        transform: (T) -> Iterable<R>
    ): C

    @IgnorableReturnValue
    @Inline
    public fun <T, K, V, M : MutableMap<in K, in V>> Iterable<T>.associateTo(
        destination: M,
        transform: (T) -> Pair<K, V>
    ): M

    @IgnorableReturnValue
    @Inline
    public fun <T, K, M : MutableMap<in K, in T>> Iterable<T>.associateByTo(
        destination: M,
        keySelector: (T) -> K
    ): M

    @IgnorableReturnValue
    @Inline
    public fun <K, V, M : MutableMap<in K, in V>> Iterable<K>.associateWithTo(
        destination: M,
        valueSelector: (K) -> V
    ): M

    @IgnorableReturnValue
    @Inline
    public fun <T, C : MutableCollection<in T>> Iterable<T>.toCollection(destination: C): C

    @Inline
    public fun <T> Iterable<T>.findLast(predicate: (T) -> Boolean): T?

    @Inline
    public fun <T, R : Comparable<R>> Iterable<T>.maxOfOrNull(selector: (T) -> R): R?

    @Inline
    public fun <T, R : Comparable<R>> Iterable<T>.minOfOrNull(selector: (T) -> R): R?

    @Inline
    public fun <T, R> Iterable<T>.foldIndexed(
        initial: R,
        operation: (index: Int, acc: R, T) -> R
    ): R

    // Like Kotlin, an empty collection throws UnsupportedOperationException.
    @Inline
    public fun <S, T : S> Iterable<T>.reduceIndexed(operation: (index: Int, acc: S, T) -> S): S

    @Inline
    public fun <S, T : S> Iterable<T>.reduceIndexedOrNull(
        operation: (index: Int, acc: S, T) -> S
    ): S?

    // Like Kotlin, from the last element to the first. An empty list throws
    // UnsupportedOperationException, or gives null for the OrNull one.
    @Inline
    public fun <S, T : S> List<T>.reduceRight(operation: (T, acc: S) -> S): S

    @Inline
    public fun <S, T : S> List<T>.reduceRightOrNull(operation: (T, acc: S) -> S): S?

    // Lists of the elements of each key, put into the destination, which is given back.
    @IgnorableReturnValue
    @Inline
    public fun <T, K, M : MutableMap<K, MutableList<T>>> Iterable<T>.groupByTo(
        destination: M,
        keySelector: (T) -> K
    ): M

    @Inline
    public fun <T, R> Iterable<T>.runningFold(initial: R, operation: (acc: R, T) -> R): List<R>

    @IgnorableReturnValue
    @Inline
    public fun <T, C : Iterable<T>> C.onEach(action: (T) -> Unit): C

    // Like Kotlin, its transform is not inline, so it may not return from the program.
    @Inline
    public fun <T, R> Iterable<T>.windowed(
        size: Int,
        step: Int = 1,
        partialWindows: Boolean = false,
        @Crossinline transform: (List<T>) -> R
    ): List<R>

    @IgnorableReturnValue
    @Inline
    public fun <T> MutableIterable<T>.removeAll(predicate: (T) -> Boolean): Boolean

    @IgnorableReturnValue
    @Inline
    public fun <T> MutableIterable<T>.retainAll(predicate: (T) -> Boolean): Boolean

    @Inline
    public fun <T> Collection<T>.isNotEmpty(): Boolean

    // Like Kotlin's any(), none() and count() without a predicate.
    @Inline
    public fun <T> Iterable<T>.any(): Boolean

    @Inline
    public fun <T> Iterable<T>.none(): Boolean

    @Inline
    public fun <T> Iterable<T>.count(): Int

    // Like Kotlin, an empty collection throws NoSuchElementException.
    @Inline
    public fun <T> Iterable<T>.first(): T

    @Inline
    public fun <T> Iterable<T>.last(): T

    @Inline
    public fun <T> Iterable<T>.firstOrNull(): T?

    @Inline
    public fun <T> Iterable<T>.lastOrNull(): T?

    @Inline
    public fun <T> Iterable<T>.random(): T

    // The first greatest or least element. Like Kotlin, an empty collection throws
    // NoSuchElementException, or gives null for the OrNull ones.
    @Inline
    public fun <T : Comparable<T>> Iterable<T>.max(): T

    @Inline
    public fun <T : Comparable<T>> Iterable<T>.min(): T

    @Inline
    public fun <T : Comparable<T>> Iterable<T>.maxOrNull(): T?

    @Inline
    public fun <T : Comparable<T>> Iterable<T>.minOrNull(): T?

    // A copy, which later changes of a mutable collection do not reach.
    @Inline
    public fun <T> Iterable<T>.toList(): List<T>

    // The distinct elements, in order of first occurrence.
    @Inline
    public fun <T> Iterable<T>.toSet(): Set<T>

    // The same elements, read as a flow, for a function taking one.
    @Inline
    public fun <T> Iterable<T>.asFlow(): Flow<T>

    @Inline
    public fun <T> Iterable<T>.distinct(): List<T>

    @Inline
    public infix fun <T> Iterable<T>.intersect(other: Iterable<T>): Set<T>

    @Inline
    public infix fun <T> Iterable<T>.union(other: Iterable<T>): Set<T>

    @Inline
    public infix fun <T> Iterable<T>.subtract(other: Iterable<T>): Set<T>

    // Pairs of the elements at the same index, as long as the shorter collection.
    @Inline
    public infix fun <T, R> Iterable<T>.zip(other: Iterable<R>): List<Pair<T, R>>

    // Lists of the size, the last one maybe shorter.
    @Inline
    public fun <T> Iterable<T>.chunked(size: Int): List<List<T>>

    @Inline
    public fun <T> Iterable<T>.windowed(
        size: Int,
        step: Int = 1,
        partialWindows: Boolean = false
    ): List<List<T>>

    @Inline
    public fun <T> Iterable<T>.take(n: Int): List<T>

    @Inline
    public fun <T> Iterable<T>.drop(n: Int): List<T>

    @Inline
    public fun <T> Iterable<T>.shuffled(): List<T>

    @Inline
    public fun <T> Iterable<T>.reversed(): List<T>

    // A new list in natural order. Sorting by a lambda runs in a block.
    @Inline
    public fun <T : Comparable<T>> Iterable<T>.sorted(): List<T>

    @Inline
    public fun <T : Comparable<T>> Iterable<T>.sortedDescending(): List<T>

    // Like Kotlin's toMap. A repeated key keeps its first place and its last value.
    @Inline
    public fun <K, V> Iterable<Pair<K, V>>.toMap(): Map<K, V>

    @Inline
    public fun <T> List<T>.getOrNull(index: Int): T?

    @Inline
    public fun <T> List<T>.takeLast(n: Int): List<T>

    @Inline
    public fun <T> List<T>.dropLast(n: Int): List<T>

    ///////////////////////////////////////////////////////////////////////////
    // Arrays
    ///////////////////////////////////////////////////////////////////////////

    // Like the collections.
    @Inline
    public fun <T> Array<T>.forEach(action: (T) -> Unit)

    @Inline
    public fun <T> Array<T>.forEachIndexed(action: (index: Int, T) -> Unit)

    @Inline
    public fun <T, R> Array<T>.map(transform: (T) -> R): List<R>

    @Inline
    public fun <T, R> Array<T>.mapIndexed(transform: (index: Int, T) -> R): List<R>

    @Inline
    public fun <T, R : Any> Array<T>.mapNotNull(transform: (T) -> R?): List<R>

    @Inline
    public fun <T, R> Array<T>.flatMap(transform: (T) -> Iterable<R>): List<R>

    @Inline
    public fun <T> Array<T>.filter(predicate: (T) -> Boolean): List<T>

    @Inline
    public fun <T> Array<T>.filterNot(predicate: (T) -> Boolean): List<T>

    @Inline
    public fun <T> Array<T>.filterIndexed(predicate: (index: Int, T) -> Boolean): List<T>

    @Inline
    public fun <T, R> Array<T>.fold(initial: R, operation: (acc: R, T) -> R): R

    // Like Kotlin, an empty one throws UnsupportedOperationException.
    @Inline
    public fun <S, T : S> Array<T>.reduce(operation: (acc: S, T) -> S): S

    @Inline
    public fun <S, T : S> Array<T>.reduceOrNull(operation: (acc: S, T) -> S): S?

    @Inline
    public fun <T> Array<T>.joinToString(
        separator: String = ", ",
        prefix: String = "",
        postfix: String = "",
        limit: Int = -1,
        truncated: String = "...",
        transform: ((T) -> String)? = null
    ): String

    // Like Kotlin, the search stops at the first element that decides.
    @Inline
    public fun <T> Array<T>.any(predicate: (T) -> Boolean): Boolean

    @Inline
    public fun <T> Array<T>.all(predicate: (T) -> Boolean): Boolean

    @Inline
    public fun <T> Array<T>.none(predicate: (T) -> Boolean): Boolean

    @Inline
    public fun <T> Array<T>.count(predicate: (T) -> Boolean): Int

    @Inline
    public fun <T> Array<T>.find(predicate: (T) -> Boolean): T?

    // Like Kotlin, a missing element throws NoSuchElementException.
    @Inline
    public fun <T> Array<T>.first(predicate: (T) -> Boolean): T

    @Inline
    public fun <T> Array<T>.firstOrNull(predicate: (T) -> Boolean): T?

    @Inline
    public fun <T> Array<T>.last(predicate: (T) -> Boolean): T

    @Inline
    public fun <T> Array<T>.lastOrNull(predicate: (T) -> Boolean): T?

    @Inline
    public fun <T> Array<T>.indexOfFirst(predicate: (T) -> Boolean): Int

    @Inline
    public fun <T> Array<T>.indexOfLast(predicate: (T) -> Boolean): Int

    // The first element whose key is the greatest or the least. Like Kotlin, an empty one
    // throws NoSuchElementException.
    @Inline
    public fun <T, R : Comparable<R>> Array<T>.maxBy(selector: (T) -> R): T

    @Inline
    public fun <T, R : Comparable<R>> Array<T>.maxByOrNull(selector: (T) -> R): T?

    @Inline
    public fun <T, R : Comparable<R>> Array<T>.minBy(selector: (T) -> R): T

    @Inline
    public fun <T, R : Comparable<R>> Array<T>.minByOrNull(selector: (T) -> R): T?

    @Inline
    public fun <T, R : Comparable<R>> Array<T>.maxOf(selector: (T) -> R): R

    @Inline
    public fun <T, R : Comparable<R>> Array<T>.minOf(selector: (T) -> R): R

    // Like Kotlin, bytes and shorts sum to an Int.
    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("sumOfByte")
    @Inline(member = "sumOfByte")
    public fun Array<Byte>.sum(): Int

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("sumOfShort")
    @Inline(member = "sumOfShort")
    public fun Array<Short>.sum(): Int

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("sumOfInt")
    @Inline(member = "sumOfInt")
    public fun Array<Int>.sum(): Int

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("sumOfLong")
    @Inline(member = "sumOfLong")
    public fun Array<Long>.sum(): Long

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("sumOfFloat")
    @Inline(member = "sumOfFloat")
    public fun Array<Float>.sum(): Float

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("sumOfDouble")
    @Inline(member = "sumOfDouble")
    public fun Array<Double>.sum(): Double

    @Inline
    public fun <T, N : Number> Array<T>.sumOf(selector: (T) -> N): N

    // NaN for an empty one, like Kotlin.
    @Inline
    public fun <N : Number> Array<N>.average(): Double

    // The elements whose key is seen first.
    @Inline
    public fun <T, K> Array<T>.distinctBy(selector: (T) -> K): List<T>

    @Inline
    public fun <T> Array<T>.takeWhile(predicate: (T) -> Boolean): List<T>

    @Inline
    public fun <T> Array<T>.dropWhile(predicate: (T) -> Boolean): List<T>

    // The elements the predicate holds for, then the others.
    @Inline
    public fun <T> Array<T>.partition(predicate: (T) -> Boolean): Pair<List<T>, List<T>>

    @Inline
    public fun <T, R, V> Array<T>.zip(other: Iterable<R>, transform: (a: T, b: R) -> V): List<V>

    // Lists of the elements of each key, in order of first occurrence.
    @Inline
    public fun <T, K> Array<T>.groupBy(keySelector: (T) -> K): Map<K, List<T>>

    // Like Kotlin, a repeated key keeps its first place and takes the last value.
    @Inline
    public fun <T, K, V> Array<T>.associate(transform: (T) -> Pair<K, V>): Map<K, V>

    @Inline
    public fun <T, K> Array<T>.associateBy(keySelector: (T) -> K): Map<K, T>

    @Inline
    public fun <K, V> Array<K>.associateWith(valueSelector: (K) -> V): Map<K, V>

    // A stable sort by the key the selector gives each element, which may not return from the
    // program, like Kotlin's crossinline one.
    @Inline
    public fun <T, R : Comparable<R>> Array<T>.sortedBy(
        @Crossinline selector: (T) -> R
    ): List<T>

    @Inline
    public fun <T, R : Comparable<R>> Array<T>.sortedByDescending(
        @Crossinline selector: (T) -> R
    ): List<T>

    @Inline
    public fun <T> Array<T>.sortedWith(comparator: Comparator<in T>): List<T>

    @Inline
    public fun <T> Array<T>.maxWith(comparator: Comparator<in T>): T

    @Inline
    public fun <T> Array<T>.maxWithOrNull(comparator: Comparator<in T>): T?

    @Inline
    public fun <T> Array<T>.minWith(comparator: Comparator<in T>): T

    @Inline
    public fun <T> Array<T>.minWithOrNull(comparator: Comparator<in T>): T?

    // Like Kotlin, each result goes into the destination when its element is reached, and the
    // destination is given back.
    @IgnorableReturnValue
    @Inline
    public fun <T, C : MutableCollection<in T>> Array<T>.filterTo(
        destination: C,
        predicate: (T) -> Boolean
    ): C

    @IgnorableReturnValue
    @Inline
    public fun <T, C : MutableCollection<in T>> Array<T>.filterNotTo(
        destination: C,
        predicate: (T) -> Boolean
    ): C

    @IgnorableReturnValue
    @Inline
    public fun <T, C : MutableCollection<in T>> Array<T>.filterIndexedTo(
        destination: C,
        predicate: (index: Int, T) -> Boolean
    ): C

    @IgnorableReturnValue
    @Inline
    public fun <T, R, C : MutableCollection<in R>> Array<T>.mapTo(
        destination: C,
        transform: (T) -> R
    ): C

    @IgnorableReturnValue
    @Inline
    public fun <T, R, C : MutableCollection<in R>> Array<T>.mapIndexedTo(
        destination: C,
        transform: (index: Int, T) -> R
    ): C

    @IgnorableReturnValue
    @Inline
    public fun <T, R : Any, C : MutableCollection<in R>> Array<T>.mapNotNullTo(
        destination: C,
        transform: (T) -> R?
    ): C

    @IgnorableReturnValue
    @Inline
    public fun <T, R, C : MutableCollection<in R>> Array<T>.flatMapTo(
        destination: C,
        transform: (T) -> Iterable<R>
    ): C

    @IgnorableReturnValue
    @Inline
    public fun <T, K, V, M : MutableMap<in K, in V>> Array<T>.associateTo(
        destination: M,
        transform: (T) -> Pair<K, V>
    ): M

    @IgnorableReturnValue
    @Inline
    public fun <T, K, M : MutableMap<in K, in T>> Array<T>.associateByTo(
        destination: M,
        keySelector: (T) -> K
    ): M

    @IgnorableReturnValue
    @Inline
    public fun <K, V, M : MutableMap<in K, in V>> Array<K>.associateWithTo(
        destination: M,
        valueSelector: (K) -> V
    ): M

    @IgnorableReturnValue
    @Inline
    public fun <T, C : MutableCollection<in T>> Array<T>.toCollection(destination: C): C

    @Inline
    public fun <T> Array<T>.isEmpty(): Boolean

    @Inline
    public fun <T> Array<T>.isNotEmpty(): Boolean

    @Inline
    public fun <T> Array<T>.any(): Boolean

    @Inline
    public fun <T> Array<T>.none(): Boolean

    @Inline
    public fun <T> Array<T>.count(): Int

    @Inline
    public fun <T> Array<T>.getOrNull(index: Int): T?

    // Like Kotlin, an empty array throws NoSuchElementException.
    @Inline
    public fun <T> Array<T>.first(): T

    @Inline
    public fun <T> Array<T>.last(): T

    @Inline
    public fun <T> Array<T>.firstOrNull(): T?

    @Inline
    public fun <T> Array<T>.lastOrNull(): T?

    @Inline
    public fun <T> Array<T>.random(): T

    // Elements are equal when every field is, like models.
    @Inline
    public infix operator fun <T> Array<T>.contains(element: T): Boolean

    @Inline
    public fun <T> Array<T>.indexOf(element: T): Int

    @Inline
    public fun <T> Array<T>.lastIndexOf(element: T): Int

    @Inline
    public fun <T : Comparable<T>> Array<T>.max(): T

    @Inline
    public fun <T : Comparable<T>> Array<T>.min(): T

    @Inline
    public fun <T : Comparable<T>> Array<T>.maxOrNull(): T?

    @Inline
    public fun <T : Comparable<T>> Array<T>.minOrNull(): T?

    @Inline
    public fun <T> Array<T>.toList(): List<T>

    // The elements as a list, which later writes of the array reach, like Kotlin's asList.
    @Inline
    public fun <T> Array<T>.asList(): List<T>

    @Inline
    public fun <T> Array<T>.toSet(): Set<T>

    // The elements as a flow, read as they are when collected.
    @Inline
    public fun <T> Array<T>.asFlow(): Flow<T>

    @Inline
    public fun <T> Array<T>.distinct(): List<T>

    @Inline
    public infix fun <T> Array<T>.intersect(other: Iterable<T>): Set<T>

    @Inline
    public infix fun <T> Array<T>.union(other: Iterable<T>): Set<T>

    @Inline
    public infix fun <T> Array<T>.subtract(other: Iterable<T>): Set<T>

    @Inline
    public infix fun <T, R> Array<T>.zip(other: Iterable<R>): List<Pair<T, R>>

    @Inline
    public fun <T> Array<T>.chunked(size: Int): List<List<T>>

    @Inline
    public fun <T> Array<T>.windowed(
        size: Int,
        step: Int = 1,
        partialWindows: Boolean = false
    ): List<List<T>>

    @Inline
    public fun <T> Array<T>.take(n: Int): List<T>

    @Inline
    public fun <T> Array<T>.takeLast(n: Int): List<T>

    @Inline
    public fun <T> Array<T>.drop(n: Int): List<T>

    @Inline
    public fun <T> Array<T>.dropLast(n: Int): List<T>

    @Inline
    public fun <T> Array<T>.shuffled(): List<T>

    @Inline
    public fun <T> Array<T>.reversed(): List<T>

    @Inline
    public fun <T : Comparable<T>> Array<T>.sorted(): List<T>

    @Inline
    public fun <T : Comparable<T>> Array<T>.sortedDescending(): List<T>

    // Like Kotlin's contentToString: [a, b].
    @Inline
    public fun <T> Array<T>.contentToString(): String

    @Inline
    public infix fun <T> Array<T>.contentEquals(other: Array<T>): Boolean

    @Inline
    public fun ByteArray.isEmpty(): Boolean

    @Inline
    public fun ByteArray.isNotEmpty(): Boolean

    @Inline
    public fun ByteArray.toList(): List<Byte>

    ///////////////////////////////////////////////////////////////////////////
    // Maps
    ///////////////////////////////////////////////////////////////////////////

    // Like kotlin.collections.
    @Inline
    public fun <K, V> Map<K, V>.forEach(action: (Map.Entry<K, V>) -> Unit)

    // A list of what the transform gives for each entry.
    @Inline
    public fun <K, V, R> Map<K, V>.map(transform: (Map.Entry<K, V>) -> R): List<R>

    @Inline
    public fun <K, V, R : Any> Map<K, V>.mapNotNull(
        transform: (Map.Entry<K, V>) -> R?
    ): List<R>

    @Inline
    public fun <K, V, R> Map<K, V>.flatMap(transform: (Map.Entry<K, V>) -> Iterable<R>): List<R>

    @IgnorableReturnValue
    @Inline
    public fun <K, V, R, C : MutableCollection<in R>> Map<K, V>.flatMapTo(
        destination: C,
        transform: (Map.Entry<K, V>) -> Iterable<R>
    ): C

    // A new map, with the same keys and the values the transform gives.
    @Inline
    public fun <K, V, R> Map<K, V>.mapValues(transform: (Map.Entry<K, V>) -> R): Map<K, R>

    // A new map, with the keys the transform gives. A repeated key takes the last value.
    @Inline
    public fun <K, V, R> Map<K, V>.mapKeys(transform: (Map.Entry<K, V>) -> R): Map<R, V>

    // New maps of the entries the predicate holds for, or does not.
    @Inline
    public fun <K, V> Map<K, V>.filter(predicate: (Map.Entry<K, V>) -> Boolean): Map<K, V>

    @Inline
    public fun <K, V> Map<K, V>.filterNot(
        predicate: (Map.Entry<K, V>) -> Boolean
    ): Map<K, V>

    @Inline
    public fun <K, V> Map<K, V>.filterKeys(predicate: (K) -> Boolean): Map<K, V>

    @Inline
    public fun <K, V> Map<K, V>.filterValues(predicate: (V) -> Boolean): Map<K, V>

    // Like Kotlin, the search stops at the first entry that decides.
    @Inline
    public fun <K, V> Map<K, V>.any(predicate: (Map.Entry<K, V>) -> Boolean): Boolean

    @Inline
    public fun <K, V> Map<K, V>.all(predicate: (Map.Entry<K, V>) -> Boolean): Boolean

    @Inline
    public fun <K, V> Map<K, V>.none(predicate: (Map.Entry<K, V>) -> Boolean): Boolean

    @Inline
    public fun <K, V> Map<K, V>.count(predicate: (Map.Entry<K, V>) -> Boolean): Int

    // The first entry whose key is the greatest or the least.
    @Inline
    public fun <K, V, R : Comparable<R>> Map<K, V>.maxBy(
        selector: (Map.Entry<K, V>) -> R
    ): Map.Entry<K, V>

    @Inline
    public fun <K, V, R : Comparable<R>> Map<K, V>.maxByOrNull(
        selector: (Map.Entry<K, V>) -> R
    ): Map.Entry<K, V>?

    @Inline
    public fun <K, V, R : Comparable<R>> Map<K, V>.minBy(
        selector: (Map.Entry<K, V>) -> R
    ): Map.Entry<K, V>

    @Inline
    public fun <K, V, R : Comparable<R>> Map<K, V>.minByOrNull(
        selector: (Map.Entry<K, V>) -> R
    ): Map.Entry<K, V>?

    // The value of the key, or the one the lambda gives when the map has no such key.
    @Inline
    public fun <K, V> Map<K, V>.getOrElse(key: K, defaultValue: () -> V): V

    // The value of the key, or the one the lambda gives, put for the key first.
    @Inline
    public fun <K, V> MutableMap<K, V>.getOrPut(key: K, defaultValue: () -> V): V

    // Like Kotlin, a missing key throws NoSuchElementException.
    @Inline
    public fun <K, V> Map<K, V>.getValue(key: K): V

    // Like Kotlin, each result goes into the destination when its entry is reached, and the
    // destination is given back.
    @IgnorableReturnValue
    @Inline
    public fun <K, V, M : MutableMap<in K, in V>> Map<K, V>.filterTo(
        destination: M,
        predicate: (Map.Entry<K, V>) -> Boolean
    ): M

    @IgnorableReturnValue
    @Inline
    public fun <K, V, M : MutableMap<in K, in V>> Map<K, V>.filterNotTo(
        destination: M,
        predicate: (Map.Entry<K, V>) -> Boolean
    ): M

    @IgnorableReturnValue
    @Inline
    public fun <K, V, R, C : MutableCollection<in R>> Map<K, V>.mapTo(
        destination: C,
        transform: (Map.Entry<K, V>) -> R
    ): C

    @IgnorableReturnValue
    @Inline
    public fun <K, V, R : Any, C : MutableCollection<in R>> Map<K, V>.mapNotNullTo(
        destination: C,
        transform: (Map.Entry<K, V>) -> R?
    ): C

    @IgnorableReturnValue
    @Inline
    public fun <K, V, R, M : MutableMap<in R, in V>> Map<K, V>.mapKeysTo(
        destination: M,
        transform: (Map.Entry<K, V>) -> R
    ): M

    @IgnorableReturnValue
    @Inline
    public fun <K, V, R, M : MutableMap<in K, in R>> Map<K, V>.mapValuesTo(
        destination: M,
        transform: (Map.Entry<K, V>) -> R
    ): M

    @Inline
    public fun <K, V> Map<K, V>.isNotEmpty(): Boolean

    @Inline
    public fun <K, V> Map<K, V>.toList(): List<Pair<K, V>>

    ///////////////////////////////////////////////////////////////////////////
    // Text
    ///////////////////////////////////////////////////////////////////////////

    // Like kotlin.text. A limit of 0 splits at every delimiter.
    @Inline
    public fun String.isEmpty(): Boolean

    @Inline
    public fun String.isNotEmpty(): Boolean

    @Inline
    public fun String.contains(other: String, ignoreCase: Boolean = false): Boolean

    @Inline
    public fun String.startsWith(prefix: String, ignoreCase: Boolean = false): Boolean

    @Inline
    public fun String.endsWith(suffix: String, ignoreCase: Boolean = false): Boolean

    // At each position, the first delimiter that matches splits the string, like Kotlin's.
    @Inline
    public fun String.split(
        vararg delimiters: String,
        ignoreCase: Boolean = false,
        limit: Int = 0
    ): List<String>

    @Inline(member = "splitByChars")
    public fun String.split(
        vararg delimiters: Char,
        ignoreCase: Boolean = false,
        limit: Int = 0
    ): List<String>

    @Inline
    public fun String.lines(): List<String>

    @Inline
    public fun String.toList(): List<Char>

    ///////////////////////////////////////////////////////////////////////////
    // Preconditions
    ///////////////////////////////////////////////////////////////////////////

    // They throw with the messages of Kotlin.
    @Inline
    public fun require(value: Boolean)

    @Inline
    public fun require(value: Boolean, lazyMessage: () -> String)

    @Inline
    public fun check(value: Boolean)

    @Inline
    public fun check(value: Boolean, lazyMessage: () -> String)

    @Inline
    public fun <T> requireNotNull(value: T?): T

    @Inline
    public fun <T> requireNotNull(value: T?, lazyMessage: () -> String): T

    @Inline
    public fun <T> checkNotNull(value: T?): T

    @Inline
    public fun <T> checkNotNull(value: T?, lazyMessage: () -> String): T

    ///////////////////////////////////////////////////////////////////////////
    // Loops
    ///////////////////////////////////////////////////////////////////////////

    @Inline
    public fun repeat(value: Int, action: (Int) -> Unit)

    ///////////////////////////////////////////////////////////////////////////
    // Text, continued
    ///////////////////////////////////////////////////////////////////////////

    @Inline
    public fun String.any(predicate: (Char) -> Boolean): Boolean

    @Inline
    public fun String.all(predicate: (Char) -> Boolean): Boolean

    @Inline
    public fun String.none(predicate: (Char) -> Boolean): Boolean

    @Inline
    public fun String.count(predicate: (Char) -> Boolean): Int

    @Inline
    public fun String.indexOfFirst(predicate: (Char) -> Boolean): Int

    @Inline
    public fun String.indexOfLast(predicate: (Char) -> Boolean): Int

    @Inline
    public fun String.filter(predicate: (Char) -> Boolean): String

    @Inline
    public fun String.filterNot(predicate: (Char) -> Boolean): String

    @Inline
    public fun String.takeWhile(predicate: (Char) -> Boolean): String

    @Inline
    public fun String.dropWhile(predicate: (Char) -> Boolean): String

    @Inline
    public fun String.forEach(action: (Char) -> Unit)

    @Inline
    public fun String.forEachIndexed(action: (Int, Char) -> Unit)
}