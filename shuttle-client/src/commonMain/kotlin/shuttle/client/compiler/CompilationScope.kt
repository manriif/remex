package shuttle.client.compiler

import shuttle.client.invocable.Invocable
import shuttle.client.compiler.references.Reference
import shuttle.client.compiler.references.ReferenceProperty
import kotlin.reflect.KProperty1

public interface CompilationScope<Imports> {

    ///////////////////////////////////////////////////////////////////////////
    // Aliases
    ///////////////////////////////////////////////////////////////////////////

    public typealias Ref<I, T> = Reference.Resolvable<I, T>
    public typealias LocalProp<I, T> = ReferenceProperty.Local<I, T>
    public typealias ImportedProp<I, T> = ReferenceProperty.Imported<I, T>

    ///////////////////////////////////////////////////////////////////////////
    // Local references
    ///////////////////////////////////////////////////////////////////////////

    public fun declare(initialValue: Boolean): LocalProp<Imports, Boolean>

    public fun declare(initialValue: Byte): LocalProp<Imports, Byte>

    public fun declare(initialValue: Short): LocalProp<Imports, Short>

    public fun declare(initialValue: Int): LocalProp<Imports, Int>

    public fun declare(initialValue: Long): LocalProp<Imports, Long>

    public fun declare(initialValue: Float): LocalProp<Imports, Float>

    public fun declare(initialValue: Double): LocalProp<Imports, Double>

    public fun declare(initialValue: ByteArray): LocalProp<Imports, ByteArray>

    public fun declare(initialValue: String): LocalProp<Imports, String>

    public fun declare(initialValue: String?): LocalProp<Imports, String?>

    ///////////////////////////////////////////////////////////////////////////
    // Import references
    ///////////////////////////////////////////////////////////////////////////

    public fun <T> declare(property: KProperty1<Imports, T>): Ref<Imports, T>

    public fun declare(property: KProperty1<Imports, Boolean>): ImportedProp<Imports, Boolean>

    public fun declare(property: KProperty1<Imports, Byte>): ImportedProp<Imports, Byte>

    public fun declare(property: KProperty1<Imports, Short>): ImportedProp<Imports, Short>

    public fun declare(property: KProperty1<Imports, Int>): ImportedProp<Imports, Int>

    public fun declare(property: KProperty1<Imports, Long>): ImportedProp<Imports, Long>

    public fun declare(property: KProperty1<Imports, Float>): ImportedProp<Imports, Float>

    public fun declare(property: KProperty1<Imports, Double>): ImportedProp<Imports, Double>

    public fun declare(property: KProperty1<Imports, ByteArray>): ImportedProp<Imports, ByteArray>

    public fun declare(property: KProperty1<Imports, String>): ImportedProp<Imports, String>

    public fun declare(property: KProperty1<Imports, String?>): ImportedProp<Imports, String?>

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