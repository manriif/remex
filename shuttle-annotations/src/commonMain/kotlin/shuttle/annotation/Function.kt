package shuttle.annotation

import kotlin.reflect.KClass

// An operator extension is used like its Kotlin operator, like duration + other.
// compareTo gives LessThan and its siblings, contains gives an infix Contains, since programs
// compare with references, not with Kotlin booleans.
// A flow function emits into the FlowCollector its input model ends with. Programs call it without
// that collector and get the flow of what it emits, like text.SplitToSequence(delimiter).
// An extension may name the object it is called on, like Random.Default for nextInt(until).
// Its input then gives every parameter.
@Target
@Retention(BINARY)
public annotation class Function(
    val name: String,
    val input: KClass<*>,
    val output: KClass<*>,
    val suspend: Boolean = false,
    val operator: Boolean = false,
    val flow: Boolean = false,
    val receiver: KClass<*> = Unit::class
)
