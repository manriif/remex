package shuttle.client.function

public interface ExceptionHandler<Exports : Any> {

    public fun createException(
        exports: Exports,
        stackTrace: String
    ): Throwable
}