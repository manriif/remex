package shuttle.client.service

internal data class RegisteredService(
    val id: String,
    val signatures: List<Long>
)