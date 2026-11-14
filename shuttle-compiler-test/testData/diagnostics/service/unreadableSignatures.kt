// RUN_PIPELINE_TILL: FRONTEND

package test

import shuttle.annotation.Service

// A star projection cannot be read, so the service would leave the function out. Saying so beats
// a function silently missing from the API.
@Service(id = "test.UnreadableService")
interface UnreadableService {

    fun count(value: String): Int

    <!UNREADABLE_SIGNATURE!>fun size(values: List<*>): Int<!>

    <!UNREADABLE_SIGNATURE!>val Map<String, *>.total: Int<!>
}
