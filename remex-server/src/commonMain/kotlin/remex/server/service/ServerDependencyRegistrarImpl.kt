package remex.server.service

import remex.utils.closeable.CloseableScope

internal class ServerDependencyRegistrarImpl(
    private val dependencies: MutableSet<String>,
    private val scope: CloseableScope
) : ServerDependencyRegistrar {

    override fun register(id: String) = scope.notClosed({ "Registrar is closed" }) {
        dependencies += id
    }
}
