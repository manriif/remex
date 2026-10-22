package shuttle.client.compiler.block

internal fun interface CurrentBlock {

    operator fun invoke(): Block<*>
}
