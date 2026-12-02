package remex.client.adapter

import remex.reference.MapReference
import kotlin.reflect.KProperty1
import kotlinx.coroutines.flow.Flow
import remex.adapter.self
import remex.reference.FlowReference
import remex.reference.ArrayReference
import remex.reference.ListReference
import remex.reference.SetReference

/**
 * The adapter of a nullable flow or collection in a program input, like a `List<Note>?` field, from
 * the adapter of its elements. The generated adapters use it like the companion of a nullable
 * model.
 */
public class ReferenceStreamAdapter<Value, Stream> private constructor(
    private val import: ReferenceImporter<Value>.(self: KProperty1<Value, Value>) -> Stream
) : ReferenceImportAdapter<Value, Stream> {

    override fun ReferenceImporter<Value>.create(): Stream = import(self())

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    public companion object {

        /**
         * Returns the adapter of a flow whose elements [element] adapts.
         */
        public fun <T, I> flow(
            element: ReferenceImportAdapter<T, I>
        ): ReferenceStreamAdapter<Flow<T>, FlowReference<I>> = ReferenceStreamAdapter { self ->
            importFlow(self, element)
        }

        /**
         * Returns the adapter of a list whose elements [element] adapts.
         */
        public fun <T, I> list(
            element: ReferenceImportAdapter<T, I>
        ): ReferenceStreamAdapter<List<T>, ListReference<I>> = ReferenceStreamAdapter { self ->
            importList(self, element)
        }

        /**
         * Returns the adapter of a set whose elements [element] adapts.
         */
        public fun <T, I> set(
            element: ReferenceImportAdapter<T, I>
        ): ReferenceStreamAdapter<Set<T>, SetReference<I>> = ReferenceStreamAdapter { self ->
            importSet(self, element)
        }

        /**
         * Returns the adapter of a map whose keys [key] adapts and whose values [value] adapts.
         */
        public fun <K, V, KI, VI> map(
            key: ReferenceImportAdapter<K, KI>,
            value: ReferenceImportAdapter<V, VI>
        ): ReferenceStreamAdapter<Map<K, V>, MapReference<KI, VI>> =
            ReferenceStreamAdapter { self -> importMap(self, key, value) }

        /**
         * Returns the adapter of an array whose elements [element] adapts.
         */
        public fun <T, I> array(
            element: ReferenceImportAdapter<T, I>
        ): ReferenceStreamAdapter<Array<T>, ArrayReference<I>> = ReferenceStreamAdapter { self ->
            importArray(self, element)
        }
    }
}
