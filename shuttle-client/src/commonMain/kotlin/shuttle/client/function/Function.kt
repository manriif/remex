@file:Suppress("FunctionName")

package shuttle.client.function

import shuttle.bytecode.BytecodeWriter
import shuttle.client.reference.InputReference
import shuttle.client.reference.InputReferenceMapper
import shuttle.client.reference.InputReferenceMapperScope
import shuttle.client.reference.OutputReference
import shuttle.client.reference.OutputReferenceMapper
import shuttle.client.reference.OutputReferenceMapperScope
import shuttle.client.reference.ReferenceResolvers
import shuttle.client.reference.UnitInputMapper
import shuttle.client.reference.UnitOutputFactory
import shuttle.client.reference.UnitOutputMapper
import shuttle.client.reference.create

public sealed interface Function<Input : Any, InputRef : Any, OutputRef : Any, Output : Any> {

    ///////////////////////////////////////////////////////////////////////////
    // Aliases
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Command that doesn't take an input and doesn't return an output.
     */
    public typealias Void = Function<Unit, Unit, Unit, Unit>

    /**
     * Command that take an [Input] but doesn't return an output.
     */
    public typealias Input<Input, Ref> = Function<Input, Ref, Unit, Unit>

    /**
     * Command that doesn't take an input but return an [Output].
     */
    public typealias Output<Output, Ref> = Function<Unit, Unit, Ref, Output>
}

///////////////////////////////////////////////////////////////////////////
// Factory
///////////////////////////////////////////////////////////////////////////

private fun <Input : Any, InputRef : Any, OutputRef : Any, Output : Any> createFunctionImpl(
    identifier: Int,
    inputMapper: InputReferenceMapper<Input, InputRef>,
    outputMapper: OutputReferenceMapper<Output, OutputRef>,
    outputFactory: () -> Output,
    build: FunctionBuilderImpl<Input, InputRef, OutputRef, Output>.(
        scope: FunctionScopeImpl<Input, InputRef, OutputRef, Output>,
        inputReferences: List<InputReference<Input, *>>,
        outputReferences: List<OutputReference<Output, *>>
    ) -> Unit
): Function<Input, InputRef, OutputRef, Output> {
    val inputReferencesMutable = mutableListOf<InputReference<Input, *>>()

    val input = InputReferenceMapperScope(inputReferencesMutable).use { scope ->
        with(inputMapper) { scope.create() }
    }

    val outputReferencesMutable = mutableListOf<OutputReference<Output, *>>()

    val output = OutputReferenceMapperScope(outputReferencesMutable).use { scope ->
        with(outputMapper) { scope.create() }
    }

    val inputReferences = inputReferencesMutable.toList()
    val outputReferences = outputReferencesMutable.toList()
    val resolvers = ReferenceResolvers<Input, InputRef, OutputRef, Output>()
    val writer = BytecodeWriter()

    FunctionScopeImpl(resolvers, writer, 0).use { scope ->
        FunctionBuilderImpl(scope, input, output).use { builder ->
            builder.build(scope, inputReferences, outputReferences)
        }
    }

    return FunctionImpl(
        identifier = identifier,
        inputReferences = inputReferences,
        outputReferences = outputReferences,
        inputMapper = inputMapper,
        outputMapper = outputMapper,
        outputFactory = outputFactory,
        resolvers = resolvers,
        byteCode = writer.toByteCode()
    )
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
    build = { _, _, _ -> build() }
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

///////////////////////////////////////////////////////////////////////////
// Procedure
///////////////////////////////////////////////////////////////////////////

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
) { scope, inputs, outputs ->
    scope.callProcedure(identifier, inputs, outputs)
}

public fun Function(identifier: Int): Function.Void = Function(
    identifier = identifier,
    inputMapper = UnitInputMapper,
    outputMapper = UnitOutputMapper,
    outputFactory = UnitOutputFactory
)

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