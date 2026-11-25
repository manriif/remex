package remex.client.fault

import remex.annotation.RemexGeneratedApi

@RemexGeneratedApi
public fun interface FaultReconstructor<Model> {

    public fun reconstruct(model: Model, cause: Throwable?): Throwable
}
