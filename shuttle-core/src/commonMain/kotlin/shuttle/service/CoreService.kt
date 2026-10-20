package shuttle.service

import shuttle.annotation.Fault
import shuttle.annotation.Service
import shuttle.model.ThrowableModel

@Service(
    id = "shuttle.builtin.CoreService",
    functions = [],
    faults = [
        Fault("kotlin.Throwable", ThrowableModel::class),
        Fault("kotlin.Error", ThrowableModel::class),
        Fault("kotlin.AssertionError", ThrowableModel::class),
        Fault("kotlin.NotImplementedError", ThrowableModel::class),
        Fault("kotlin.Exception", ThrowableModel::class),
        Fault("kotlin.RuntimeException", ThrowableModel::class),
        Fault("kotlin.ArithmeticException", ThrowableModel::class),
        Fault("kotlin.ClassCastException", ThrowableModel::class),
        Fault("kotlin.ConcurrentModificationException", ThrowableModel::class),
        Fault("kotlin.IllegalArgumentException", ThrowableModel::class),
        Fault("kotlin.NumberFormatException", ThrowableModel::class),
        Fault("kotlin.IllegalStateException", ThrowableModel::class),
        Fault("kotlin.IndexOutOfBoundsException", ThrowableModel::class),
        Fault("kotlin.NoSuchElementException", ThrowableModel::class),
        Fault("kotlin.NullPointerException", ThrowableModel::class),
        Fault("kotlin.UnsupportedOperationException", ThrowableModel::class),
        Fault("kotlin.text.CharacterCodingException", ThrowableModel::class),
    ]
)
public interface CoreService