package shuttle.client.service

// A function as the handshake lists it, under the type it belongs to when it has one.
internal data class FunctionSignature(val receiver: String?, val name: String, val signature: Long)
