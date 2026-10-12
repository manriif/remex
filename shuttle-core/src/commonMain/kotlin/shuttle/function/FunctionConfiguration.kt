package shuttle.function

import shuttle.codec.Codec

public interface FunctionConfiguration<Input : Any, Output : Any> {

    public val namespace: Short
    public val identifier: Short
    public val inputCodec: Codec<Input>
    public val outputCodec: Codec<Output>
}