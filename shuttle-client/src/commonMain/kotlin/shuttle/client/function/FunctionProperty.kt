package shuttle.client.function

import shuttle.client.helpers.LazyPropertyInitializer
import shuttle.client.invocable.Invocable
import shuttle.client.invocable.InvocableImpl
import shuttle.client.invocable.Invoker
import shuttle.client.program.ProgramIdentifierGenerator
import shuttle.descriptor.Descriptor
import kotlin.reflect.KProperty

internal class FunctionProperty<Input : Any, Output : Any>(
    idGenerator: ProgramIdentifierGenerator,
    invoker: Invoker,
    identifier: Short,
    builtin: Boolean,
    inputDescriptor: Descriptor<Input>,
    outputDescriptor: Descriptor<Output>,
    exportMapper: FunctionExportMapper<Output>
) : Invocable.Property<Input, Output> {

    private val instance = LazyPropertyInitializer { name ->
        InvocableImpl.Function(
            invoker = invoker,
            idGenerator = idGenerator,
            name = name,
            builtin = builtin,
            identifier = identifier,
            inputDescriptor = inputDescriptor,
            outputDescriptor = outputDescriptor,
            exportMapper = exportMapper
        )
    }

    override fun getValue(
        thisRef: Any?,
        property: KProperty<*>
    ): Invocable<Input, Output> = instance.getOrCreate(property)
}