@file:Suppress("UNUSED_PARAMETER")

package remex.transport.worker

/**
 * A string crosses to JS in one call, where each value of an array costs one.
 */
internal actual fun textOf(units: CharArray, size: Int): JsAny =
    units.concatToString(0, size).toJsString()

// Everything goes inside the text, which crosses in one call.
internal actual fun String.beside(): JsAny? = null

internal actual fun ByteArray.beside(): JsAny? = null

/**
 * The bytes that a JS side sent as they were. They cross as a string of one character per byte,
 * in one call, where reading them one by one costs a call each.
 */
internal actual fun JsAny.toByteArray(): ByteArray {
    val text = latin(this)
    return ByteArray(text.length) { text[it].code.toByte() }
}

private fun latin(bytes: JsAny): String = js(
    """(function () {
        var view = new Uint8Array(bytes.buffer, bytes.byteOffset, bytes.length);
        var text = '';
        for (var start = 0; start < view.length; start += 8192) {
            text += String.fromCharCode.apply(null, view.subarray(start, start + 8192));
        }
        return text;
    })()"""
)

internal actual fun Double.highBits(): Int = (toRawBits() ushr Int.SIZE_BITS).toInt()

internal actual fun Double.lowBits(): Int = toRawBits().toInt()

internal actual fun doubleOf(high: Int, low: Int): Double =
    Double.fromBits((high.toLong() shl Int.SIZE_BITS) or (low.toLong() and 0xFFFFFFFFL))

