@file:Suppress("FunctionName")

package shuttle.client.compiler.primitive.number

import shuttle.client.compiler.comparison.Orderable

public interface NumberReferenceBase :
    Orderable<NumberReference<*>> {

    public fun ToInt(): IntReference

    public fun ToLong(): LongReference

    public fun ToFloat(): FloatReference

    public fun ToDouble(): DoubleReference
}