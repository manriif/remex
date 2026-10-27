package shuttle.service

import shuttle.annotation.Fault
import shuttle.annotation.Service
import shuttle.model.ThrowableModel

// The server matches the first fault that fits, like catch clauses.
// So the most specific faults come first.
@Service(
    id = "shuttle.builtin.CoreService",
    faults = [
        Fault("numberFormatException", ThrowableModel::class),
        Fault("illegalArgumentException", ThrowableModel::class),
        Fault("arithmeticException", ThrowableModel::class),
        Fault("classCastException", ThrowableModel::class),
        Fault("concurrentModificationException", ThrowableModel::class),
        Fault("indexOutOfBoundsException", ThrowableModel::class),
        Fault("noSuchElementException", ThrowableModel::class),
        Fault("nullPointerException", ThrowableModel::class),
        Fault("unsupportedOperationException", ThrowableModel::class),
        Fault("illegalStateException", ThrowableModel::class),
        Fault("runtimeException", ThrowableModel::class),
        Fault("characterCodingException", ThrowableModel::class),
        Fault("exception", ThrowableModel::class),
        Fault("assertionError", ThrowableModel::class),
        Fault("notImplementedError", ThrowableModel::class),
        Fault("error", ThrowableModel::class),
        Fault("throwable", ThrowableModel::class),
    ]
)
public interface CoreService
