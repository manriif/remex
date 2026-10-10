package shuttle.client.function

import shuttle.client.exports.ExportAdapter
import shuttle.client.exports.LabelledExport
import shuttle.closeable.UnsafeCloseableScope
import shuttle.codec.Decoder

internal typealias FunctionExportMapper<Output> = ExportAdapter<List<LabelledExport<*>>, Output>

internal val UnitFunctionExporter = object = FunctionExportMapper { check(it.isEmpty()) }

internal class DecodingFunctionExportAdapter<Output>(private val decoder: Decoder<Output>) :
    FunctionExportMapper<Output> {

    override fun ExportAdapter.Scope.convert(export: List<LabelledExport<*>>): Output = decoder.run {
        DecoderScope(this@convert, export).use { scope ->
            scope.decode()
        }
    }

    private class DecoderScope(
        private val exportScope: ExportAdapter.Scope,
        private val exports: List<LabelledExport<*>>
    ) : Decoder.Scope,
        UnsafeCloseableScope() {

        private var nextIndex = 0

        private inline fun <reified T> decodeNextValue(): T {
            if (nextIndex !in exports.indices) {
                throw IndexOutOfBoundsException(
                    "Index out of bounds: $nextIndex > ${exports.lastIndex}"
                )
            }

            val export = exports[nextIndex++]
            val value = exportScope.run { export.value }

            check(value is T) {
                "For reference ${export.label}, expected to decode a value of type " +
                        "${T::class.simpleName} but got a value of type " +
                        (value?.let { it::class.simpleName } ?: "<null>")
            }

            return value
        }

        override fun decodeBoolean(): Boolean = decodeNextValue()

        override fun decodeByte(): Byte = decodeNextValue()

        override fun decodeShort(): Short = decodeNextValue()

        override fun decodeInt(): Int = decodeNextValue()

        override fun decodeLong(): Long = decodeNextValue()

        override fun decodeFloat(): Float = decodeNextValue()

        override fun decodeDouble(): Double = decodeNextValue()

        override fun decodeChar(): Char = decodeNextValue()

        override fun decodeString(): String? = decodeNextValue()

        override fun decodeByteArray(): ByteArray = decodeNextValue()
    }
}