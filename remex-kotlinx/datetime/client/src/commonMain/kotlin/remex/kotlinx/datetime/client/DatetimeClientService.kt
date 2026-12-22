package remex.kotlinx.datetime.client

import remex.annotation.ClientService
import remex.kotlinx.datetime.DatetimeFaults
import remex.kotlinx.datetime.DatetimeService

/**
 * The client side of the kotlinx-datetime service, which a client service lists in its
 * `dependencies`, or a client environment among its services.
 *
 * ```kotlin
 * @ClientService(NotesService::class, dependencies = [DatetimeClientService::class])
 * class NotesClientService
 * ```
 *
 * Programs then call the functions of kotlinx-datetime with capitalized names, imported from the
 * `dsl` package next to this class.
 */
@ClientService(DatetimeService::class)
public class DatetimeClientService : DatetimeFaults
