package shuttle.service

import shuttle.annotation.Fault
import shuttle.annotation.Function
import shuttle.annotation.Service
import shuttle.model.IntModel
import shuttle.model.ThrowableModel

@Service(
    id = "shuttle.builtin.CoreService",
    functions = [
        Function("self", IntModel::class, IntModel::class),
    ],
    faults = [
        Fault("throwable", ThrowableModel::class),
        Fault("error", ThrowableModel::class),
        Fault("assertionError", ThrowableModel::class),
        Fault("notImplementedError", ThrowableModel::class),
        Fault("exception", ThrowableModel::class),
        Fault("runtimeException", ThrowableModel::class),
        Fault("arithmeticException", ThrowableModel::class),
        Fault("classCastException", ThrowableModel::class),
        Fault("concurrentModificationException", ThrowableModel::class),
        Fault("illegalArgumentException", ThrowableModel::class),
        Fault("numberFormatException", ThrowableModel::class),
        Fault("illegalStateException", ThrowableModel::class),
        Fault("indexOutOfBoundsException", ThrowableModel::class),
        Fault("noSuchElementException", ThrowableModel::class),
        Fault("nullPointerException", ThrowableModel::class),
        Fault("unsupportedOperationException", ThrowableModel::class),
        Fault("characterCodingException", ThrowableModel::class),
    ]
)
public interface CoreService