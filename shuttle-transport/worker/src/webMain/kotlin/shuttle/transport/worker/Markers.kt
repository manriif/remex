package shuttle.transport.worker

// The markers the page and its worker exchange outside connections.
internal const val READY = "shuttle.ready"
internal const val CONNECT = "shuttle.connect"
internal const val CLOSED = "shuttle.closed"

internal fun isMarker(value: JsAny?, marker: String): Boolean =
    value != null && isString(value) && stringOf(value) == marker
