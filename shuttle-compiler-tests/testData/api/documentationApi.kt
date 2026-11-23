// RUN_PIPELINE_TILL: FRONTEND

package test

import shuttle.annotation.ClientService
import shuttle.annotation.Service

// The generated declarations take the KDoc of the declarations they call, which the compiled
// service keeps for clients written in other modules.
@Service(id = "test.TableService", handles = [Cursor::class])
interface TableService {

    /** Counts the rows. */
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
class TableClientService
