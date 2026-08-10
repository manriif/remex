package shuttle.client.function

import shuttle.bytecode.Bytecode
import shuttle.bytecode.BytecodeWriter
import shuttle.client.reference.InputReference
import shuttle.client.reference.InputReferenceMapper
import shuttle.client.reference.InputReferenceMapperScope
import shuttle.client.reference.OutputReference
import shuttle.client.reference.OutputReferenceMapper
import shuttle.client.reference.OutputReferenceMapperScope
import shuttle.client.reference.PullableVariable
import shuttle.client.reference.PushableVariable
import shuttle.client.reference.VariableRegistry

/**
 * Actual [Function] implementation.
 */
internal class FunctionImpl<Input : Any, InputRef : Any, OutputRef : Any, Output : Any>(
    val identifier: Int,
    val byteCode: Bytecode,
    val inputs: FunctionInputs<Input, InputRef>,
    val outputs: FunctionOutputs<Output, OutputRef>
) : Function<Input, InputRef, OutputRef, Output>

/**
 * Casts [Function] to [FunctionImpl].
 */
internal inline val <
        I : Any,
        IR : Any,
        OR : Any,
        O : Any
        > Function<I, IR, OR, O>.impl: FunctionImpl<I, IR, OR, O>
    get() = this as FunctionImpl

///////////////////////////////////////////////////////////////////////////
// Factory
///////////////////////////////////////////////////////////////////////////

internal val UnitInputMapper = InputReferenceMapper<Unit, Unit> {}
internal val UnitOutputMapper = OutputReferenceMapper<Unit, Unit> {}
internal val UnitOutputFactory = {}

internal fun <Input : Any, InputRef : Any, OutputRef : Any, Output : Any> createFunctionImpl(
    identifier: Int,
    inputMapper: InputReferenceMapper<Input, InputRef>,
    outputMapper: OutputReferenceMapper<Output, OutputRef>,
    outputFactory: () -> Output,
    build: FunctionBuilderImpl<Input, InputRef, OutputRef, Output>.(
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
    val pullableVariables = mutableMapOf<Short, PullableVariable<Input, *>>()
    val pushableVariables = mutableMapOf<Short, PushableVariable<Output, *>>()

    val registry = VariableRegistry(
        pullableVariables = pullableVariables,
        pushableVariables = pushableVariables
    )

    val writer = BytecodeWriter()

    FunctionScopeImpl(registry, writer, 0).use { scope ->
        FunctionBuilderImpl(scope, input, output).use { builder ->
            builder.build(inputReferences, outputReferences)
        }
    }

    return FunctionImpl(
        identifier = identifier,
        byteCode = writer.toByteCode(),
        inputs = FunctionInputs(
            variables = pullableVariables.toMap(),
            references = inputReferences,
            mapper = inputMapper
        ),
        outputs = FunctionOutputs(
            variables = pushableVariables.toMap(),
            references = outputReferences,
            mapper = outputMapper,
            factory = outputFactory
        )
    )
}