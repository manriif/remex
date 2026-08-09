package shuttle.client.reference

public sealed interface Reference<T> {

    public sealed interface Raw<Input, T> : Reference<T>

    /**
     * Reference to a value that is computed and supplied by the host.
     */
    public sealed interface Input<Input, T> : Reference<T>

    /**
     * Reference to a value that is computed and supplied by the remote.
     */
    public sealed interface Output<Output, T> : Reference<T>
}