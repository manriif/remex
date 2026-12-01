package remex.client.fault

import remex.annotation.RemexGeneratedApi

/**
 * Rebuilds the Kotlin throwable of a fault that the client receives.
 *
 * @param Model the type of the fault
 */
@RemexGeneratedApi
public fun interface FaultReconstructor<Model> {

    /**
     * Rebuilds the Kotlin throwable of the fault [model], with its [cause].
     */
    public fun reconstruct(model: Model, cause: Throwable?): Throwable
}
