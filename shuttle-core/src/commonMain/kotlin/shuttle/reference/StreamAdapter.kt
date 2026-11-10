package shuttle.reference

import kotlin.reflect.KProperty1
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import shuttle.adapter.Descriptor
import shuttle.adapter.DescriptorScope
import shuttle.adapter.ExportAdapter
import shuttle.adapter.ImportAdapter
import shuttle.adapter.Importer
import shuttle.adapter.self

// Adapts a nullable stream or collection of a function input, behind its presence, from the
// adapter of its elements. Shuttle uses it like the companion of a nullable model.
// A collection comes whole.
public class StreamAdapter<Value, Stream : Reference> private constructor(
    private val import: Importer<Value>.(self: KProperty1<Value, Value>) -> Stream
) : ImportAdapter<Value, Stream>, Descriptor<Stream> {

    override fun Importer<Value>.create(): Stream = import(self())

    override fun DescriptorScope<Stream>.describe() {
        property(self())
    }

    public companion object {

        public fun <T, I> flow(
            element: ImportAdapter<T, I>
        ): StreamAdapter<Flow<T>, FlowReference<I>> = StreamAdapter { self ->
            importFlow(self, element)
        }

        public fun <T, I> list(
            element: ImportAdapter<T, I>
        ): StreamAdapter<List<T>, ListReference<I>> = StreamAdapter { self ->
            importList(self, element)
        }

        public fun <T, I> set(
            element: ImportAdapter<T, I>
        ): StreamAdapter<Set<T>, SetReference<I>> = StreamAdapter { self ->
            importSet(self, element)
        }

        public fun <K, V, KI, VI> map(
            key: ImportAdapter<K, KI>,
            value: ImportAdapter<V, VI>
        ): StreamAdapter<Map<K, V>, MapReference<KI, VI>> = StreamAdapter { self ->
            importMap(self, key, value)
        }

        public fun <T, I> array(
            element: ImportAdapter<T, I>
        ): StreamAdapter<Array<T>, ArrayReference<I>> = StreamAdapter { self ->
            importArray(self, element)
        }

        public fun <P, T, I> primitiveArray(
            elements: (P) -> List<T>,
            element: ImportAdapter<T, I>
        ): StreamAdapter<P, ArrayReference<I>> = StreamAdapter { self ->
            importPrimitiveArray(self, elements, element)
        }

        public fun <T, E> collector(
            element: ExportAdapter<E, T>
        ): StreamAdapter<FlowCollector<T>, FlowCollectorReference<E>> = StreamAdapter { self ->
            importFlowCollector(self, element)
        }
    }
}

// The value itself, for a type parameter that has no property reference of its own.
@Suppress("UNCHECKED_CAST")
private fun <T> self(): KProperty1<T, T> = Any?::self as KProperty1<T, T>
