package shuttle.client.reference

public sealed interface Reference<T> {

    /**
     * Reference to a value that is computed and supplied by the host.
     */
    public sealed interface Import<Input, T> : Reference<T>

    /**
     * Reference to a value that is computed and supplied by the host, and that is the input of
     * another function.
     */
    public sealed interface FunctionImport<Input, T> : Reference<T>

    /**
     * Reference to a value that is computed and supplied by the remote.
     */
    public sealed interface Export<Output, T> : Reference<T>

    /**
     * Reference to a value that is computed and supplied by the remote, and that is the output of
     * a function.
     */
    public sealed interface FunctionExport<Output, T> : Reference<T>
}