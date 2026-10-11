package shuttle.client.function

import shuttle.client.exports.ExportAdapter
import shuttle.client.compiler.LazyPropertyInitializer
import shuttle.client.imports.ImportAdapter
import shuttle.client.invocable.Invocable
import shuttle.client.invocable.InvocableImpl
import shuttle.client.invocable.Invoker
import shuttle.client.program.ProgramIdentifierGenerator
import kotlin.reflect.KProperty

internal class FunctionProperty<Input : Any, Import : Any, Export : Any, Output : Any>(
    idGenerator: ProgramIdentifierGenerator,
    invoker: Invoker,
    identifier: Short,
    builtin: Boolean,
    importAdapter: ImportAdapter<Input, Import>,
    exportAdapter: ExportAdapter<Export, Output>,
) : Invocable.Property<Input, Import, Export, Output> {

    private val instance = LazyPropertyInitializer { name ->
        InvocableImpl.Function(
            invoker = invoker,
            idGenerator = idGenerator,
            name = name,
            builtin = builtin,
            identifier = identifier,
            importAdapter = importAdapter,
            exportAdapter = exportAdapter
        )
    }

    override fun getValue(
        thisRef: Any?,
        property: KProperty<*>
    ): Invocable<Input, Import, Export, Output> = instance.getOrCreate(property)
}