package remex.transport.worker

/**
 * The first [size] units as a JS string.
 */
internal expect fun textOf(units: CharArray, size: Int): JsAny

/**
 * The string as the value that rides beside the text of its message, or `null` where it costs
 * less inside the text.
 */
internal expect fun String.beside(): JsAny?

/**
 * The bytes as the value that rides beside the text of their message, or `null` where they cost
 * less inside the text.
 */
internal expect fun ByteArray.beside(): JsAny?

/**
 * The bytes of an Int8Array that rode beside the text of its message.
 */
internal expect fun JsAny.toByteArray(): ByteArray

/**
 * The high half of the bits of the double, read without a long, which Kotlin/JS emulates.
 */
internal expect fun Double.highBits(): Int

/**
 * The low half of the bits of the double.
 */
internal expect fun Double.lowBits(): Int

/**
 * The double of the two halves of its bits.
 */
internal expect fun doubleOf(high: Int, low: Int): Double

