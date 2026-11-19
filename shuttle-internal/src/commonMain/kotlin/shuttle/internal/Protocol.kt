package shuttle.internal

// The version of everything Shuttle defines between a client and a server: the bytecode, the
// messages, the handshake and the leaves. Services evolve on their own, by id and signature.
public object Protocol {

    // Bumped by every change. A client speaks this version only.
    public const val VERSION: Short = 1

    // The oldest version a server still serves. A breaking change raises it.
    public const val MIN_SUPPORTED: Short = 1
}
