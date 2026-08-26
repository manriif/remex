package shuttle.client.reference

import shuttle.codec.Decoder
import shuttle.codec.Encoder
import kotlin.reflect.KMutableProperty1
import kotlin.reflect.KProperty1

internal fun interface ValueResolver<Parent, Child> {

    fun resolve(parent: Parent): Child

    companion object {

        private val Identity = ValueResolver<Any?, Any?> { it }

        @Suppress("UNCHECKED_CAST")
        fun <Value> identity(): ValueResolver<Value, Value> {
            return Identity as ValueResolver<Value, Value>
        }
    }
}

///////////////////////////////////////////////////////////////////////////
// Imports
///////////////////////////////////////////////////////////////////////////

internal fun interface ImportGetter<Imports, T> {

    fun get(imports: Imports): T

    class Property<Imports, Parent, T>(
        private val resolver: ValueResolver<Imports, Parent>,
        private val property: KProperty1<Parent, T>
    ) : ImportGetter<Imports, T> {

        override fun get(imports: Imports): T = property.get(resolver.resolve(imports))
    }
}


internal class ImportResolver<Imports, T>(
    private val reader: ImportGetter<Imports, T>,
    private val encoder: Encoder<T>
) {

    fun Encoder.Scope.encode(imports: Imports) {
        with(encoder) {
            encode(reader.get(imports))
        }
    }
}

///////////////////////////////////////////////////////////////////////////
// Exports
///////////////////////////////////////////////////////////////////////////

internal fun interface ExportSetter<Exports, T> {

    fun set(exports: Exports, value: T)

    class Property<Exports, Parent, T>(
        private val resolver: ValueResolver<Exports, Parent>,
        private val property: KMutableProperty1<Parent, T>
    ) : ExportSetter<Exports, T> {

        override fun set(exports: Exports, value: T) {
            property.set(resolver.resolve(exports), value)
        }
    }

    companion object {

        private val Empty = ExportSetter<Any?, Any?> { _, _ -> }

        @Suppress("UNCHECKED_CAST")
        fun <Imports> empty(): ExportSetter<Imports, Imports> {
            return Empty as ExportSetter<Imports, Imports>
        }
    }
}

internal class ExportResolver<Exports, T>(
    private val writer: ExportSetter<Exports, T>,
    private val decoder: Decoder<T>
) {

    fun Decoder.Scope.decode(exports: Exports) {
        writer.set(exports, with(decoder) {
            decode()
        })
    }
}