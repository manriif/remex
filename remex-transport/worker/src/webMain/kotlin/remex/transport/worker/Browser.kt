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

    fun terminate()
}

/**
 * The global scope of the worker running the code.
 */
internal external val self: Endpoint

///////////////////////////////////////////////////////////////////////////
// Js
///////////////////////////////////////////////////////////////////////////

internal fun createWorker(url: String, module: Boolean, name: String?): Worker =
    js("new Worker(url, { type: module ? 'module' : 'classic', name: name || '' })")

/**
 * The listener as one JS function, so the same one is removed later.
 */
internal fun messageListener(listener: (MessageEvent) -> Unit): JsAny = js("listener")

/**
 * The listener of an `error` event, whose content is not read, as one JS function.
 */
internal fun errorListener(listener: () -> Unit): JsAny = js("() => listener()")

internal fun isArray(value: JsAny?): Boolean = js("Array.isArray(value)")

internal fun isString(value: JsAny?): Boolean = js("typeof value === 'string'")

internal fun isInt8Array(value: JsAny?): Boolean = js("value instanceof Int8Array")

/**
 * A checked string as the Kotlin string it is.
 */
internal fun stringOf(value: JsAny): String = js("value")

/**
 * Runs the callback once the code running now is done, before the next task of the event loop.
 */
internal fun queueMicrotask(callback: () -> Unit): Unit = js("queueMicrotask(callback)")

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
