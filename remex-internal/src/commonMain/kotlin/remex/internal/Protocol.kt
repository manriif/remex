package remex.internal

/**
 * The version of everything Remex defines between a client and a server: the bytecode, the
 * messages, the handshake and the leaves. Services evolve on their own, by id and signature.
 */
public object Protocol {

    /**
     * The version of this build, which every change bumps. A client speaks only this one.
     */
    public const val VERSION: Short = 1

    /**
     * The oldest version a server still serves. A breaking change raises it.
     */
    public const val MIN_SUPPORTED: Short = 1
}
