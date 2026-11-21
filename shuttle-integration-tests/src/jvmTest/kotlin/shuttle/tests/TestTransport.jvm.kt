package shuttle.tests

actual fun TestTransport(): TestTransport = when (System.getProperty("shuttle.transport")) {
    "ktor" -> KtorTestTransport()
    else -> MemoryTestTransport()
}
