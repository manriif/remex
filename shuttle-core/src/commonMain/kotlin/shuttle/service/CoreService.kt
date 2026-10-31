package shuttle.service

import shuttle.annotation.Service
import shuttle.fault.ArithmeticException
import shuttle.fault.AssertionError
import shuttle.fault.CharacterCodingException
import shuttle.fault.ClassCastException
import shuttle.fault.ConcurrentModificationException
import shuttle.fault.Error
import shuttle.fault.Exception
import shuttle.fault.IllegalArgumentException
import shuttle.fault.IllegalStateException
import shuttle.fault.IndexOutOfBoundsException
import shuttle.fault.NoSuchElementException
import shuttle.fault.NotImplementedError
import shuttle.fault.NullPointerException
import shuttle.fault.NumberFormatException
import shuttle.fault.RuntimeException
import shuttle.fault.Throwable
import shuttle.fault.UnsupportedOperationException

public const val CORE_SERVICE: String = "shuttle.builtin.CoreService"

@Service(
    id = CORE_SERVICE,
    faults = [
        Throwable::class,
        Error::class,
        AssertionError::class,
        NotImplementedError::class,
        Exception::class,
        CharacterCodingException::class,
        RuntimeException::class,
        ArithmeticException::class,
        ClassCastException::class,
        ConcurrentModificationException::class,
        IllegalArgumentException::class,
        NumberFormatException::class,
        IllegalStateException::class,
        IndexOutOfBoundsException::class,
        NoSuchElementException::class,
        NullPointerException::class,
        UnsupportedOperationException::class
    ]
)
public interface CoreService
