package shuttle.server.fault

import shuttle.annotation.ShuttleGeneratedApi
import shuttle.server.adapter.ArgumentReader
import shuttle.server.adapter.ResultWriter
import kotlin.reflect.KClass

@ShuttleGeneratedApi
public interface ServerFaultRegistrar {

    // The matcher gives null for a throwable the fault does not fit.
    // The reconstruction gives the throwable a function sees when a stream it reads fails with
    // the fault.
    public fun <Model : Any> create(
        name: String,
        signature: Long,
        model: KClass<Model>,
        parent: KClass<*>?,
        read: (arguments: ArgumentReader) -> Model,
        write: (model: Model, results: ResultWriter) -> Unit,
        match: (throwable: Throwable) -> Model?,
        reconstruct: (model: Model, cause: Throwable?) -> Throwable
    )

    // An abstract fault is caught but never created or sent, so it is neither read, matched nor
    // rebuilt.
    public fun <Model : Any> createAbstract(
        name: String,
        signature: Long,
        model: KClass<Model>,
        parent: KClass<*>?,
        write: (model: Model, results: ResultWriter) -> Unit
    )
}
