@file:Suppress("FunctionName")

package shuttle.client.compiler.primitive.number

import shuttle.client.compiler.primitive.char.CharReference
import shuttle.client.compiler.reference.PrimitiveReference

public sealed class IntReference :
    PrimitiveReference<Int, IntReference>,
    NumberReference<IntReference>,
    BitwiseOperable<IntReference>,
    IntReferenceBase {

    public abstract fun ToChar(): CharReference
}