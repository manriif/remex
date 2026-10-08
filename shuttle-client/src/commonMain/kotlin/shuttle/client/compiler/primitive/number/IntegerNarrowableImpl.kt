package shuttle.client.compiler.primitive.number

import shuttle.client.compiler.block.StackValueSource
import shuttle.client.compiler.conversion.Conversion
import shuttle.client.compiler.conversion.convert

internal class IntegerNarrowableImpl(override val source: StackValueSource) :
    StackValueSource.Owner,
    IntegerNarrowable {

    override fun ToByte(): ByteReference =
        ByteReference(convert(Conversion.ToByte))

    override fun ToShort(): ShortReference =
        ShortReference(convert(Conversion.ToShort))
}