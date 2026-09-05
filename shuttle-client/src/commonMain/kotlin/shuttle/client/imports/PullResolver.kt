package shuttle.client.imports

internal fun interface PullResolver<Input, T> {

    fun resolve(input: Input): T
}