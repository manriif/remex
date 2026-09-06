package shuttle.client.function

import shuttle.client.exports.Exporter
import shuttle.client.exports.NamedExport
import shuttle.closeable.UnsafeCloseableScope
import shuttle.codec.Decoder

internal typealias FunctionExporter<Output> = Exporter<List<NamedExport<*>>, Output>

internal val UnitFunctionExporter = FunctionExporter { check(it.isEmpty()) }

internal class DecodingFunctionExporter<Output>(private val decoder: Decoder<Output>) :
    FunctionExporter<Output> {

    override fun Exporter.Scope.export(export: List<NamedExport<*>>): Output = decoder.run {
        DecoderScope(this@export, export).use { scope ->
            scope.decode()
        }
    }

    private class DecoderScope(
        private val exportScope: Exporter.Scope,
        private val exports: List<NamedExport<*>>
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
                "For reference ${export.name}, expected to decode a value of type " +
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