package shuttle

import shuttle.annotation.Client
import shuttle.annotation.Environment
import shuttle.annotation.Server
import kotlin.test.Test

@Environment
interface MyEnvironment

@Client(MyEnvironment::class)
interface MyClient

@Server(MyEnvironment::class)
interface MyServer

class ShuttleTest {

    @Test
    fun test() {

    }
}
