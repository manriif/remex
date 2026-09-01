package shuttle.client.function

import shuttle.client.invocable.Invocable
import shuttle.function.FunctionMetadata

public sealed interface FunctionFactory {

    public fun <Input: Any,  Output : Any> creating(
        metadata: FunctionMetadata<Input, Output>
    ): Invocable.Property<Input, Output>

    public fun <Output : Any> FunctionFactory.creating(
        metadata: FunctionMetadata<Unit, Output>
    ): Invocable.Property<Unit, Output>

    public fun <Input : Any> FunctionFactory.creating(
        metadata: FunctionMetadata<Input, Unit>
    ): Invocable.Property<Input, Unit>

    public fun FunctionFactory.creating(
        metadata: FunctionMetadata<Unit, Unit>
    ): Invocable.Property<Unit, Unit>
}