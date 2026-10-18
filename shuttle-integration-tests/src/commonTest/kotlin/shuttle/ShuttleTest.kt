package shuttle

import shuttle.annotation.Client
import shuttle.annotation.Server
import kotlin.test.Test

@Client
interface MyClient

@Server
interface MyServer

class ShuttleTest {

    @Test
    fun test() {

    }
}
