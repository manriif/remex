// RUN_PIPELINE_TILL: FRONTEND

package test

import shuttle.annotation.Service

// The server takes a receiver as a first parameter named receiver. A parameter of that name
// would clash, and so would a declaration taking the same parameters once the receiver moves.
@Service(id = "test.ServerReceiverService")
interface ServerReceiverService {

    <!RECEIVER_PARAMETER!>fun Int.shift(receiver: Int): Int<!>

    <!SERVER_SIGNATURE_CLASH!>val Int.half: Int<!>

    <!SERVER_SIGNATURE_CLASH!>fun Int.half(): Int<!>

    <!SERVER_SIGNATURE_CLASH!>fun String.pad(length: Int): String<!>

    <!SERVER_SIGNATURE_CLASH!>fun pad(text: String, length: Int): String<!>

    // A property without a receiver stays a property on the server.
    val version: Int

    fun version(): Int
}
