// RUN_PIPELINE_TILL: FRONTEND

package test

import kotlinx.coroutines.flow.Flow
import shuttle.annotation.Service

class Word(val text: String)

// A flow function emits builtins, the server takes a collector for them last.
<!INVALID_FLOW!>@Service(id = "test.FlowService")<!>
interface FlowService {

    fun emit(value: String): Flow<String>

    fun String.emitOn(): Flow<String>

    fun words(value: String): Flow<Word>
}
