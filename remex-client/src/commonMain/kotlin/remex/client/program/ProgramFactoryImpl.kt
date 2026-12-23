package remex.client.program

import remex.adapter.Adapter
import remex.adapter.UnitAdapter
import remex.client.dsl.BlockScope
import remex.client.invocable.Invocable
import remex.client.invocable.InvocableProgram
import remex.client.invocable.Invoker
import remex.utils.closeable.AtomicCloseableScope
import kotlin.properties.PropertyDelegateProvider
import kotlin.properties.ReadOnlyProperty

internal class ProgramFactoryImpl<Environment>(
    private val invoker: Invoker,
    private val environment: Environment
) : ProgramFactory<Environment>,
    AtomicCloseableScope() {

    override fun <Input, Import : Any, Export : Any, Output> creating(
        input: Adapter<Input, Import>,
        output: Adapter<Output, Export>,
        build: context(Environment) BlockScope<Export>.(Import) -> Export
    ): Invocable.Provider<Input, Import, Export, Output> = notClosed({ "Factory is closed" }) {
        PropertyDelegateProvider { _, property ->
            val program = InvocableProgram(
                invoker = invoker,
                name = property.name,
                environment = environment,
                inputAdapter = input,
                outputAdapter = output,
                build = build
            )

            ReadOnlyProperty { _, _ ->
                program
            }
        }
    }

    override fun <Export : Any, Output> creating(
        output: Adapter<Output, Export>,
        build: context(Environment) BlockScope<Export>.() -> Export
    ): Invocable.Provider<Unit, Unit, Export, Output> = creating(
        input = UnitAdapter,
        output = output,
        build = { build() }
    )

    override fun <Input, Import : Any> creating(
        input: Adapter<Input, Import>,
        build: context(Environment) BlockScope<Unit>.(Import) -> Unit
    ): Invocable.Provider<Input, Import, Unit, Unit> = creating(
        input = input,
        output = UnitAdapter,
        build = build
    )

    override fun creating(
        build: context(Environment) BlockScope<Unit>.() -> Unit
    ): Invocable.Provider<Unit, Unit, Unit, Unit> = creating(
        input = UnitAdapter,
        output = UnitAdapter,
        build = { build() }
    )
}