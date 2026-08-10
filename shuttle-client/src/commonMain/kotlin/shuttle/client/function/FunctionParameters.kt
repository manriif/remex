package shuttle.client.function

import shuttle.client.reference.InputReference
import shuttle.client.reference.InputReferenceMapper
import shuttle.client.reference.OutputReference
import shuttle.client.reference.OutputReferenceMapper
import shuttle.client.reference.PullableVariable
import shuttle.client.reference.PushableVariable

internal class FunctionInputs<Input, Ref>(
    val variables: Map<Short, PullableVariable<Input, *>>,
    val references: List<InputReference<Input, *>>,
    val mapper: InputReferenceMapper<Input, Ref>,
)

internal class FunctionOutputs<Output, Ref>(
    val variables: Map<Short, PushableVariable<Output, *>>,
    val references: List<OutputReference<Output, *>>,
    val mapper: OutputReferenceMapper<Output, Ref>,
    val factory: () -> Output
)