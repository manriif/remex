package remex.kotlinx.datetime

import remex.annotation.Fault
import remex.stdlib.IllegalArgumentException
import remex.stdlib.RuntimeException

/**
 * The fault of [kotlinx.datetime.DateTimeArithmeticException].
 */
@Fault
public class DateTimeArithmeticException(message: String?) : RuntimeException(message)

/**
 * The fault of [kotlinx.datetime.IllegalTimeZoneException].
 */
@Fault
public class IllegalTimeZoneException(message: String?) : IllegalArgumentException(message)
