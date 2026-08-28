package shuttle.client.compiler

import shuttle.client.invocable.Invocable
import shuttle.client.compiler.references.Reference
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty1

public interface CompilationScope<Imports> {

    ///////////////////////////////////////////////////////////////////////////
    // Aliases
    ///////////////////////////////////////////////////////////////////////////

    public typealias Ref<I, T> = Reference<I, T>
    public typealias VarProp<I, T> = ReadWriteProperty<Any?, Reference.Variable.Loadable<I, T>>

    ///////////////////////////////////////////////////////////////////////////
    // Local references
    ///////////////////////////////////////////////////////////////////////////

    public fun declare(initialValue: Boolean): VarProp<Imports, Boolean>

    public fun declare(initialValue: Byte): VarProp<Imports, Byte>

    public fun declare(initialValue: Short): VarProp<Imports, Short>

    public fun declare(initialValue: Int): VarProp<Imports, Int>

    public fun declare(initialValue: Long): VarProp<Imports, Long>

    public fun declare(initialValue: Float): VarProp<Imports, Float>

    public fun declare(initialValue: Double): VarProp<Imports, Double>

    public fun declare(initialValue: ByteArray): VarProp<Imports, ByteArray>

    public fun declare(initialValue: String): VarProp<Imports, String>

    public fun declare(initialValue: String?): VarProp<Imports, String?>

    ///////////////////////////////////////////////////////////////////////////
    // Import references
    ///////////////////////////////////////////////////////////////////////////

    public fun <T> declare(property: KProperty1<Imports, T>): Ref<Imports, T>

    public fun declare(property: KProperty1<Imports, Boolean>): VarProp<Imports, Boolean>

    public fun declare(property: KProperty1<Imports, Byte>): VarProp<Imports, Byte>

    public fun declare(property: KProperty1<Imports, Short>): VarProp<Imports, Short>

    public fun declare(property: KProperty1<Imports, Int>): VarProp<Imports, Int>

    public fun declare(property: KProperty1<Imports, Long>): VarProp<Imports, Long>

    public fun declare(property: KProperty1<Imports, Float>): VarProp<Imports, Float>

    public fun declare(property: KProperty1<Imports, Double>): VarProp<Imports, Double>

    public fun declare(property: KProperty1<Imports, ByteArray>): VarProp<Imports, ByteArray>

    public fun declare(property: KProperty1<Imports, String>): VarProp<Imports, String>

    public fun declare(property: KProperty1<Imports, String?>): VarProp<Imports, String?>

    ///////////////////////////////////////////////////////////////////////////
    // Invocation
    ///////////////////////////////////////////////////////////////////////////

    public operator fun <I, E> Invocable<I, E>.invoke(ref: Ref<Imports, I>): Ref<Imports, E>

    public operator fun <E> Invocable<Unit, E>.invoke(): Ref<Imports, E>

    public operator fun <I> Invocable<I, Unit>.invoke(ref: Ref<Imports, I>)

    public operator fun Invocable<Unit, Unit>.invoke()

    ///////////////////////////////////////////////////////////////////////////
    // Control flows
    ///////////////////////////////////////////////////////////////////////////

    ///////////////////////////////////////////////////////////////////////////
    // Runtime
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Terminates the program execution.
     */
    public fun exit(): Nothing
}