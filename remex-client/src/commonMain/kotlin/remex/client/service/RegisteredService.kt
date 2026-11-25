package remex.client.service

import remex.client.fault.CatchableImpl

internal data class RegisteredService(
    val id: String,
    val functionSignatures: List<FunctionSignature>,
    val faults: List<CatchableImpl<*, *>>
)