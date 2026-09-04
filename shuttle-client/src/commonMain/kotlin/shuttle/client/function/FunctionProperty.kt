package shuttle.client.function

import shuttle.client.named.LazyNamedInstance
import shuttle.client.invocable.Invocable
import shuttle.client.invocable.InvocableImpl
import shuttle.client.invocable.Invoker
import shuttle.client.program.ProgramIdentifierGenerator
import shuttle.codec.Descriptor
import kotlin.reflect.KProperty

internal class FunctionProperty<Input : Any, Output : Any>(
    idGenerator: ProgramIdentifierGenerator,
    invoker: Invoker,
    identifier: Short,
    inputDescriptor: Descriptor<Input>,
    outputDescriptor: Descriptor<Output>,
    exporter: FunctionExporter<Output>
) : Invocable.Property<Input, Output> {

    private val instance = LazyNamedInstance { name ->
        InvocableImpl.OfFunction(
            invoker = invoker,
            idGenerator = idGenerator,
            name = name,
            identifier = identifier,
            inputDescriptor = inputDescriptor,
            outputDescriptor = outputDescriptor,
            exporter = exporter
        )
    }

    override fun getValue(
        thisRef: Any?,
        property: KProperty<*>
    ): Invocable<Input, Output> = instance.getOrCreate(property)
}