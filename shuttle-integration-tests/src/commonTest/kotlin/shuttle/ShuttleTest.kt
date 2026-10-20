package shuttle

import shuttle.annotation.ClientEnvironment
import shuttle.annotation.ServerEnvironment
import kotlin.test.Test

@ClientEnvironment
interface MyClientEnvironment

@ServerEnvironment
interface MyServerEnvironment

class ShuttleTest {

    @Test
    fun test() {
    }
}
