package shuttle.client.invocable

public sealed interface Invocable<Imports, Exports> {

    public operator fun invoke(imports: Imports): Invocation<Exports>

    /**
     * Returns a representation of this [Invocable].
     */
    override fun toString(): String
}