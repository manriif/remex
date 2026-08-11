package shuttle.client.invocable

public interface Invocable<Imports, Exports> {

    public operator fun invoke(imports: Imports): Invocation<Exports>

    /**
     * Returns a representation of this program.
     */
    override fun toString(): String
}