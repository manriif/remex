package test

import shuttle.annotation.ClientService
import shuttle.client.fault.Catchable
import shuttle.model.ThrowableModel
import shuttle.service.CoreService
import kotlin.text.CharacterCodingException

@ClientService(CoreService::class)
abstract class TestCoreClientService {

    fun throwable(model: ThrowableModel, cause: Throwable?): Throwable = Throwable(model.message, cause)

    fun error(model: ThrowableModel, cause: Throwable?): Throwable = Error(model.message, cause)

    fun assertionError(model: ThrowableModel, cause: Throwable?): Throwable = AssertionError(model.message, cause)

    fun notImplementedError(model: ThrowableModel, cause: Throwable?): Throwable = NotImplementedError(model.message ?: "")

    fun exception(model: ThrowableModel, cause: Throwable?): Throwable = Exception(model.message, cause)

    fun runtimeException(model: ThrowableModel, cause: Throwable?): Throwable = RuntimeException(model.message, cause)

    fun arithmeticException(model: ThrowableModel, cause: Throwable?): Throwable = ArithmeticException(model.message)

    fun classCastException(model: ThrowableModel, cause: Throwable?): Throwable = ClassCastException(model.message)

    fun concurrentModificationException(model: ThrowableModel, cause: Throwable?): Throwable = ConcurrentModificationException(model.message, cause)

    fun illegalArgumentException(model: ThrowableModel, cause: Throwable?): Throwable = IllegalArgumentException(model.message, cause)

    fun numberFormatException(model: ThrowableModel, cause: Throwable?): Throwable = NumberFormatException(model.message)

    fun illegalStateException(model: ThrowableModel, cause: Throwable?): Throwable = IllegalStateException(model.message, cause)

    fun indexOutOfBoundsException(model: ThrowableModel, cause: Throwable?): Throwable = IndexOutOfBoundsException(model.message)

    fun noSuchElementException(model: ThrowableModel, cause: Throwable?): Throwable = NoSuchElementException(model.message)

    fun nullPointerException(model: ThrowableModel, cause: Throwable?): Throwable = NullPointerException(model.message)

    fun unsupportedOperationException(model: ThrowableModel, cause: Throwable?): Throwable = UnsupportedOperationException(model.message, cause)

    fun characterCodingException(model: ThrowableModel, cause: Throwable?): Throwable = CharacterCodingException()
}

context(provider: TestCoreClientService.Provider)
fun catchable(): Catchable<ThrowableModel, ThrowableModel.Export> =
    (provider[TestCoreClientService] as TestCoreClientService.Impl).`nullPointerException$14`
