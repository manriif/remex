package shuttle.service

import shuttle.annotation.Fault
import shuttle.annotation.Function
import shuttle.annotation.Service
import shuttle.model.NullableStringModel

@Service(
    id = "shuttle.builtin.CoreService",
    functions = [
        Function("self", Int::class, Int::class),
    ],
    faults = [
        Fault("throwable", NullableStringModel::class),
        Fault("error", NullableStringModel::class),
        Fault("assertionError", NullableStringModel::class),
        Fault("notImplementedError", NullableStringModel::class),
        Fault("exception", NullableStringModel::class),
        Fault("runtimeException", NullableStringModel::class),
        Fault("arithmeticException", NullableStringModel::class),
        Fault("classCastException", NullableStringModel::class),
        Fault("concurrentModificationException", NullableStringModel::class),
        Fault("illegalArgumentException", NullableStringModel::class),
        Fault("numberFormatException", NullableStringModel::class),
        Fault("illegalStateException", NullableStringModel::class),
        Fault("indexOutOfBoundsException", NullableStringModel::class),
        Fault("noSuchElementException", NullableStringModel::class),
        Fault("nullPointerException", NullableStringModel::class),
        Fault("unsupportedOperationException", NullableStringModel::class),
        Fault("characterCodingException", NullableStringModel::class),
    ]
)
public interface CoreService