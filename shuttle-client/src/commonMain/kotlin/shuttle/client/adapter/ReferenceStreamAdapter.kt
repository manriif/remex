package shuttle.client.adapter

import shuttle.reference.MapReference
import kotlin.reflect.KProperty1
import kotlinx.coroutines.flow.Flow
import shuttle.adapter.self
import shuttle.reference.FlowReference
import shuttle.reference.ArrayReference
import shuttle.reference.ListReference
import shuttle.reference.SetReference

// Adapts a nullable stream or collection of a program input, behind its presence, from the
// adapter of its elements. Shuttle uses it like the companion of a nullable model.
// A flow collector takes the export adapter of its elements, so it uses StreamAdapter.
public class ReferenceStreamAdapter<Value, Stream> private constructor(
    private val import: ReferenceImporter<Value>.(self: KProperty1<Value, Value>) -> Stream
) : ReferenceImportAdapter<Value, Stream> {

    override fun ReferenceImporter<Value>.create(): Stream = import(self())

    public companion object {

        public fun <T, I> flow(
            element: ReferenceImportAdapter<T, I>
        ): ReferenceStreamAdapter<Flow<T>, FlowReference<I>> = ReferenceStreamAdapter { self ->
            importFlow(self, element)
        }

        public fun <T, I> list(
            element: ReferenceImportAdapter<T, I>
        ): ReferenceStreamAdapter<List<T>, ListReference<I>> = ReferenceStreamAdapter { self ->
            importList(self, element)
        }

        public fun <T, I> set(
            element: ReferenceImportAdapter<T, I>
        ): ReferenceStreamAdapter<Set<T>, SetReference<I>> = ReferenceStreamAdapter { self ->
            importSet(self, element)
        }

        public fun <K, V, KI, VI> map(
            key: ReferenceImportAdapter<K, KI>,
            value: ReferenceImportAdapter<V, VI>
        ): ReferenceStreamAdapter<Map<K, V>, MapReference<KI, VI>> =
            ReferenceStreamAdapter { self -> importMap(self, key, value) }

        public fun <T, I> array(
            element: ReferenceImportAdapter<T, I>
        ): ReferenceStreamAdapter<Array<T>, ArrayReference<I>> = ReferenceStreamAdapter { self ->
            importArray(self, element)
        }
    }
}

// The value itself, for a type parameter that has no property reference of its own.
@Suppress("UNCHECKED_CAST")
private fun <T> self(): KProperty1<T, T> = Any?::self as KProperty1<T, T>
