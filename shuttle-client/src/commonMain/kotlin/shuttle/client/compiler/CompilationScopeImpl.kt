package shuttle.client.compiler

import shuttle.client.compiler.CompilationScope.ImportedProp
import shuttle.client.compiler.CompilationScope.LocalProp
import shuttle.client.compiler.CompilationScope.Ref
import shuttle.client.compiler.references.TransientImport
import shuttle.client.compiler.references.ImportedVariable
import shuttle.client.compiler.references.InitializedVariable
import shuttle.client.compiler.references.EmptyResolvable
import shuttle.client.external.ImportExtractor
import shuttle.client.external.ImportResolver
import shuttle.client.invocable.Invocable
import shuttle.client.invocable.InvocableImpl
import shuttle.closeable.UnsafeCloseableScope
import shuttle.value.Value
import shuttle.value.ValueType
import kotlin.reflect.KProperty1

internal class CompilationScopeImpl<Imports>(val compilation: Compilation<Imports>) :
    CompilationScope<Imports>,
    UnsafeCloseableScope() {

    val resolver = ImportExtractor.Root<Imports>(compilation.name)

    ///////////////////////////////////////////////////////////////////////////
    // Local references
    ///////////////////////////////////////////////////////////////////////////

    private fun <T> createLocalProperty(initialValue: Value<T>): LocalProp<Imports, T> = notClosed {
        InitializedVariable.Property(compilation, initialValue)
    }

    override fun declare(initialValue: Boolean): LocalProp<Imports, Boolean> =
        createLocalProperty(Value.OfBoolean(initialValue))

    override fun declare(initialValue: Byte): LocalProp<Imports, Byte> =
        createLocalProperty(Value.OfByte(initialValue))

    override fun declare(initialValue: Short): LocalProp<Imports, Short> =
        createLocalProperty(Value.OfShort(initialValue))

    override fun declare(initialValue: Int): LocalProp<Imports, Int> =
        createLocalProperty(Value.OfInt(initialValue))

    override fun declare(initialValue: Long): LocalProp<Imports, Long> =
        createLocalProperty(Value.OfLong(initialValue))

    override fun declare(initialValue: Float): LocalProp<Imports, Float> =
        createLocalProperty(Value.OfFloat(initialValue))

    override fun declare(initialValue: Double): LocalProp<Imports, Double> =
        createLocalProperty(Value.OfDouble(initialValue))

    override fun declare(initialValue: ByteArray): LocalProp<Imports, ByteArray> =
        createLocalProperty(Value.OfByteArray(initialValue))

    override fun declare(initialValue: String): LocalProp<Imports, String> =
        createLocalProperty(Value.OfString(initialValue))

    override fun declare(initialValue: String?): LocalProp<Imports, String?> =
        createLocalProperty(Value.OfNullableString(initialValue))

    ///////////////////////////////////////////////////////////////////////////
    // Import references
    ///////////////////////////////////////////////////////////////////////////

    override fun <T> declare(property: KProperty1<Imports, T>): Ref<Imports, T> =
        notClosed { TransientImport(resolver[property]) }

    private fun <T> createImportedProperty(
        property: KProperty1<Imports, T>,
        type: ValueType<T>
    ): ImportedProp<Imports, T> = notClosed {
        ImportedVariable.Property(
            compilation = compilation,
            resolver = ImportResolver(
                extractor = resolver[property],
                type = type
            )
        )
    }

    override fun declare(property: KProperty1<Imports, Boolean>): ImportedProp<Imports, Boolean> =
        createImportedProperty(property, ValueType.OfBoolean)

    override fun declare(property: KProperty1<Imports, Byte>): ImportedProp<Imports, Byte> =
        createImportedProperty(property, ValueType.OfByte)

    override fun declare(property: KProperty1<Imports, Short>): ImportedProp<Imports, Short> =
        createImportedProperty(property, ValueType.OfShort)

    override fun declare(property: KProperty1<Imports, Int>): ImportedProp<Imports, Int> =
        createImportedProperty(property, ValueType.OfInt)

    override fun declare(property: KProperty1<Imports, Long>): ImportedProp<Imports, Long> =
        createImportedProperty(property, ValueType.OfLong)

    override fun declare(property: KProperty1<Imports, Float>): ImportedProp<Imports, Float> =
        createImportedProperty(property, ValueType.OfFloat)

    override fun declare(property: KProperty1<Imports, Double>): ImportedProp<Imports, Double> =
        createImportedProperty(property, ValueType.OfDouble)

    override fun declare(property: KProperty1<Imports, ByteArray>): ImportedProp<Imports, ByteArray> =
        createImportedProperty(property, ValueType.OfByteArray)

    override fun declare(property: KProperty1<Imports, String>): ImportedProp<Imports, String> =
        createImportedProperty(property, ValueType.OfString)

    override fun declare(property: KProperty1<Imports, String?>): ImportedProp<Imports, String?> =
        createImportedProperty(property, ValueType.OfNullableString)

    ///////////////////////////////////////////////////////////////////////////
    // Invocation
    ///////////////////////////////////////////////////////////////////////////

    private fun <I, E> invoke(
        invocable: Invocable<I, E>,
        reference: Ref<out Imports, I>
    ): Ref<Imports, E> = notClosed {
        val exporter = when (invocable) {
            is InvocableImpl -> invocable.contribute()
        }

        ExportResolvable(compilation, exporter)
    }

    override fun <I, E> Invocable<I, E>.invoke(ref: Ref<Imports, I>): Ref<Imports, E> =
        invoke(this, ref)

    override fun <E> Invocable<Unit, E>.invoke(): Ref<Imports, E> = invoke(this, EmptyResolvable)

    override fun <I> Invocable<I, Unit>.invoke(ref: Ref<Imports, I>) {
        val _ = invoke(this, ref)
    }

    override fun Invocable<Unit, Unit>.invoke() {
        val _ = invoke(this, EmptyResolvable)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Runtime
    ///////////////////////////////////////////////////////////////////////////

    override fun exit(): Nothing {
        TODO("Not yet implemented")
    }
}