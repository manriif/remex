// RUN_PIPELINE_TILL: FRONTEND

package test

import remex.annotation.Inline
import remex.annotation.Service

// A star projection cannot cross the wire, so the service would leave the function out. Saying so
// beats a function silently missing from the API. An inline function takes one, its client service
// writing it with the program DSL.
@Service(id = "test.UnreadableService")
interface UnreadableService {

    fun count(value: String): Int

    <!UNREADABLE_SIGNATURE!>fun size(values: List<*>): Int<!>

    <!UNREADABLE_SIGNATURE!>val Map<String, *>.total: Int<!>

    <!UNREADABLE_SIGNATURE!>fun <T> pick(values: List<*>, fallback: T): T<!>

    @Inline
    fun sizeOf(values: List<*>): Int
}
