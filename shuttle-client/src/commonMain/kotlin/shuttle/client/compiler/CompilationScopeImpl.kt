package shuttle.client.compiler

import shuttle.client.compiler.CompilationScope.Ref
import shuttle.client.compiler.CompilationScope.VarProp
import shuttle.client.compiler.references.ImportResolvable
import shuttle.client.compiler.references.ImportVariable
import shuttle.client.compiler.references.LocalVariable
import shuttle.client.compiler.references.UnitResolvable
import shuttle.client.external.Importer
import shuttle.client.invocable.Invocable
import shuttle.client.invocable.InvocableImpl
import shuttle.closeable.UnsafeCloseableScope
import shuttle.value.ValueType
import kotlin.reflect.KProperty1

internal class CompilationScopeImpl<Imports>(val compilation: Compilation<Imports>) :
    CompilationScope<Imports>,
    UnsafeCloseableScope() {

    val resolver = Importer.Resolver.Root<Imports>(compilation.name)

    ///////////////////////////////////////////////////////////////////////////
    // Local references
    ///////////////////////////////////////////////////////////////////////////

    private fun <T> createLocalVarProp(
        type: ValueType<T>,
        initialValue: T
    ): VarProp<Imports, T> = notClosed {
        LocalVariable.Property(compilation, type, initialValue)
    }

    override fun declare(initialValue: Boolean): VarProp<Imports, Boolean> =
        createLocalVarProp(ValueType.OfBoolean, initialValue)

    override fun declare(initialValue: Byte): VarProp<Imports, Byte> =
        createLocalVarProp(ValueType.OfByte, initialValue)

    override fun declare(initialValue: Short): VarProp<Imports, Short> =
        createLocalVarProp(ValueType.OfShort, initialValue)

    override fun declare(initialValue: Int): VarProp<Imports, Int> =
        createLocalVarProp(ValueType.OfInt, initialValue)

    override fun declare(initialValue: Long): VarProp<Imports, Long> =
        createLocalVarProp(ValueType.OfLong, initialValue)

    override fun declare(initialValue: Float): VarProp<Imports, Float> =
        createLocalVarProp(ValueType.OfFloat, initialValue)

    override fun declare(initialValue: Double): VarProp<Imports, Double> =
        createLocalVarProp(ValueType.OfDouble, initialValue)

    override fun declare(initialValue: ByteArray): VarProp<Imports, ByteArray> =
        createLocalVarProp(ValueType.OfByteArray, initialValue)

    override fun declare(initialValue: String): VarProp<Imports, String> =
        createLocalVarProp(ValueType.OfString, initialValue)

    override fun declare(initialValue: String?): VarProp<Imports, String?> =
        createLocalVarProp(ValueType.OfNullableString, initialValue)

    ///////////////////////////////////////////////////////////////////////////
    // Import references
    ///////////////////////////////////////////////////////////////////////////

    override fun <T> declare(property: KProperty1<Imports, T>): Ref<Imports, T> =
        notClosed { ImportResolvable(resolver[property]) }

    private fun <T> createImportVarProp(
        property: KProperty1<Imports, T>,
        type: ValueType<T>
    ): VarProp<Imports, T> = notClosed {
        ImportVariable.Property(
            compilation = compilation,
            importer = Importer(
                resolver = resolver[property],
                type = type
            )
        )
    }

    override fun declare(property: KProperty1<Imports, Boolean>): VarProp<Imports, Boolean> =
        createImportVarProp(property, ValueType.OfBoolean)

    override fun declare(property: KProperty1<Imports, Byte>): VarProp<Imports, Byte> =
        createImportVarProp(property, ValueType.OfByte)

    override fun declare(property: KProperty1<Imports, Short>): VarProp<Imports, Short> =
        createImportVarProp(property, ValueType.OfShort)

    override fun declare(property: KProperty1<Imports, Int>): VarProp<Imports, Int> =
        createImportVarProp(property, ValueType.OfInt)

    override fun declare(property: KProperty1<Imports, Long>): VarProp<Imports, Long> =
        createImportVarProp(property, ValueType.OfLong)

    override fun declare(property: KProperty1<Imports, Float>): VarProp<Imports, Float> =
        createImportVarProp(property, ValueType.OfFloat)

    override fun declare(property: KProperty1<Imports, Double>): VarProp<Imports, Double> =
        createImportVarProp(property, ValueType.OfDouble)

    override fun declare(property: KProperty1<Imports, ByteArray>): VarProp<Imports, ByteArray> =
        createImportVarProp(property, ValueType.OfByteArray)

    override fun declare(property: KProperty1<Imports, String>): VarProp<Imports, String> =
        createImportVarProp(property, ValueType.OfString)

    override fun declare(property: KProperty1<Imports, String?>): VarProp<Imports, String?> =
        createImportVarProp(property, ValueType.OfNullableString)

    ///////////////////////////////////////////////////////////////////////////
    // Invocation
    ///////////////////////////////////////////////////////////////////////////

    private fun <I, E> invoke(
        invocable: Invocable<I, E>,
        reference: Ref<Imports, I>
    ): Ref<Imports, E> = notClosed {
        val exporter = when (invocable) {
            is InvocableImpl -> invocable.contribute()
        }

        ExportResolvable(compilation, exporter)
    }

    override fun <I, E> Invocable<I, E>.invoke(ref: Ref<Imports, I>): Ref<Imports, E> =
        invoke(this, ref)

    override fun <E> Invocable<Unit, E>.invoke(): Ref<Imports, E> = invoke(this, UnitResolvable)

    override fun <I> Invocable<I, Unit>.invoke(ref: Ref<Imports, I>) {
        val _ = invoke(this, ref)
    }

    override fun Invocable<Unit, Unit>.invoke() {
        val _ = invoke(this, UnitResolvable)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Runtime
    ///////////////////////////////////////////////////////////////////////////

    override fun exit(): Nothing {
        TODO("Not yet implemented")
    }
}