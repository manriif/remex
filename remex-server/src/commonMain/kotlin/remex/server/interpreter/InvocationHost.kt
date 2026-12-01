package remex.server.interpreter

import kotlinx.coroutines.Job
import remex.internal.session.Leaf
import remex.server.adapter.ResourceArgumentReader
import remex.server.composite.CompositeOrder
import remex.server.fault.BoundFaults
import remex.server.fault.RegisteredFault
import remex.server.function.ServerFunction
import remex.transport.Writer

/**
 * What an invocation reaches outside its program.
 */
internal interface InvocationHost {

    /**
     * The concrete faults the session bound to its instances of the services.
     */
    val faults: BoundFaults

    /**
     * How the client declares the enums, the sealed hierarchies and the models that cross.
     */
    val tables: SessionTables

    /**
     * Whether the invocation ended. A lambda it passed then runs as an event, and the client no
     * longer answers its requests.
     */
    val ended: Boolean

    /**
     * Whether the session ended, which expires the lambdas of its programs.
     */
    val expired: Boolean

    /**
     * The job of the session, below which an event run in place leaves its tasks. The end of the
     * session cancels and awaits them.
     */
    val session: Job

    /**
     * The input of the local, which the client sent with the invocation.
     */
    fun import(index: Short): RuntimeValue

    suspend fun echo(message: String)

    fun function(namespace: Short, identifier: Short): ServerFunction

    fun fault(namespace: Short, identifier: Short): RegisteredFault<*>

    /**
     * The text of a composite one of the services declares, read from its transfer.
     */
    fun compositeText(key: Long): (ResourceArgumentReader) -> String

    /**
     * The order of a composite of a comparable type one of the services declares.
     */
    fun compositeOrder(key: Long): CompositeOrder<*>

    /**
     * The most specific fault that fits, among those of the namespace and of the stdlib service.
     */
    fun match(throwable: Throwable, namespace: Short?): FaultMatch

    /**
     * The nearest concrete fault the client knows, from the matched one up, with its leaves.
     */
    fun encode(writer: Writer, match: FaultMatch, invocation: Invocation)

    /**
     * A flow of the client, whose elements the collection reads.
     */
    suspend fun open(collection: Long, source: FlowSource.Client): ClientElements

    suspend fun close(collection: Long)

    /**
     * The session keeps a resource an element holds, the client receives its id.
     * A failing client collector fails here with its fault.
     */
    suspend fun emit(collector: Short, leaves: List<RuntimeValue>)

    /**
     * The value of a leaf the client sent, a resource by its id included.
     */
    fun value(leaf: Leaf?): RuntimeValue

    /**
     * A resource closed by the program, which the session may keep.
     */
    fun forget(resource: AutoCloseable)

    /**
     * Sends a call of a callback of the client with its values, then waits for its reply.
     */
    suspend fun callback(index: Short, values: List<RuntimeValue>): CallbackReply

    /**
     * Closes the resources an event created and nothing kept.
     */
    fun closeUnkept(resources: List<AutoCloseable>)
}
