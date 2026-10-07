package shuttle.client.program

import shuttle.client.compiler.array.ByteArrayReference
import shuttle.client.compiler.block.BlockScope
import shuttle.client.compiler.block.BlockScopeImpl
import shuttle.client.compiler.evaluation.BooleanReference
import shuttle.client.compiler.number.ByteReference
import shuttle.client.compiler.number.DoubleReference
import shuttle.client.compiler.number.FloatReference
import shuttle.client.compiler.number.IntReference
import shuttle.client.compiler.number.LongReference
import shuttle.client.compiler.number.ShortReference
import shuttle.client.compiler.reference.OutputReference
import shuttle.client.compiler.reference.PrimitiveReference
import shuttle.client.compiler.reference.Reference
import shuttle.client.compiler.string.NullableStringReference
import shuttle.client.compiler.string.StringReference
import shuttle.client.exports.Export
import shuttle.client.exports.Exporter
import shuttle.value.ValueType

internal class ProgramBuilderImpl<Api>(
    private val scope: BlockScopeImpl,
    private val exporter: Exporter,
    override val api: Api,
) : ProgramBuilder<Api>,
    BlockScope by scope {

    private var exportCount = 0

    override fun <T> Reference.Output<T>.Export(): Export<T> = scope.notClosed {
        when (this) {
            is OutputReference<*, T> -> toExport(exporter, scope.block)
        }
    }

    private fun <T> PrimitiveReference<*>.Export(type: ValueType<T>): Export<T> =
        exporter.export("export_${exportCount++}", type, scope.block, source)

    override fun BooleanReference.Export(): Export<Boolean> = Export(OfBoolean)

    override fun ByteReference.Export(): Export<Byte> = Export(OfByte)

    override fun ShortReference.Export(): Export<Short> = Export(OfShort)

    override fun IntReference.Export(): Export<Int> = Export(OfInt)

    override fun LongReference.Export(): Export<Long> = Export(OfLong)

    override fun FloatReference.Export(): Export<Float> = Export(OfFloat)

    override fun DoubleReference.Export(): Export<Double> = Export(OfDouble)

    override fun StringReference.Export(): Export<String> = Export(OfString)

    override fun NullableStringReference.Export(): Export<String?> = Export(OfNullableString)

    override fun ByteArrayReference.Export(): Export<ByteArray> = Export(OfByteArray)
}