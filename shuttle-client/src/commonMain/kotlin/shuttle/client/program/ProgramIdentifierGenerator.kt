package shuttle.client.program

import shuttle.utils.closeable.CloseableScope
import shuttle.getAndIncrementChecking
import kotlin.concurrent.atomics.AtomicInt

internal class ProgramIdentifierGenerator(private val scope: CloseableScope) {

    val nextProgramId = AtomicInt(Short.MIN_VALUE.toInt())

    fun generate(): Short = scope.notClosed {
        nextProgramId.getAndIncrementChecking(Short.MAX_VALUE) {
            "Reached the maximum number of programs that can be created"
        }
    }
}