package shuttle.client.fault

public fun interface FaultReconstructor<Model> {

    public fun reconstruct(model: Model, cause: Throwable?): Throwable
}
