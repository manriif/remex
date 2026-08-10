@file:Suppress("FunctionName")

package shuttle.client.function

import shuttle.client.reference.InputReferenceMapper
import shuttle.client.reference.InputVariable
import shuttle.client.reference.OutputReferenceMapper

public sealed interface Function<Input : Any, InputRef : Any, OutputRef : Any, Output : Any> {

    ///////////////////////////////////////////////////////////////////////////
    // Aliases
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Command that take an [Input] but doesn't return an output.
     */
    public typealias Input<Input, Ref> = Function<Input, Ref, Unit, Unit>

    /**
     * Command that doesn't take an input but return an [Output].
     */
    public typealias Output<Output, Ref> = Function<Unit, Unit, Ref, Output>

    /**
     * Command that doesn't take an input and doesn't return an output.
     */
    public typealias Void = Function<Unit, Unit, Unit, Unit>
}

///////////////////////////////////////////////////////////////////////////
// Block
///////////////////////////////////////////////////////////////////////////

public fun <Input : Any, InputRef : Any, OutputRef : Any, Output : Any> Function(
    identifier: Int,
    inputMapper: InputReferenceMapper<Input, InputRef>,
    outputMapper: OutputReferenceMapper<Output, OutputRef>,
    outputFactory: () -> Output,
    build: FunctionBuilder<Input, InputRef, OutputRef, Output>.() -> Unit
): Function<Input, InputRef, OutputRef, Output> = createFunctionImpl(
    identifier = identifier,
    inputMapper = inputMapper,
    outputMapper = outputMapper,
    outputFactory = outputFactory,
    build = { _, _ -> build() }
)

public fun <Input : Any, InputRef : Any> Function(
    identifier: Int,
    inputMapper: InputReferenceMapper<Input, InputRef>,
    build: FunctionBuilder<Input, InputRef, Unit, Unit>.() -> Unit
): Function.Input<Input, InputRef> = Function(
    identifier = identifier,
    inputMapper = inputMapper,
    outputMapper = UnitOutputMapper,
    outputFactory = UnitOutputFactory,
    build = build
)

public fun <Output : Any, OutputRef : Any> Function(
    identifier: Int,
    outputMapper: OutputReferenceMapper<Output, OutputRef>,
    outputFactory: () -> Output,
    build: FunctionBuilder<Unit, Unit, OutputRef, Output>.() -> Unit
): Function.Output<Output, OutputRef> = Function(
    identifier = identifier,
    inputMapper = UnitInputMapper,
    outputMapper = outputMapper,
    outputFactory = outputFactory,
    build = build
)

public fun Function(
    identifier: Int,
    build: FunctionBuilder<Unit, Unit, Unit, Unit>.() -> Unit
): Function.Void = Function(
    identifier = identifier,
    inputMapper = UnitInputMapper,
    outputMapper = UnitOutputMapper,
    outputFactory = UnitOutputFactory,
    build = build
)

///////////////////////////////////////////////////////////////////////////
// Procedure
///////////////////////////////////////////////////////////////////////////

@Suppress("UNCHECKED_CAST")
public fun <Input : Any, InputRef : Any, OutputRef : Any, Output : Any> Function(
    identifier: Int,
    inputMapper: InputReferenceMapper<Input, InputRef>,
    outputMapper: OutputReferenceMapper<Output, OutputRef>,
    outputFactory: () -> Output
): Function<Input, InputRef, OutputRef, Output> = createFunctionImpl(
    identifier = identifier,
    inputMapper = inputMapper,
    outputMapper = outputMapper,
    outputFactory = outputFactory
) { inputs, outputs ->
    val inputVariables = inputs.map { reference ->
        variable(reference) as InputVariable<Input, *>
    }

    scope.callProcedure(identifier, inputs, outputs)
}

public fun <Input : Any, InputRef : Any> Function(
    identifier: Int,
    inputMapper: InputReferenceMapper<Input, InputRef>,
): Function.Input<Input, InputRef> = Function(
    identifier = identifier,
    inputMapper = inputMapper,
    outputMapper = UnitOutputMapper,
    outputFactory = UnitOutputFactory
)

public fun <Output : Any, OutputRef : Any> Function(
    identifier: Int,
    outputMapper: OutputReferenceMapper<Output, OutputRef>,
    outputFactory: () -> Output
): Function.Output<Output, OutputRef> = Function(
    identifier = identifier,
    inputMapper = UnitInputMapper,
    outputMapper = outputMapper,
    outputFactory = outputFactory
)

public fun Function(identifier: Int): Function.Void = Function(
    identifier = identifier,
    inputMapper = UnitInputMapper,
    outputMapper = UnitOutputMapper,
    outputFactory = UnitOutputFactory
)