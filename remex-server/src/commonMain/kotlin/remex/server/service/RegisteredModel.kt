package remex.server.service

import kotlin.reflect.KClass

/**
 * The fields of a model that a service crosses, in the order of its primary constructor, with the
 * keys that the handshake matches them by: a field by its name and its type. The generated code
 * of the model names it by its [type]. It has an [order] when programs can order it.
 */
internal class RegisteredModel(
    val type: KClass<*>,
    val name: String,
    private val keys: List<Long>,
    private val names: List<String>,
    val order: ValueOrder<*>?
) {

    /**
     * The number of fields of the model.
     */
    val size: Int
        get() = keys.size

    /**
     * Which fields a client that lists the [client] keys knows, by the position of the server.
     * Null when the client lists a field that the server lacks, or its fields in another order,
     * so that their leaves cannot line up.
     */
    fun known(client: List<Long>): BooleanArray? {
        val known = BooleanArray(keys.size)
        var position = 0

        for (key in client) {
            while (position < keys.size && keys[position] != key) {
                position++
            }

            if (position == keys.size) {
                return null
            }

            known[position++] = true
        }

        return known
    }

    /**
     * The name of the field at a position of the server.
     */
    fun field(position: Int): String = names[position]
}
