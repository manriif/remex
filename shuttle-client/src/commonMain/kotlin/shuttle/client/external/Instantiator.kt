package shuttle.client.external

public fun interface Instantiator<Exports> {

    public fun Scope.instantiate(): Exports

    public interface Scope {

        public val <T> Export<T>.value: T
    }
}