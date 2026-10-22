package shuttle.client.compiler.block

internal fun interface ExitHandler {

    fun exit(block: Block<*>, next: (Block<*>) -> Unit)
}
