package remex.internal.value

import kotlin.math.absoluteValue

/**
 * Whether a value of a type argument of this [shape] takes the null in its own leaves.
 *
 * The server never knows the type argument of a call, so the client sends the shape of each one
 * before the inputs. A value of the type parameter crosses as the leaves of its argument, like a
 * value of that type, and the shape counts them. It is negative for an argument that takes the
 * null itself, like Kotlin types it: a builtin, a sealed value or a nullable value. A nullable
 * value of any other argument puts its leaves behind its presence.
 */
public fun takesNull(shape: Int): Boolean = shape < 0

/**
 * The number of leaves of a value of a type argument of this [shape].
 */
public fun leavesOfShape(shape: Int): Int = shape.absoluteValue
