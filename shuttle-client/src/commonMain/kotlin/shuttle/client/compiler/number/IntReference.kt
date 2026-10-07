@file:Suppress("FunctionName")

package shuttle.client.compiler.number

import shuttle.client.compiler.char.CharReference
import shuttle.client.compiler.reference.PrimitiveReference

public sealed class IntReference :
    PrimitiveReference<Int, IntReference>,
    NumberReference<IntReference>,
    BitwiseOperatible<IntReference>,
    IntReferenceBase {

    public abstract fun ToChar(): CharReference
}