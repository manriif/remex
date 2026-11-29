package remex.transport.worker

/**
 * A ByteArray is an Int8Array on JS, which the message clones as it posts it.
 */
internal actual fun ByteArray.toInt8Array(): JsAny = unsafeCast<JsAny>()

/**
 * The received array is a clone of its own, so it is kept as it is.
 */
internal actual fun JsAny.toByteArray(): ByteArray = unsafeCast<ByteArray>()
