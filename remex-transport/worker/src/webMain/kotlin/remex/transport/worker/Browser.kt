@file:Suppress("UNUSED_PARAMETER")

package remex.transport.worker

///////////////////////////////////////////////////////////////////////////
// External
///////////////////////////////////////////////////////////////////////////

// The browser APIs the transport uses, declared here so it depends on no binding library.

internal external interface MessageEvent : JsAny {

    val data: JsAny?
}

internal external interface MessagePort : JsAny {

    var onmessage: ((MessageEvent) -> Unit)?

    fun postMessage(message: JsAny?)

    fun start()

    fun close()
}

internal external class MessageChannel : JsAny {

    val port1: MessagePort
    val port2: MessagePort
}

/**
 * What the page and its worker post to each other through: the worker, its global scope, or a
 * port standing for either in tests.
 */
internal external interface Endpoint : JsAny {

    fun postMessage(message: JsAny?, transfer: JsArray<MessagePort>)

    fun addEventListener(type: String, listener: JsAny)

    fun removeEventListener(type: String, listener: JsAny)
}

internal external interface Worker : Endpoint {

    var onerror: ((JsAny) -> Unit)?

    fun terminate()
}

/**
 * The global scope of the worker running the code.
 */
internal external val self: Endpoint

///////////////////////////////////////////////////////////////////////////
// Js
///////////////////////////////////////////////////////////////////////////

internal fun createWorker(url: String, module: Boolean): Worker =
    js("new Worker(url, { type: module ? 'module' : 'classic' })")

/**
 * The listener as one JS function, so the same one is removed later.
 */
internal fun messageListener(listener: (MessageEvent) -> Unit): JsAny = js("listener")

internal fun isArray(value: JsAny?): Boolean = js("Array.isArray(value)")

internal fun isNumber(value: JsAny?): Boolean = js("typeof value === 'number'")

internal fun isString(value: JsAny?): Boolean = js("typeof value === 'string'")

internal fun isBoolean(value: JsAny?): Boolean = js("typeof value === 'boolean'")

internal fun isInt8Array(value: JsAny?): Boolean = js("value instanceof Int8Array")

// A checked value as the Kotlin value it is.

internal fun numberOf(value: JsAny): Double = js("value")

internal fun stringOf(value: JsAny): String = js("value")

internal fun booleanOf(value: JsAny): Boolean = js("value")

/**
 * The port a message transfers, if any.
 */
@Suppress("RedundantNullableReturnType")
internal fun firstPort(event: MessageEvent): MessagePort? = js("event.ports[0]")

/**
 * The port to transfer with a message.
 */
internal fun transferred(port: MessagePort): JsArray<MessagePort> =
    JsArray<MessagePort>().also { it[0] = port }
