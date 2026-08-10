package shuttle.client.reference

public sealed interface Reference<T> {

    /**
     * Reference to a value that is computed and supplied by the host.
     */
    public sealed interface Input<Input, T> : Reference<T>

    /**
     * Reference to a value that is computed and supplied by the host, and that is the input of
     * another function.
     */
    public sealed interface FunctionInput<Input, T> : Reference<T>

    /**
     * Reference to a value that is computed and supplied by the remote.
     */
    public sealed interface Output<Output, T> : Reference<T>

    /**
     * Reference to a value that is computed and supplied by the remote, and that is the output of
     * another function.
     */
    public sealed interface FunctionOutput<Output, T> : Reference<T>
}