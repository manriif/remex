package shuttle.annotation

// A function of the service body the client service writes with the program DSL, never sent to
// the server. Its parameters, then its trailing lambdas, become those of the program function,
// and its type parameter stands for any reference. The member names the function the client
// service writes, for overloads only their type arguments tell apart, like sum on Iterable<Byte>
// and on Iterable<Int>, which Kotlin/Wasm would mix up.
@Target(FUNCTION)
@Retention(BINARY)
public annotation class Inline(val member: String = "")
