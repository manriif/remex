package shuttle.client.program

import shuttle.client.compiler.references.ReadOnlyReferenceProperty
import shuttle.client.compiler.references.ReadWriteReferenceProperty
import shuttle.client.compiler.references.Reference.Exportable
import shuttle.client.compiler.references.Reference.Resolvable
import shuttle.client.export.Export
import shuttle.client.function.HasFunctions
import shuttle.client.invocable.Invocable
import kotlin.reflect.KProperty1

public interface ProgramBuilder<Functions, Imports> : HasFunctions<Functions> {

    ///////////////////////////////////////////////////////////////////////////
    // Aliases
    ///////////////////////////////////////////////////////////////////////////

    public typealias LocalProp<I, T> = ReadWriteReferenceProperty<I, T>
    public typealias ImportedProp<I, T> = ReadOnlyReferenceProperty<I, T>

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

    public fun <T> declare(property: KProperty1<Imports, T>): Resolvable<Imports, T>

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
    // Exporting
    ///////////////////////////////////////////////////////////////////////////

    public fun <T> Exportable<Imports, T>.export(): Export<T>

    ///////////////////////////////////////////////////////////////////////////
    // Invocation
    ///////////////////////////////////////////////////////////////////////////

    public operator fun <I, O> Invocable<I, O>.invoke(reference: Resolvable<Imports, I>): Exportable<Imports, O>

    public operator fun <O> Invocable<Unit, O>.invoke(): Exportable<Imports, O>

    public operator fun <I> Invocable<I, Unit>.invoke(reference: Resolvable<Imports, I>)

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