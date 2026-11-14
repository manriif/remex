package shuttle.annotation

// A lambda of an inline function that cannot return from the program, like a Kotlin crossinline
// one: it runs later or apart, like the transform of a flow or the selector of a comparator.
@Target(VALUE_PARAMETER)
@Retention(BINARY)
public annotation class Crossinline
