@file:Suppress("FunctionName")

package shuttle.client.program

import shuttle.client.compiler.array.ByteArrayReference
import shuttle.client.compiler.block.BlockScope
import shuttle.client.compiler.evaluation.BooleanReference
import shuttle.client.compiler.number.ByteReference
import shuttle.client.compiler.number.DoubleReference
import shuttle.client.compiler.number.FloatReference
import shuttle.client.compiler.number.IntReference
import shuttle.client.compiler.number.LongReference
import shuttle.client.compiler.number.ShortReference
import shuttle.client.compiler.reference.Reference
import shuttle.client.compiler.string.NullableStringReference
import shuttle.client.compiler.string.StringReference
import shuttle.client.exports.Export
import shuttle.client.proxy.HasProxyApi

public interface ProgramBuilder<Api> : BlockScope, HasProxyApi<Api> {

    ///////////////////////////////////////////////////////////////////////////
    // Export
    ///////////////////////////////////////////////////////////////////////////

    public fun <T> Reference.Output<T>.Export(): Export<T>

    public fun BooleanReference.Export(): Export<Boolean>

    public fun ByteReference.Export(): Export<Byte>

    public fun ShortReference.Export(): Export<Short>

    public fun IntReference.Export(): Export<Int>

    public fun LongReference.Export(): Export<Long>

    public fun FloatReference.Export(): Export<Float>

    public fun DoubleReference.Export(): Export<Double>

    public fun StringReference.Export(): Export<String>

    public fun NullableStringReference.Export(): Export<String?>

    public fun ByteArrayReference.Export(): Export<ByteArray>
}