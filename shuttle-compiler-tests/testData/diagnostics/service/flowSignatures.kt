// RUN_PIPELINE_TILL: FRONTEND

package test

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import shuttle.annotation.Service

// A flow runs when collected, so its function does not suspend. An empty flow stands for an absent
// one, and flows are cold.
@Service(id = "test.FlowSignatureService")
interface FlowSignatureService {

    <!INVALID_FLOW!>suspend fun suspended(count: Int): Flow<Int><!>

    <!INVALID_FLOW!>fun absent(count: Int): Flow<Int>?<!>

    <!HOT_FLOW!>fun state(): StateFlow<Int><!>

    fun valid(count: Int): Flow<Int?>
}
