package shuttle.client.invocable

import shuttle.client.reference.RegularExportMapper

public interface ExceptionHandler<Export : Any, Output : Any> {

    public fun createMapper(): RegularExportMapper<Export, Output>

    public fun createException(
        export: Export,
        stackTrace: String
    ): Throwable
}