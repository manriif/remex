/**
 * Copyright (C) 2026 Maanrifa Bacar Ali
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
package remex.stdlib

/**
 * Converts the stdlib faults to Kotlin throwables and back, once for the stdlib client and server
 * services.
 */
@Suppress("RemoveRedundantQualifierName")
public interface StdlibFaults : StdlibService.Faults {

    ///////////////////////////////////////////////////////////////////////////
    // Matchers
    ///////////////////////////////////////////////////////////////////////////

    override fun throwable(throwable: kotlin.Throwable): Throwable =
        Throwable(throwable.message)

    override fun error(throwable: kotlin.Throwable): Error? =
        (throwable as? kotlin.Error)?.let { Error(it.message) }

    override fun assertionError(throwable: kotlin.Throwable): AssertionError? =
        (throwable as? kotlin.AssertionError)?.let { AssertionError(it.message) }

    override fun notImplementedError(throwable: kotlin.Throwable): NotImplementedError? =
        (throwable as? kotlin.NotImplementedError)?.let { NotImplementedError(it.message) }

    override fun exception(throwable: kotlin.Throwable): Exception? =
        (throwable as? kotlin.Exception)?.let { Exception(it.message) }

    override fun characterCodingException(throwable: kotlin.Throwable): CharacterCodingException? =
        (throwable as? kotlin.text.CharacterCodingException)?.let { exception ->
            CharacterCodingException(exception.message)
        }

    override fun runtimeException(throwable: kotlin.Throwable): RuntimeException? =
        (throwable as? kotlin.RuntimeException)?.let { RuntimeException(it.message) }

    override fun arithmeticException(throwable: kotlin.Throwable): ArithmeticException? =
        (throwable as? kotlin.ArithmeticException)?.let { ArithmeticException(it.message) }

    override fun classCastException(throwable: kotlin.Throwable): ClassCastException? =
        (throwable as? kotlin.ClassCastException)?.let { ClassCastException(it.message) }

    override fun concurrentModificationException(
        throwable: kotlin.Throwable
    ): ConcurrentModificationException? =
        (throwable as? kotlin.ConcurrentModificationException)?.let { exception ->
            ConcurrentModificationException(exception.message)
        }

    override fun illegalArgumentException(throwable: kotlin.Throwable): IllegalArgumentException? =
        (throwable as? kotlin.IllegalArgumentException)?.let { exception ->
            IllegalArgumentException(exception.message)
        }

    override fun numberFormatException(throwable: kotlin.Throwable): NumberFormatException? =
        (throwable as? kotlin.NumberFormatException)?.let { NumberFormatException(it.message) }

    override fun illegalStateException(throwable: kotlin.Throwable): IllegalStateException? =
        (throwable as? kotlin.IllegalStateException)?.let { IllegalStateException(it.message) }

    override fun indexOutOfBoundsException(
        throwable: kotlin.Throwable
    ): IndexOutOfBoundsException? =
        (throwable as? kotlin.IndexOutOfBoundsException)?.let { exception ->
            IndexOutOfBoundsException(exception.message)
        }

    override fun noSuchElementException(throwable: kotlin.Throwable): NoSuchElementException? =
        (throwable as? kotlin.NoSuchElementException)?.let { NoSuchElementException(it.message) }

    override fun noWhenBranchMatchedException(
        throwable: kotlin.Throwable
    ): NoWhenBranchMatchedException? =
        throwable.takeIf { it.isNoWhenBranchMatched() }?.let { exception ->
            NoWhenBranchMatchedException(exception.message)
        }

    override fun nullPointerException(throwable: kotlin.Throwable): NullPointerException? =
        (throwable as? kotlin.NullPointerException)?.let { NullPointerException(it.message) }

    override fun unsupportedOperationException(
        throwable: kotlin.Throwable
    ): UnsupportedOperationException? =
        (throwable as? kotlin.UnsupportedOperationException)?.let { exception ->
            UnsupportedOperationException(exception.message)
        }

    ///////////////////////////////////////////////////////////////////////////
    // Reconstructions
    ///////////////////////////////////////////////////////////////////////////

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

    override fun noWhenBranchMatchedException(
        model: NoWhenBranchMatchedException,
        cause: kotlin.Throwable?
    ): kotlin.RuntimeException = noWhenBranchMatched(model.message, cause)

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
