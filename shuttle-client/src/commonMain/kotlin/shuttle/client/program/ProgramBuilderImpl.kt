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
import shuttle.client.compiler.reference.Reference
import shuttle.client.compiler.string.NullableStringReference
import shuttle.client.compiler.string.StringReference
import shuttle.client.exports.Export
import shuttle.client.exports.Exporter

internal class ProgramBuilderImpl<Api>(
    private val scope: BlockScopeImpl,
    private val exporter: Exporter,
    override val api: Api,
) : ProgramBuilder<Api>,
    BlockScope by scope {

    ///////////////////////////////////////////////////////////////////////////
    // Export
    ///////////////////////////////////////////////////////////////////////////

    override fun <T> Reference.Output<T>.Export(): Export<T> {
        TODO("Not yet implemented")
    }

    override fun BooleanReference.Export(): Export<Boolean> {
        TODO("Not yet implemented")
    }

    override fun ByteReference.Export(): Export<Byte> {
        TODO("Not yet implemented")
    }

    override fun ShortReference.Export(): Export<Short> {
        TODO("Not yet implemented")
    }

    override fun IntReference.Export(): Export<Int> {
        TODO("Not yet implemented")
    }

    override fun LongReference.Export(): Export<Long> {
        TODO("Not yet implemented")
    }

    override fun FloatReference.Export(): Export<Float> {
        TODO("Not yet implemented")
    }

    override fun DoubleReference.Export(): Export<Double> {
        TODO("Not yet implemented")
    }

    override fun StringReference.Export(): Export<String> {
        TODO("Not yet implemented")
    }

    override fun NullableStringReference.Export(): Export<String?> {
        TODO("Not yet implemented")
    }

    override fun ByteArrayReference.Export(): Export<ByteArray> {
        TODO("Not yet implemented")
    }
}