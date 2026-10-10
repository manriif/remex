package shuttle.client.function

import shuttle.client.invocable.Invocable
import shuttle.function.FunctionConfiguration

public sealed interface FunctionFactory {

    public fun <Input : Any, Output : Any> creating(
        configurator: FunctionConfiguration<Input, Output>
    ): Invocable.Property<Input, *, *, Output>

    public fun <Output : Any> FunctionFactory.creating(
        configurator: FunctionConfiguration<Unit, Output>
    ): Invocable.Property<Unit, Output>

    public fun <Input : Any> FunctionFactory.creating(
        configurator: FunctionConfiguration<Input, Unit>
    ): Invocable.Property<Input, Unit>

    public fun FunctionFactory.creating(
        configurator: FunctionConfiguration<Unit, Unit>
    ): Invocable.Property<Unit, Unit>
}