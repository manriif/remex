package shuttle.client.invocable

public interface Invocable<Import, Export> {

    public operator fun invoke(import: Import): Invocation<Export>

    /**
     * Returns a representation of this program.
     */
    override fun toString(): String
}