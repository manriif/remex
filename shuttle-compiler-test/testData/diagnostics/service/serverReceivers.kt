// RUN_PIPELINE_TILL: FRONTEND

package test

import shuttle.annotation.Service

// The server takes a receiver as a first parameter named receiver. A parameter of that name
// would clash, and so would a declaration taking the same parameters once the receiver moves.
<!RECEIVER_PARAMETER, SERVER_SIGNATURE_CLASH, SERVER_SIGNATURE_CLASH!>@Service(id = "test.ServerReceiverService")<!>
interface ServerReceiverService {

    fun Int.shift(receiver: Int): Int

    val Int.half: Int

    fun Int.half(): Int

    fun String.pad(length: Int): String

    fun pad(text: String, length: Int): String

    // A property without a receiver stays a property on the server.
    val version: Int

    fun version(): Int
}
