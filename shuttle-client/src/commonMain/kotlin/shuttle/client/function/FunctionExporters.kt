package shuttle.client.function

import shuttle.client.export.Export
import shuttle.client.export.Exporter
import shuttle.codec.Decoder

internal typealias FunctionExporter<Output> = Exporter<List<Export<*>>, Output>

internal val UnitFunctionExporter = FunctionExporter { check(it.isEmpty()) }

internal class DecodingFunctionExporter<Output>(private val decoder: Decoder<Output>) :
    FunctionExporter<Output> {

    override fun Exporter.Scope.export(export: List<Export<*>>): Output {
        val scope = DecoderScope(export)
    }

    private class DecoderScope(
        private val exports: List<Export<*>>,
        private val scope: Exporter.Scope
    ) : Decoder.Scope {

        private var nextIndex = 0

        private inline fun <T> decode() = scope.run {
            check(nextIndex)
            val export = exports[nextIndex++]

        }

        override fun decodeBoolean(): Boolean {
            TODO("Not yet implemented")
        }

        override fun decodeByte(): Byte {
            TODO("Not yet implemented")
        }

        override fun decodeShort(): Short {
            TODO("Not yet implemented")
        }

        override fun decodeInt(): Int {
            TODO("Not yet implemented")
        }

        override fun decodeLong(): Long {
            TODO("Not yet implemented")
        }

        override fun decodeFloat(): Float {
            TODO("Not yet implemented")
        }

        override fun decodeDouble(): Double {
            TODO("Not yet implemented")
        }

        override fun decodeChar(): Char {
            TODO("Not yet implemented")
        }

        override fun decodeString(): String? {
            TODO("Not yet implemented")
        }

        override fun decodeByteArray(): ByteArray {
            TODO("Not yet implemented")
        }
    }
}