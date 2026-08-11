package shuttle.client.invocable

import shuttle.client.reference.RegularExportMapper

public interface ExceptionHandler<Exports : Any, Outputs : Any> {

    public fun createMapper(): RegularExportMapper<Exports, Outputs>

    public fun createException(
        exports: Exports,
        stackTrace: String
    ): Throwable
}