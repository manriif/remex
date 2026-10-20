package shuttle.client.service

internal data class RegisteredService(
    val id: String,
    val functionSignatures: List<Long>,
    val faultSignatures: List<Long>
)