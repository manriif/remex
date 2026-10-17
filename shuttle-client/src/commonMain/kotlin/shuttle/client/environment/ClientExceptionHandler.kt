package shuttle.client.environment

public interface ClientExceptionHandler<Exports : Any> {

    public fun createException(
        exports: Exports,
        stackTrace: String
    ): Throwable
}