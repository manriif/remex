// RUN_PIPELINE_TILL: FRONTEND

package test

import kotlinx.coroutines.flow.Flow
import shuttle.annotation.Service

class Word(val text: String)

// A flow function emits what a function can output, the server returns the flow.
// A model needs its annotation.
@Service(id = "test.FlowService")
interface FlowService {

    fun emit(value: String): Flow<String>

    fun String.emitOn(): Flow<String>

    <!INVALID_FLOW!>fun words(value: String): Flow<Word><!>
}
