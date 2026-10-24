package shuttle.client.service

import shuttle.annotation.ClientService
import shuttle.model.ThrowableModel
import shuttle.service.ByteArrayService
import shuttle.service.CharService
import shuttle.service.CoreService
import shuttle.service.DoubleService
import shuttle.service.FloatService
import shuttle.service.IntService
import shuttle.service.LongService
import shuttle.service.StringService
import kotlin.text.CharacterCodingException

// Every builtin client service is injected into every environment.

@ClientService(CoreService::class)
public abstract class CoreClientService {

    override fun throwable(model: ThrowableModel, cause: Throwable?): Throwable =
        Throwable(model.message, cause)

    override fun error(model: ThrowableModel, cause: Throwable?): Throwable =
        Error(model.message, cause)

    override fun assertionError(model: ThrowableModel, cause: Throwable?): Throwable =
        AssertionError(model.message, cause)

    override fun notImplementedError(model: ThrowableModel, cause: Throwable?): Throwable =
        NotImplementedError(model.message ?: "An operation is not implemented.")

    override fun exception(model: ThrowableModel, cause: Throwable?): Throwable =
        Exception(model.message, cause)

    override fun runtimeException(model: ThrowableModel, cause: Throwable?): Throwable =
        RuntimeException(model.message, cause)

    override fun arithmeticException(model: ThrowableModel, cause: Throwable?): Throwable =
        ArithmeticException(model.message)

    override fun classCastException(model: ThrowableModel, cause: Throwable?): Throwable =
        ClassCastException(model.message)

    override fun concurrentModificationException(
        model: ThrowableModel,
        cause: Throwable?
    ): Throwable = ConcurrentModificationException(model.message, cause)

    override fun illegalArgumentException(model: ThrowableModel, cause: Throwable?): Throwable =
        IllegalArgumentException(model.message, cause)

    override fun numberFormatException(model: ThrowableModel, cause: Throwable?): Throwable =
        NumberFormatException(model.message)

    override fun illegalStateException(model: ThrowableModel, cause: Throwable?): Throwable =
        IllegalStateException(model.message, cause)

    override fun indexOutOfBoundsException(model: ThrowableModel, cause: Throwable?): Throwable =
        IndexOutOfBoundsException(model.message)

    override fun noSuchElementException(model: ThrowableModel, cause: Throwable?): Throwable =
        NoSuchElementException(model.message)

    override fun nullPointerException(model: ThrowableModel, cause: Throwable?): Throwable =
        NullPointerException(model.message)

    override fun unsupportedOperationException(
        model: ThrowableModel,
        cause: Throwable?
    ): Throwable = UnsupportedOperationException(model.message, cause)

    override fun characterCodingException(model: ThrowableModel, cause: Throwable?): Throwable =
        CharacterCodingException()
}

@ClientService(IntService::class)
public abstract class IntClientService

@ClientService(LongService::class)
public abstract class LongClientService

@ClientService(FloatService::class)
public abstract class FloatClientService

@ClientService(DoubleService::class)
public abstract class DoubleClientService

@ClientService(CharService::class)
public abstract class CharClientService

@ClientService(StringService::class)
public abstract class StringClientService

@ClientService(ByteArrayService::class)
public abstract class ByteArrayClientService