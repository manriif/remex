package shuttle.client.service

import shuttle.annotation.ClientService
import shuttle.model.NullableStringModel
import shuttle.service.ByteArrayService
import shuttle.service.CharService
import shuttle.service.CoreService
import shuttle.service.DoubleService
import shuttle.service.FloatService
import shuttle.service.IntService
import shuttle.service.LongService
import shuttle.service.StringService
import kotlin.text.CharacterCodingException

// Injected into every environment.
@ClientService(CoreService::class)
public abstract class CoreClientService {

    public fun throwable(model: NullableStringModel, cause: Throwable?): Throwable =
        Throwable(model.value, cause)

    public fun error(model: NullableStringModel, cause: Throwable?): Throwable =
        Error(model.value, cause)

    public fun assertionError(model: NullableStringModel, cause: Throwable?): Throwable =
        AssertionError(model.value, cause)

    public fun notImplementedError(model: NullableStringModel, cause: Throwable?): Throwable =
        NotImplementedError(model.value ?: "An operation is not implemented.")

    public fun exception(model: NullableStringModel, cause: Throwable?): Throwable =
        Exception(model.value, cause)

    public fun runtimeException(model: NullableStringModel, cause: Throwable?): Throwable =
        RuntimeException(model.value, cause)

    public fun arithmeticException(model: NullableStringModel, cause: Throwable?): Throwable =
        ArithmeticException(model.value)

    public fun classCastException(model: NullableStringModel, cause: Throwable?): Throwable =
        ClassCastException(model.value)

    public fun concurrentModificationException(model: NullableStringModel, cause: Throwable?): Throwable =
        ConcurrentModificationException(model.value, cause)

    public fun illegalArgumentException(model: NullableStringModel, cause: Throwable?): Throwable =
        IllegalArgumentException(model.value, cause)

    public fun numberFormatException(model: NullableStringModel, cause: Throwable?): Throwable =
        NumberFormatException(model.value)

    public fun illegalStateException(model: NullableStringModel, cause: Throwable?): Throwable =
        IllegalStateException(model.value, cause)

    public fun indexOutOfBoundsException(model: NullableStringModel, cause: Throwable?): Throwable =
        IndexOutOfBoundsException(model.value)

    public fun noSuchElementException(model: NullableStringModel, cause: Throwable?): Throwable =
        NoSuchElementException(model.value)

    public fun nullPointerException(model: NullableStringModel, cause: Throwable?): Throwable =
        NullPointerException(model.value)

    public fun unsupportedOperationException(model: NullableStringModel, cause: Throwable?): Throwable =
        UnsupportedOperationException(model.value, cause)

    public fun characterCodingException(model: NullableStringModel, cause: Throwable?): Throwable =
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