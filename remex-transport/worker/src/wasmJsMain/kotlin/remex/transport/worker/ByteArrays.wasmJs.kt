@file:Suppress("UNUSED_PARAMETER")

package remex.transport.worker

/**
 * The bytes of Wasm live apart from JS, so they are copied one by one.
 */
internal actual fun ByteArray.toInt8Array(): JsAny {
    val array = newInt8Array(size)

    forEachIndexed { index, byte ->
        setByte(array, index, byte)
    }

    return array
}

internal actual fun JsAny.toByteArray(): ByteArray = ByteArray(lengthOf(this)) { index ->
    byteAt(this, index)
}

private fun newInt8Array(size: Int): JsAny = js("new Int8Array(size)")

private fun setByte(array: JsAny, index: Int, value: Byte): Unit = js("array[index] = value")

private fun byteAt(array: JsAny, index: Int): Byte = js("array[index]")

private fun lengthOf(array: JsAny): Int = js("array.length")
