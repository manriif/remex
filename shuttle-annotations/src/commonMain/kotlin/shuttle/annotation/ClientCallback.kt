package shuttle.annotation

// A parameter of a service function the client implements, a suspend function the server calls
// back while the function runs, each call a round trip to the client. A direct call takes a
// lambda, a program passes the one its input holds.
@Target(VALUE_PARAMETER)
@Retention(BINARY)
public annotation class ClientCallback
