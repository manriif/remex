package remex.client.service

import remex.utils.closeable.CloseableScope

internal class ClientCaseRegistrarImpl(
    private val cases: MutableList<RegisteredCases>,
    private val scope: CloseableScope
) : ClientCaseRegistrar {

    override fun register(key: Long, cases: List<Long>) =
        scope.notClosed({ "Registrar is closed" }) {
            this.cases += RegisteredCases(key, cases)
        }
}
