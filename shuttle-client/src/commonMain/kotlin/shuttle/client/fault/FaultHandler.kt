package shuttle.client.fault

public fun interface FaultHandler<Model> {

    public fun handle(model: Model, cause: Throwable?): Nothing
}