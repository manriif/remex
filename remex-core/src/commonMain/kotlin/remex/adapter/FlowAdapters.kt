/**
 * Copyright (C) 2026 Maanrifa Bacar Ali
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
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
