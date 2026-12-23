package remex.server.fault

import kotlin.reflect.cast

/**
 * How a session matches and rebuilds the throwables of a concrete fault, through its instance of
 * the service declaring it.
 */
internal class FaultBinding<Model : Any, S>(
    private val fault: RegisteredFault.Concrete<Model>,
    private val match: (service: S, throwable: Throwable) -> Model?,
    private val reconstruct: (service: S, model: Model, cause: Throwable?) -> Throwable
) {

    fun bind(service: S): BoundFault = BoundFault(
        fault = fault,
        match = { match(service, it) },
        rebuild = { model, cause ->
            reconstruct(service, fault.model.cast(model), cause)
        }
    )
}

/**
 * A concrete fault bound to the instance of a session. It gives the model of a throwable it fits,
 * or null, and the throwable of a model of it or of a descendant.
 */
internal class BoundFault(
    val fault: RegisteredFault.Concrete<*>,
    val match: (throwable: Throwable) -> Any?,
    val rebuild: (model: Any, cause: Throwable?) -> Throwable
)

/**
 * The concrete faults a session bound.
 */
internal class BoundFaults(faults: List<BoundFault>) {

    private val byFault: Map<RegisteredFault<*>, BoundFault> = faults.associateBy { it.fault }

    fun of(fault: RegisteredFault<*>): BoundFault? = byFault[fault]
}
