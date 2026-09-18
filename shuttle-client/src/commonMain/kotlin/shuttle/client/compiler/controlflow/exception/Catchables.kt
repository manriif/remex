package shuttle.client.compiler.controlflow.exception

internal class CatchableImpl(
    val identifier: Short,
    val isBuiltin: Boolean
) : Catchable