package remex.client.fault

import remex.annotation.RemexGeneratedApi

/**
 * Rebuilds the Kotlin throwable of a fault that the client receives, which a failed call then
 * throws. The generated stub of the service provides it.
 *
 * @param Model the model of the fault
 */
@RemexGeneratedApi
public fun interface FaultReconstructor<Model> {

    /**
     * Rebuilds the Kotlin throwable of the fault [model], with its [cause].
     */
    public fun reconstruct(model: Model, cause: Throwable?): Throwable
}
