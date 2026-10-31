package shuttle.client.fault

import shuttle.adapter.ExportAdapter
import shuttle.adapter.ExportDescriptor
import shuttle.client.field.decodeLeaves
import shuttle.codec.Decoder
import kotlin.reflect.KClass

internal sealed class CatchableImpl<Model : Any, Export>(
    val name: String,
    val signature: Long,
    val namespace: Short,
    val identifier: Short,
    val model: KClass<Model>,
    // The model of the parent fault, in the same service or in the core service.
    val parent: KClass<*>?
) : Catchable<Model, Export> {

    // Describes the fields a catch reads.
    abstract val exportDescriptor: ExportDescriptor<Export>

    // A fault the server sends, which the client rebuilds.
    class Concrete<Model : Any, Export>(
        name: String,
        signature: Long,
        namespace: Short,
        identifier: Short,
        model: KClass<Model>,
        parent: KClass<*>?,
        val exportAdapter: ExportAdapter<Export, Model>,
        private val reconstructor: FaultReconstructor<Model>
    ) : CatchableImpl<Model, Export>(name, signature, namespace, identifier, model, parent),
        ConcreteCatchable<Model, Export> {

        override val exportDescriptor: ExportDescriptor<Export>
            get() = exportAdapter

        fun reconstruct(scope: Decoder.Scope, cause: () -> Throwable?): Throwable {
            val model = exportAdapter.decodeLeaves(scope)
            return reconstructor.reconstruct(model, cause())
        }
    }

    // A group of faults, only caught.
    class Abstract<Model : Any, Export>(
        name: String,
        signature: Long,
        namespace: Short,
        identifier: Short,
        model: KClass<Model>,
        parent: KClass<*>?,
        override val exportDescriptor: ExportDescriptor<Export>
    ) : CatchableImpl<Model, Export>(name, signature, namespace, identifier, model, parent)

    companion object {

        val <M, T> Catchable<M, T>.impl: CatchableImpl<*, T>
            get() = when (this) {
                is CatchableImpl<*, T> -> this
            }

        val <M, T> ConcreteCatchable<M, T>.impl: Concrete<*, T>
            get() = when (this) {
                is Concrete<*, T> -> this
            }
    }
}
