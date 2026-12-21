package remex.server.service

import kotlin.reflect.KClass

/**
 * The cases of an enum or a sealed hierarchy that a service crosses, by position, with the keys
 * that the handshake matches them by. The generated code names the hierarchy by its [type], the
 * enum or its root.
 */
internal class RegisteredCases(
    val type: KClass<*>,
    val name: String,
    private val keys: List<Long>,
    private val names: List<String>
) {

    private val positions = keys.positions()

    private val identity = CaseTable(
        cases = this,
        clientPositions = IntArray(keys.size) { it },
        serverPositions = IntArray(keys.size) { it },
        identity = true
    )

    /**
     * The table between the positions of a client that lists the [client] keys, in the order of
     * its positions, and these. A case that only one side knows has no counterpart, and so has
     * every case when the client lists none.
     */
    fun table(client: List<Long>?): CaseTable {
        if (client == keys) {
            return identity
        }

        val known = client.orEmpty()
        val clientPositions = known.positions()

        return CaseTable(
            cases = this,
            clientPositions = IntArray(keys.size) { clientPositions[keys[it]] ?: NONE },
            serverPositions = IntArray(known.size) { positions[known[it]] ?: NONE }
        )
    }

    /**
     * The name of the case at a position of the server.
     */
    fun name(position: Int): String = names[position]
}

/**
 * The positions of the cases of a hierarchy for one session: those of the client by those of the
 * server, and back.
 */
internal class CaseTable(
    private val cases: RegisteredCases,
    private val clientPositions: IntArray,
    private val serverPositions: IntArray,
    val identity: Boolean = false
) {

    /**
     * The position of a case of the server as the client numbers it.
     *
     * @throws UnknownCaseException if the client does not know the case
     */
    fun client(position: Int): Int {
        val client = clientPositions[position]

        if (client == NONE) {
            throw UnknownCaseException("${cases.name(position)} is not known to the client")
        }

        return client
    }

    /**
     * The position of a case of the client as the server numbers it.
     *
     * @throws IllegalArgumentException if the server does not know the case
     */
    fun server(position: Int): Int {
        val server = serverPositions.getOrElse(position) { NONE }

        require(server != NONE) {
            "A value of ${cases.name} has a case that the server does not know"
        }

        return server
    }
}

/**
 * A value whose case the client does not know, which cannot cross to it.
 */
internal class UnknownCaseException(message: String) : IllegalStateException(message)

// The counterpart of a case that the other side does not know.
private const val NONE = -1

private fun List<Long>.positions(): Map<Long, Int> =
    withIndex().associate { [position, key] -> key to position }
