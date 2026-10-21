package shuttle.client.service

internal data class RegisteredService(
    val id: String,
    val functionSignatures: List<NamedSignature>,
    val faultSignatures: List<NamedSignature>
)