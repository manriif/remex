package shuttle.client.proxy

public interface ExceptionHandler<Exports : Any> {

    public fun createException(
        exports: Exports,
        stackTrace: String
    ): Throwable
}