package shuttle.server.fault

import shuttle.server.adapter.ArgumentReader
import shuttle.server.adapter.ResultWriter
import shuttle.server.interpreter.RuntimeValue
import shuttle.server.interpreter.StackResultWriter
import shuttle.server.service.ServiceComponent
import kotlin.reflect.KClass
import kotlin.reflect.cast

// A service fault: the model of a matching throwable, written as the fault leaves.
// Faults form a tree through their parents, like Kotlin exceptions through their superclasses.
internal sealed class ServerFault<Model : Any>(
    // The id of the service declaring it.
    val service: String,
    override val name: String,
    override val signature: Long,
    val model: KClass<Model>,
    // The model of the parent fault, in the same service or in the core service.
    val parentModel: KClass<*>?,
    val write: (model: Model, results: ResultWriter) -> Unit
) : ServiceComponent {

    // Resolved once the service and the core service are registered.
    var parent: ServerFault<*>? = null

    val depth: Int by lazy { generateSequence(parent) { it.parent }.count() }

    // Whether this fault is the other one or one of its descendants.
    fun isA(other: ServerFault<*>): Boolean =
        generateSequence<ServerFault<*>>(this) { it.parent }.any { it === other }

    // The leaves of a model of this fault or of a descendant.
    @Suppress("UNCHECKED_CAST")
    fun leaves(model: Any): List<RuntimeValue.LeafValue> {
        val leaves = mutableListOf<RuntimeValue.LeafValue>()
        write(model as Model, StackResultWriter(leaves))
        return leaves
    }

    ///////////////////////////////////////////////////////////////////////////
    // Kinds
    ///////////////////////////////////////////////////////////////////////////

    // A fault programs create and the server sends.
    class Concrete<Model : Any>(
        service: String,
        name: String,
        signature: Long,
        model: KClass<Model>,
        parentModel: KClass<*>?,
        write: (model: Model, results: ResultWriter) -> Unit,
        // Builds the model from the leaves a program pops.
        val read: (arguments: ArgumentReader) -> Model,
        // The model of a throwable this fault fits, or null.
        val match: (throwable: Throwable) -> Model?,
        private val reconstruct: (model: Model, cause: Throwable?) -> Throwable
    ) : ServerFault<Model>(service, name, signature, model, parentModel, write) {

        // The throwable of a model of this fault or of a descendant.
        fun rebuild(model: Any, cause: Throwable?): Throwable =
            reconstruct(this.model.cast(model), cause)
    }

    // A group of faults. Programs catch it but it is never created or sent.
    class Abstract<Model : Any>(
        service: String,
        name: String,
        signature: Long,
        model: KClass<Model>,
        parentModel: KClass<*>?,
        write: (model: Model, results: ResultWriter) -> Unit
    ) : ServerFault<Model>(service, name, signature, model, parentModel, write)
}
