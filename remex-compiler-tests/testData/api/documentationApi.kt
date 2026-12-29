// RUN_PIPELINE_TILL: FRONTEND

package test

import remex.annotation.ClientService
import remex.annotation.Fault
import remex.annotation.Service
import remex.stdlib.Exception
import remex.stdlib.IllegalStateException

// The generated declarations take the KDoc of the declarations they call, which the compiled
// service keeps for clients written in other modules. Those of a fault say what they do, then
// take the description of its class and its fields.
@Service(
    id = "test.TableService",
    faults = [Locked::class, Full::class, Corrupted::class],
    handles = [Cursor::class]
)
interface TableService {

    /**
     * Counts the rows that [find] gives, like [the cursor][Cursor] does with [next]. A [Locked]
     * table fails. In code, `rows[index]` stays.
     */
    fun count(): Int

    /**
     * Finds the row at [index].
     *
     * ```
     * find(1)
     * ```
     *
     * @param index from zero.
     */
    fun find(index: Int): String

    /** The name of the table. */
    var name: String

    fun undocumented(): Int
}

interface Cursor {

    /** Moves to the next row. */
    fun next(): Boolean
}

@ClientService(TableService::class)
class TableClientService {

    override fun locked(throwable: Throwable): Locked? = null

    override fun full(throwable: Throwable): Full? = null

    override fun corrupted(throwable: Throwable): Corrupted? = null

    override fun locked(model: Locked, cause: Throwable?): Throwable =
        kotlin.IllegalStateException(model.message, cause)

    override fun full(model: Full, cause: Throwable?): Throwable =
        kotlin.Exception(model.message, cause)

    override fun corrupted(model: Corrupted, cause: Throwable?): Throwable =
        kotlin.IllegalStateException(model.message, cause)
}

/**
 * The table is locked by another connection.
 *
 * @property owner the connection that holds the lock.
 * @see TableService
 */
@Fault
class Locked(val owner: Int) : IllegalStateException("locked by $owner")

/** The table holds no more rows. */
@Fault
class Full : Exception("full")

@Fault
class Corrupted(message: String?) : IllegalStateException(message)
