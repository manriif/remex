package shuttle.adapter

// Turns a composite into a value Shuttle transfers: a builtin or a @FunctionTransfer model.
// Both sides use it, so a composite crosses the wire as its transfer.
public interface Mapper<T, Transfer> {

    public fun map(value: T): Transfer

    public fun unmap(transfer: Transfer): T
}
