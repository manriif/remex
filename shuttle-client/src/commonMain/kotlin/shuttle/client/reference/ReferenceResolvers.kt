package shuttle.client.reference

internal class ReferenceResolvers<Input, InputRef, OutputRef, Output> {

    private val inputResolvers = mutableMapOf<Int, InputResolver<Input>>()

    private var nextInputResolverId: Int = 0
    private var nextOutputResolverId: Int = 0

    private fun nextInputResolverId(): Int {
        check(nextInputResolverId < Int.MAX_VALUE) {
            "Reached the maximum number of resolvers"
        }

        return nextInputResolverId++
    }

    fun createResolver(input: InputReference<Input, *>): Int {
        val id = nextInputResolverId()
        inputResolvers[id] = StaticInputResolver(input)
        return id
    }
}