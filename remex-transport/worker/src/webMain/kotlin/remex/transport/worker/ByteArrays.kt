package remex.transport.worker

/**
 * A copy of the bytes as a JS Int8Array, which the message clones.
 */
internal expect fun ByteArray.toInt8Array(): JsAny

/**
 * A copy of the bytes of a received Int8Array.
 */
internal expect fun JsAny.toByteArray(): ByteArray
