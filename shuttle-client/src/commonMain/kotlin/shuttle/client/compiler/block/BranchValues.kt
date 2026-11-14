package shuttle.client.compiler.block

import shuttle.adapter.SealedTwin
import shuttle.adapter.SealedType
import shuttle.client.compiler.reference.mapLeaves
import shuttle.client.compiler.reference.operand.ElementHandle
import shuttle.client.compiler.reference.sealed
import shuttle.client.compiler.reference.twinOf
import shuttle.client.compiler.variable.LocalVariable
import kotlin.reflect.KClass

// The values of several branches stored into the same leaves, like the branches of an
// expression or the Returns of a task. A value of a sealed hierarchy is stored as one leaf, read
// back as a twin when every branch gives the same case.
internal class BranchValues {

    private var shape: Any? = null
    private var case: SealedType<*>? = null
    private val cases = mutableSetOf<KClass<*>?>()

    // Whether no branch stored a value yet.
    val isEmpty: Boolean
        get() = shape == null

    // The value a branch stores, a twin as its sealed value. The first one gives the shape.
    fun stored(value: Any?): Any? {
        val twin = value as? SealedTwin<*, *>
        val sealed = twin?.sealed()
        val stored = sealed ?: value
        cases += twin?.let { it::class }

        if (shape == null) {
            shape = stored
            case = sealed?.type
        }

        return stored
    }

    // The value read from the variables in order. Null when no branch stored one.
    fun read(variables: List<LocalVariable<*>>): Any? {
        val remaining = variables.iterator()
        val read = shape?.mapLeaves { remaining.next() } ?: return null

        val twin = case?.takeIf { cases.size == 1 }?.let { type ->
            twinOf(type.cases.single().adapter, ElementHandle(variables.first()::emit))
        }

        return twin ?: read
    }
}
