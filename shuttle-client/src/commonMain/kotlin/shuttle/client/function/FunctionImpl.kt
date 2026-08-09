package shuttle.client.function

import shuttle.bytecode.Bytecode
import shuttle.client.reference.InputReference
import shuttle.client.reference.InputReferenceMapper
import shuttle.client.reference.OutputReference
import shuttle.client.reference.OutputReferenceMapper
import shuttle.client.reference.ReferenceResolvers

/**
 * Actual [Function] implementation.
 */
internal class FunctionImpl<Input : Any, InputRef : Any, OutputRef : Any, Output : Any>(
    val identifier: Int,
    val inputReferences: List<InputReference<Input, *>>,
    val outputReferences: List<OutputReference<Output, *>>,
    val inputMapper: InputReferenceMapper<Input, InputRef>,
    val outputMapper: OutputReferenceMapper<Output, OutputRef>,
    val outputFactory: () -> Output,
    val resolvers: ReferenceResolvers<Input, InputRef, OutputRef, Output>,
    val byteCode: Bytecode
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