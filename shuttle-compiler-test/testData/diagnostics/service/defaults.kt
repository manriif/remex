// RUN_PIPELINE_TILL: FRONTEND

package test

import shuttle.annotation.Inline
import shuttle.annotation.Service

interface Connection

// Defaults read the receiver and the earlier parameters. They run on the side leaving them out,
// which holds neither the service nor a resource as declared. Only inline functions are generic.
@Service(id = "test.DefaultsService", resources = [Connection::class])
interface DefaultsService {

    fun Int.shifted(by: Int = this, again: Int = by + 1): Int

    val Int.base: Int

    fun Int.scaled(<!DEFAULT_READS_HANDLE!>by: Int = base<!>): Int

    fun Connection.query(sql: String, <!DEFAULT_READS_HANDLE!>limit: Int = this.hashCode()<!>): Int

    fun open(<!DEFAULTED_HANDLE!>connection: Connection? = null<!>): Int

    <!GENERIC_OUTSIDE_INLINE!>fun <T> echo(value: T): T<!>

    @Inline
    fun <T> echoed(value: T): T
}
