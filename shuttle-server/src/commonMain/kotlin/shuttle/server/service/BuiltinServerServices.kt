package shuttle.server.service

import shuttle.annotation.ServerService
import shuttle.model.NullableCharModel
import shuttle.model.NullableDoubleModel
import shuttle.model.NullableIntModel
import shuttle.model.NullableLongModel
import shuttle.model.ThrowableModel
import shuttle.service.ByteArrayService
import shuttle.service.CharService
import shuttle.service.CoreService
import shuttle.service.DoubleService
import shuttle.service.FloatService
import shuttle.service.IntService
import shuttle.service.LongService
import shuttle.service.StringService
import kotlin.math.absoluteValue
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.math.sign
import kotlin.math.withSign
import kotlin.text.CharacterCodingException

// The fault fallback of every session.
internal val BuiltinCoreService = CoreServerService.create(CoreServerService())

// Every builtin server service is injected into every environment.
internal val BuiltinServerServices = listOf(
    BuiltinCoreService,
    IntServerService.create(IntServerService()),
    LongServerService.create(LongServerService()),
    FloatServerService.create(FloatServerService()),
    DoubleServerService.create(DoubleServerService()),
    CharServerService.create(CharServerService()),
    StringServerService.create(StringServerService()),
    ByteArrayServerService.create(ByteArrayServerService())
)

///////////////////////////////////////////////////////////////////////////
// Core
///////////////////////////////////////////////////////////////////////////

@ServerService(CoreService::class)
internal class CoreServerService : CoreServerServiceFunctions {

    override fun throwable(throwable: Throwable): ThrowableModel? =
        throwable.model<Throwable>()

    override fun error(throwable: Throwable): ThrowableModel? =
        throwable.model<Error>()

    override fun assertionError(throwable: Throwable): ThrowableModel? =
        throwable.model<AssertionError>()

    override fun notImplementedError(throwable: Throwable): ThrowableModel? =
        throwable.model<NotImplementedError>()

    override fun exception(throwable: Throwable): ThrowableModel? =
        throwable.model<Exception>()

    override fun runtimeException(throwable: Throwable): ThrowableModel? =
        throwable.model<RuntimeException>()

    override fun arithmeticException(throwable: Throwable): ThrowableModel? =
        throwable.model<ArithmeticException>()

    override fun classCastException(throwable: Throwable): ThrowableModel? =
        throwable.model<ClassCastException>()

    override fun concurrentModificationException(throwable: Throwable): ThrowableModel? =
        throwable.model<ConcurrentModificationException>()

    override fun illegalArgumentException(throwable: Throwable): ThrowableModel? =
        throwable.model<IllegalArgumentException>()

    override fun numberFormatException(throwable: Throwable): ThrowableModel? =
        throwable.model<NumberFormatException>()

    override fun illegalStateException(throwable: Throwable): ThrowableModel? =
        throwable.model<IllegalStateException>()

    override fun indexOutOfBoundsException(throwable: Throwable): ThrowableModel? =
        throwable.model<IndexOutOfBoundsException>()

    override fun noSuchElementException(throwable: Throwable): ThrowableModel? =
        throwable.model<NoSuchElementException>()

    override fun nullPointerException(throwable: Throwable): ThrowableModel? =
        throwable.model<NullPointerException>()

    override fun unsupportedOperationException(throwable: Throwable): ThrowableModel? =
        throwable.model<UnsupportedOperationException>()

    override fun characterCodingException(throwable: Throwable): ThrowableModel? =
        throwable.model<CharacterCodingException>()

    private inline fun <reified T : Throwable> Throwable.model(): ThrowableModel? =
        if (this is T) ThrowableModel(message) else null
}

///////////////////////////////////////////////////////////////////////////
// Int
///////////////////////////////////////////////////////////////////////////

@ServerService(IntService::class)
internal class IntServerService : IntServerServiceFunctions {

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
}

///////////////////////////////////////////////////////////////////////////
// Long
///////////////////////////////////////////////////////////////////////////

@ServerService(LongService::class)
internal class LongServerService : LongServerServiceFunctions {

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
}

///////////////////////////////////////////////////////////////////////////
// Float
///////////////////////////////////////////////////////////////////////////

@ServerService(FloatService::class)
internal class FloatServerService : FloatServerServiceFunctions {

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
}

///////////////////////////////////////////////////////////////////////////
// Double
///////////////////////////////////////////////////////////////////////////

@ServerService(DoubleService::class)
internal class DoubleServerService : DoubleServerServiceFunctions {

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
}

///////////////////////////////////////////////////////////////////////////
// Char
///////////////////////////////////////////////////////////////////////////

@ServerService(CharService::class)
internal class CharServerService : CharServerServiceFunctions {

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
}

///////////////////////////////////////////////////////////////////////////
// String
///////////////////////////////////////////////////////////////////////////

@ServerService(StringService::class)
internal class StringServerService : StringServerServiceFunctions {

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
}

///////////////////////////////////////////////////////////////////////////
// ByteArray
///////////////////////////////////////////////////////////////////////////

@ServerService(ByteArrayService::class)
internal class ByteArrayServerService : ByteArrayServerServiceFunctions {

    override fun copyOfRange(value: ByteArray, fromIndex: Int, toIndex: Int): ByteArray =
        value.copyOfRange(fromIndex, toIndex)

    override fun contentEquals(value: ByteArray, other: ByteArray): Boolean =
        value.contentEquals(other)

    override fun plus(value: ByteArray, other: ByteArray): ByteArray = value + other

    override fun decodeToString(value: ByteArray): String = value.decodeToString()
}
