package remex.kotlinx.datetime

/**
 * Converts the faults of the kotlinx-datetime service to the exceptions of kotlinx-datetime and
 * back, once for its client and its server service.
 */
public interface DatetimeFaults : DatetimeService.Faults {

    ///////////////////////////////////////////////////////////////////////////
    // Matchers
    ///////////////////////////////////////////////////////////////////////////

    override fun dateTimeArithmeticException(throwable: Throwable): DateTimeArithmeticException? =
        (throwable as? kotlinx.datetime.DateTimeArithmeticException)
            ?.let { DateTimeArithmeticException(it.message) }

    override fun illegalTimeZoneException(throwable: Throwable): IllegalTimeZoneException? =
        (throwable as? kotlinx.datetime.IllegalTimeZoneException)
            ?.let { IllegalTimeZoneException(it.message) }

    ///////////////////////////////////////////////////////////////////////////
    // Throwables
    ///////////////////////////////////////////////////////////////////////////

    override fun dateTimeArithmeticException(
        model: DateTimeArithmeticException,
        cause: Throwable?
    ): kotlinx.datetime.DateTimeArithmeticException = model.message
        ?.let { kotlinx.datetime.DateTimeArithmeticException(it) }
        ?: kotlinx.datetime.DateTimeArithmeticException()

    override fun illegalTimeZoneException(
        model: IllegalTimeZoneException,
        cause: Throwable?
    ): kotlinx.datetime.IllegalTimeZoneException = model.message
        ?.let { kotlinx.datetime.IllegalTimeZoneException(it) }
        ?: kotlinx.datetime.IllegalTimeZoneException()
}
