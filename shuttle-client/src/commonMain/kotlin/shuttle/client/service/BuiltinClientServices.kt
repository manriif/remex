package shuttle.client.service

import shuttle.annotation.ClientService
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
import shuttle.service.ByteArrayService
import shuttle.service.CharService
import shuttle.service.CoreService
import shuttle.service.DoubleService
import shuttle.service.FloatService
import shuttle.service.IntService
import shuttle.service.LongService
import shuttle.service.StringService

// Every builtin client service is injected into every environment.

@ClientService(CoreService::class)
public abstract class CoreClientService {

    override fun throwable(
        model: Throwable,
        cause: kotlin.Throwable?
    ): kotlin.Throwable = kotlin.Throwable(model.message, cause)

    override fun error(
        model: Error,
        cause: kotlin.Throwable?
    ): kotlin.Error = kotlin.Error(model.message, cause)

    override fun assertionError(
        model: AssertionError,
        cause: kotlin.Throwable?
    ): kotlin.AssertionError = kotlin.AssertionError(model.message, cause)

    override fun notImplementedError(
        model: NotImplementedError,
        cause: kotlin.Throwable?
    ): kotlin.NotImplementedError =
        kotlin.NotImplementedError(model.message ?: "An operation is not implemented.")

    override fun exception(
        model: Exception,
        cause: kotlin.Throwable?
    ): kotlin.Exception = kotlin.Exception(model.message, cause)

    override fun characterCodingException(
        model: CharacterCodingException,
        cause: kotlin.Throwable?
    ): kotlin.text.CharacterCodingException = kotlin.text.CharacterCodingException()

    override fun runtimeException(
        model: RuntimeException,
        cause: kotlin.Throwable?
    ): kotlin.RuntimeException = kotlin.RuntimeException(model.message, cause)

    override fun arithmeticException(
        model: ArithmeticException,
        cause: kotlin.Throwable?
    ): kotlin.ArithmeticException = kotlin.ArithmeticException(model.message)

    override fun classCastException(
        model: ClassCastException,
        cause: kotlin.Throwable?
    ): kotlin.ClassCastException = kotlin.ClassCastException(model.message)

    override fun concurrentModificationException(
        model: ConcurrentModificationException,
        cause: kotlin.Throwable?
    ): kotlin.ConcurrentModificationException =
        kotlin.ConcurrentModificationException(model.message, cause)

    override fun illegalArgumentException(
        model: IllegalArgumentException,
        cause: kotlin.Throwable?
    ): kotlin.IllegalArgumentException = kotlin.IllegalArgumentException(model.message, cause)

    override fun numberFormatException(
        model: NumberFormatException,
        cause: kotlin.Throwable?
    ): kotlin.NumberFormatException = kotlin.NumberFormatException(model.message)

    override fun illegalStateException(
        model: IllegalStateException,
        cause: kotlin.Throwable?
    ): kotlin.IllegalStateException = kotlin.IllegalStateException(model.message, cause)

    override fun indexOutOfBoundsException(
        model: IndexOutOfBoundsException,
        cause: kotlin.Throwable?
    ): kotlin.IndexOutOfBoundsException = kotlin.IndexOutOfBoundsException(model.message)

    override fun noSuchElementException(
        model: NoSuchElementException,
        cause: kotlin.Throwable?
    ): kotlin.NoSuchElementException = kotlin.NoSuchElementException(model.message)

    override fun nullPointerException(
        model: NullPointerException,
        cause: kotlin.Throwable?
    ): kotlin.NullPointerException = kotlin.NullPointerException(model.message)

    override fun unsupportedOperationException(
        model: UnsupportedOperationException,
        cause: kotlin.Throwable?
    ): kotlin.UnsupportedOperationException =
        kotlin.UnsupportedOperationException(model.message, cause)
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