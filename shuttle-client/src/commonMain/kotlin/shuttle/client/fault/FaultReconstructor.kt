package shuttle.client.fault

import shuttle.annotation.ShuttleGeneratedApi

@ShuttleGeneratedApi
public fun interface FaultReconstructor<Model> {

    public fun reconstruct(model: Model, cause: Throwable?): Throwable
}
