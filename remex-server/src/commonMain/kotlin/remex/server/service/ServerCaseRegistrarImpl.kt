package remex.server.service

import remex.utils.closeable.CloseableScope

internal class ServerCaseRegistrarImpl(
    private val serviceId: String,
    private val cases: MutableMap<Long, RegisteredCases>,
    private val scope: CloseableScope
) : ServerCaseRegistrar {

    override fun register(key: Long, name: String, cases: List<Long>, names: List<String>) =
        scope.notClosed({ "Registrar is closed" }) {
            require(this.cases.put(key, RegisteredCases(name, cases, names)) == null) {
                "Service $serviceId declares the cases of $name twice"
            }
        }
}
