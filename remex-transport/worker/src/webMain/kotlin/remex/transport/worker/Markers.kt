package remex.transport.worker

// The markers that the page and its worker exchange outside connections.
internal const val READY = "remex.ready"
internal const val CONNECT = "remex.connect"
internal const val CLOSED = "remex.closed"

internal fun isMarker(value: JsAny?, marker: String): Boolean =
    value != null && isString(value) && stringOf(value) == marker
