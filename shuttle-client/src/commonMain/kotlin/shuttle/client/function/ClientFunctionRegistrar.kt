package shuttle.client.function

import shuttle.adapter.Descriptor
import shuttle.adapter.ExportAdapter
import shuttle.adapter.ImportAdapter
import shuttle.annotation.ShuttleGeneratedApi
import shuttle.client.invocable.Invocable

// The receiver is the name of the type a function belongs to, null for a service function.
@ShuttleGeneratedApi
public interface ClientFunctionRegistrar {

    public fun <Input, Import : Any, Export : Any, Output> create(
        receiver: String?,
        name: String,
        signature: Long,
        suspend: Boolean,
        importAdapter: ImportAdapter<Input, Import>,
        descriptor: Descriptor<Import>,
        exportAdapter: ExportAdapter<Export, Output>,
    ): Invocable<Input, Import, Export, Output>

    public fun <Export : Any, Output> create(
        receiver: String?,
        name: String,
        signature: Long,
        suspend: Boolean,
        exportAdapter: ExportAdapter<Export, Output>,
    ): Invocable<Unit, Unit, Export, Output>

    public fun <Input, Import : Any> create(
        receiver: String?,
        name: String,
        signature: Long,
        suspend: Boolean,
        importAdapter: ImportAdapter<Input, Import>,
        descriptor: Descriptor<Import>,
    ): Invocable<Input, Import, Unit, Unit>

    public fun create(
        receiver: String?,
        name: String,
        signature: Long,
        suspend: Boolean
    ): Invocable<Unit, Unit, Unit, Unit>

    // A function with type parameters, whose adapters each call builds from those of its type
    // arguments.
    public fun createGeneric(
        receiver: String?,
        name: String,
        signature: Long,
        suspend: Boolean
    ): GenericFunction
}