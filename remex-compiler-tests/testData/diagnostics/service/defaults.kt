// RUN_PIPELINE_TILL: FRONTEND

package test

import remex.annotation.ClientService
import remex.annotation.Inline
import remex.annotation.Service
import remex.client.dsl.BlockScope

interface Connection

// Defaults read the receiver and the earlier parameters. They run on the side leaving them out,
// which holds neither the service nor a resource as declared.
@Service(id = "test.DefaultsService", resources = [Connection::class])
interface DefaultsService {

    fun Int.shifted(by: Int = this, again: Int = by + 1): Int

    val Int.base: Int

    fun Int.scaled(<!DEFAULT_READS_HANDLE!>by: Int = base<!>): Int

    fun Connection.query(sql: String, <!DEFAULT_READS_HANDLE!>limit: Int = this.hashCode()<!>): Int

    fun open(<!DEFAULTED_HANDLE!>connection: Connection? = null<!>): Int

    fun <T> echo(value: T): T

    @Inline
    fun <T> echoed(value: T): T
}

// A defaulted value of an inline function is null when the program leaves it out, one of a type
// parameter included.
@Service(id = "test.InlineDefaultsService")
interface InlineDefaultsService {

    @Inline
    fun <T> pick(first: T, second: T = first): T
}

@ClientService(InlineDefaultsService::class)
class InlineDefaultsClientService {

    context(provider: Provider)
    override fun <R, T> BlockScope<R>.pick(first: T, second: T?): T = second ?: first
}
