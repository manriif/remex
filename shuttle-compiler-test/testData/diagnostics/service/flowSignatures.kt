// RUN_PIPELINE_TILL: FRONTEND

package test

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import shuttle.annotation.Service

// A flow runs when collected, so its function does not suspend. An empty flow stands for an absent
// one, and flows are cold.
<!HOT_FLOW, INVALID_FLOW, INVALID_FLOW!>@Service(id = "test.FlowSignatureService")<!>
interface FlowSignatureService {

    suspend fun suspended(count: Int): Flow<Int>

    fun absent(count: Int): Flow<Int>?

    fun state(): StateFlow<Int>

    fun valid(count: Int): Flow<Int?>
}
