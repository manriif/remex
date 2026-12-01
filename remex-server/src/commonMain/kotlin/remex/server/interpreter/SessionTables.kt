package remex.server.interpreter

import remex.server.adapter.CallArgumentReader
import remex.server.service.CaseTable
import remex.server.service.RegisteredModel

/**
 * The tables of a session for what its client declares otherwise than the server: the positions
 * of the cases of its enums and sealed hierarchies, and the fields of its models. When the client
 * declares every one of them like the server, values cross as they are, without a lookup.
 */
internal class SessionTables(
    private val cases: Map<Long, CaseTable>,
    private val models: Map<Long, KnownFields>
) {

    private val identical = cases.values.all { it.identity } && models.values.all { it.identity }

    // Every field known, for any model of the session.
    private val all = BooleanArray(models.values.maxOfOrNull { it.model.size } ?: 0) { true }

    /**
     * The reader of a field that the client does not know, whose leaves never came.
     */
    val absent: CallArgumentReader = AbsentArgumentReader(all)

    /**
     * The position of a case of the server as the client numbers it.
     *
     * @throws remex.server.service.UnknownCaseException if the client does not know the case
     */
    fun clientCase(key: Long, position: Int): Int =
        if (identical) position else table(key).client(position)

    /**
     * The position of a case of the client as the server numbers it.
     *
     * @throws IllegalArgumentException if the server does not know the case
     */
    fun serverCase(key: Long, position: Int): Int =
        if (identical) position else table(key).server(position)

    /**
     * Which fields of the model of [key] the client knows, by the position of the server.
     */
    fun knownFields(key: Long): BooleanArray = if (identical) all else fields(key).known

    /**
     * Fails the read of a field that the client does not know, and that has no default.
     */
    fun missingField(key: Long, position: Int): Nothing {
        val model = fields(key).model
        val field = "${model.name}.${model.field(position)}"

        throw IllegalArgumentException("The client does not know $field, which has no default")
    }

    private fun table(key: Long): CaseTable =
        cases[key] ?: error("No service of the session crosses the cases of $key")

    private fun fields(key: Long): KnownFields =
        models[key] ?: error("No service of the session crosses the model $key")
}

/**
 * The fields of a model that the client of a session knows, by the position of the server.
 */
internal class KnownFields(val model: RegisteredModel, val known: BooleanArray) {

    /**
     * Whether the client knows every field.
     */
    val identity: Boolean = known.all { it }
}
