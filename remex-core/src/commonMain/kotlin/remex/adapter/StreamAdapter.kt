package remex.adapter

import kotlin.reflect.KProperty1
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import remex.annotation.RemexGeneratedApi
import remex.reference.ArrayReference
import remex.reference.FlowCollectorReference
import remex.reference.FlowReference
import remex.reference.ListReference
import remex.reference.MapReference
import remex.reference.Reference
import remex.reference.SetReference

/**
 * Adapts a nullable stream or collection of a function input, behind its presence, from the
 * adapter of its elements. Remex uses it like the companion of a nullable model.
 *
 * A collection comes whole.
 */
@RemexGeneratedApi
public class StreamAdapter<Value, Stream : Reference> private constructor(
    private val import: Importer<Value>.(self: KProperty1<Value, Value>) -> Stream
) : ImportAdapter<Value, Stream>, Descriptor<Stream> {

    override fun Importer<Value>.create(): Stream = import(self())

    override fun DescriptorScope<Stream>.describe() {
        property(self())
    }

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    public companion object {

        /**
         * Returns the adapter of a flow whose elements [element] adapts.
         */
        public fun <T, I> flow(
            element: ImportAdapter<T, I>
        ): StreamAdapter<Flow<T>, FlowReference<I>> = StreamAdapter { self ->
            importFlow(self, element)
        }

        /**
         * Returns the adapter of a list whose elements [element] adapts.
         */
        public fun <T, I> list(
            element: ImportAdapter<T, I>
        ): StreamAdapter<List<T>, ListReference<I>> = StreamAdapter { self ->
            importList(self, element)
        }

        /**
         * Returns the adapter of a set whose elements [element] adapts.
         */
        public fun <T, I> set(
            element: ImportAdapter<T, I>
        ): StreamAdapter<Set<T>, SetReference<I>> = StreamAdapter { self ->
            importSet(self, element)
        }

        /**
         * Returns the adapter of a map whose keys [key] adapts and whose values [value] adapts.
         */
        public fun <K, V, KI, VI> map(
            key: ImportAdapter<K, KI>,
            value: ImportAdapter<V, VI>
        ): StreamAdapter<Map<K, V>, MapReference<KI, VI>> = StreamAdapter { self ->
            importMap(self, key, value)
        }

        /**
         * Returns the adapter of an array whose elements [element] adapts.
         */
        public fun <T, I> array(
            element: ImportAdapter<T, I>
        ): StreamAdapter<Array<T>, ArrayReference<I>> = StreamAdapter { self ->
            importArray(self, element)
        }

        /**
         * Returns the adapter of a primitive array, like an `IntArray`, read through [elements]
         * as the list of its elements, which [element] adapts.
         */
        public fun <P, T, I> primitiveArray(
            elements: (P) -> List<T>,
            element: ImportAdapter<T, I>
        ): StreamAdapter<P, ArrayReference<I>> = StreamAdapter { self ->
            importPrimitiveArray(self, elements, element)
        }

        /**
         * Returns the adapter of a flow collector whose elements [element] adapts.
         */
        public fun <T, E> collector(
            element: ExportAdapter<E, T>
        ): StreamAdapter<FlowCollector<T>, FlowCollectorReference<E>> = StreamAdapter { self ->
            importFlowCollector(self, element)
        }
    }
}
