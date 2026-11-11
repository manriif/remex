package shuttle.annotation

// A function of the service body the client service writes with the program DSL, never sent to
// the server. Its parameters, then its trailing lambdas, become those of the program function,
// and its type parameter stands for any reference.
@Target(FUNCTION)
@Retention(BINARY)
public annotation class Inline
