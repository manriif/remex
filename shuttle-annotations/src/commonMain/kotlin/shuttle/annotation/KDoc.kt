package shuttle.annotation

// The KDoc of a service declaration, which does not survive compilation without it. The compiler
// plugin keeps it in the compiled service, and the client API of another module takes it back.
@ShuttleGeneratedApi
@Target(FUNCTION)
@Retention(BINARY)
public annotation class KDoc(val text: String)
