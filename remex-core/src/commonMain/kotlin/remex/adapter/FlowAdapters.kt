package remex.adapter

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import remex.annotation.RemexGeneratedApi
import remex.reference.FlowCollectorReference
import remex.reference.FlowReference

/**
 * Adapts a flow, from the adapter of its elements. A flow crosses as its elements go.
 *
 * @property element the adapter of the elements
 */
@RemexGeneratedApi
public class FlowAdapter<T, R>(public val element: Adapter<T, R>) :
    LeafAdapter<Flow<T>, FlowReference<R>> {

    private val reader = element.reader()
    private val writer = element.writer()

    override fun LeafReader.read(): Flow<T> = readFlow(reader)

    override fun LeafWriter.write(value: Flow<T>) {
        writeFlow(value, writer)
    }

    override fun Leaves.absent() {
        absentFlow()
    }

    override fun equals(other: Any?): Boolean =
        other is FlowAdapter<*, *> && other.element == element

    override fun hashCode(): Int = 31 * element.hashCode() + 6
}

/**
 * Adapts a flow collector, from the adapter of the elements that it takes.
 *
 * @property element the adapter of the elements
 */
@RemexGeneratedApi
public class CollectorAdapter<T, R>(public val element: Adapter<T, R>) :
    LeafAdapter<FlowCollector<T>, FlowCollectorReference<R>> {

    private val reader = element.reader()
    private val writer = element.writer()

    override fun LeafReader.read(): FlowCollector<T> = readFlowCollector(writer)

    override fun LeafWriter.write(value: FlowCollector<T>) {
        writeFlowCollector(value, reader)
    }

    override fun Leaves.absent() {
        absentFlowCollector()
    }

    override fun equals(other: Any?): Boolean =
        other is CollectorAdapter<*, *> && other.element == element

    override fun hashCode(): Int = 31 * element.hashCode() + 7
}
