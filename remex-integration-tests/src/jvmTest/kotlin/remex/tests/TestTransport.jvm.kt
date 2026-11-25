package remex.tests

actual fun TestTransport(): TestTransport = when (System.getProperty("remex.transport")) {
    "ktor" -> KtorTestTransport()
    else -> MemoryTestTransport()
}
