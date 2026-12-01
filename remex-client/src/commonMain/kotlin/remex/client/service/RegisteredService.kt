package remex.client.service

import remex.client.fault.CatchableImpl

internal data class RegisteredService(
    val id: String,
    val functions: List<RegisteredFunction>,
    val faults: List<CatchableImpl<*, *>>,
    val cases: List<RegisteredCases>,
    val models: List<RegisteredModel>,
    val composites: List<RegisteredComposite>
)

/**
 * An enum or a sealed hierarchy as the handshake sends it: the key of its hierarchy, then the keys
 * of its cases in the order of their positions.
 */
internal class RegisteredCases(val key: Long, val cases: List<Long>)

/**
 * A model as the handshake sends it: its key, then the keys of its fields in the order of its
 * primary constructor. The name tells it in a refusal.
 */
internal class RegisteredModel(val key: Long, val name: String, val fields: List<Long>)

/**
 * A composite as the handshake sends it: the key of its type, mapper and transfer. The name tells
 * it in a refusal.
 */
internal class RegisteredComposite(val key: Long, val name: String)
