package shuttle.client.service

import shuttle.client.fault.CatchableImpl

internal data class RegisteredService(
    val id: String,
    val functionSignatures: List<FunctionSignature>,
    val faults: List<CatchableImpl<*, *>>
)