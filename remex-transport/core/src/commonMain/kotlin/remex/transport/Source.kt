package remex.transport

/**
 * Reads the values of one received message.
 */
public interface Source : Reader {

    /**
     * Tells whether every value of the message was read.
     */
    public fun exhausted(): Boolean
}
