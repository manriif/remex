package shuttle.function

import shuttle.codec.Codec
import shuttle.descriptor.Descriptor

public interface FunctionConfiguration<Input : Any, Output : Any> {

    public val identifier: Short
    public val inputDescriptor: Descriptor<Input>
    public val outputDescriptor: Descriptor<Output>
    public val inputCodec: Codec<Input>
    public val outputCodec: Codec<Output>
}