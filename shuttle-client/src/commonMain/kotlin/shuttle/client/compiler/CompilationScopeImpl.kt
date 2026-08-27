package shuttle.client.compiler

import shuttle.client.compiler.CompilationScope.ReadWriteVarProp
import shuttle.client.compiler.references.ExportResolvable
import shuttle.client.compiler.references.ImportResolvable
import shuttle.client.compiler.references.ImportVariable
import shuttle.client.compiler.references.LocalVariable
import shuttle.client.compiler.references.Reference
import shuttle.client.compiler.references.UnitResolvable
import shuttle.client.external.ImportGetter
import shuttle.client.external.ImportResolver
import shuttle.client.invocable.Invocable
import shuttle.client.invocable.InvocableImpl
import shuttle.closeable.UnsafeCloseableScope
import shuttle.value.DataType
import shuttle.value.Value
import kotlin.reflect.KProperty1

internal class CompilationScopeImpl<Imports>(
    private val compilation: Compilation<Imports>,
    private val rootGetter: ImportGetter<Imports, Imports>,
) : CompilationScope<Imports>,
    UnsafeCloseableScope() {

    val currentBranch: Node.Branch
        get() = compilation.currentBranch

    ///////////////////////////////////////////////////////////////////////////
    // Local references
    ///////////////////////////////////////////////////////////////////////////

    private fun <T> createLocalVarProp(initialValue: Value<T>): ReadWriteVarProp<T> = notClosed {
        LocalVariable.Property(compilation, initialValue)
    }

    override fun declare(initialValue: Boolean): ReadWriteVarProp<Boolean> =
        createLocalVarProp(Value.OfBoolean(initialValue))

    override fun declare(initialValue: Byte): ReadWriteVarProp<Byte> =
        createLocalVarProp(Value.OfByte(initialValue))

    override fun declare(initialValue: Short): ReadWriteVarProp<Short> =
        createLocalVarProp(Value.OfShort(initialValue))

    override fun declare(initialValue: Int): ReadWriteVarProp<Int> =
        createLocalVarProp(Value.OfInt(initialValue))

    override fun declare(initialValue: Long): ReadWriteVarProp<Long> =
        createLocalVarProp(Value.OfLong(initialValue))

    override fun declare(initialValue: Float): ReadWriteVarProp<Float> =
        createLocalVarProp(Value.OfFloat(initialValue))

    override fun declare(initialValue: Double): ReadWriteVarProp<Double> =
        createLocalVarProp(Value.OfDouble(initialValue))

    override fun declare(initialValue: ByteArray): ReadWriteVarProp<ByteArray> =
        createLocalVarProp(Value.OfByteArray(initialValue))

    override fun declare(initialValue: String): ReadWriteVarProp<String> =
        createLocalVarProp(Value.OfString(initialValue))

    override fun declare(initialValue: String?): ReadWriteVarProp<String?> =
        createLocalVarProp(Value.OfNullableString(initialValue))

    ///////////////////////////////////////////////////////////////////////////
    // Import references
    ///////////////////////////////////////////////////////////////////////////

    override fun <T> declare(property: KProperty1<Imports, T>): Reference.Resolvable<T> =
        notClosed { ImportResolvable(compilation, rootGetter[property]) }

    private fun <T> createImportVarProp(
        property: KProperty1<Imports, T>,
        dataType: DataType<T>
    ): ReadWriteVarProp<T> = notClosed {
        ImportVariable.Property(
            compilation = compilation,
            resolver = ImportResolver(
                getter = rootGetter[property],
                dataType = dataType
            )
        )
    }

    override fun declare(property: KProperty1<Imports, Boolean>): ReadWriteVarProp<Boolean> =
        createImportVarProp(property, DataType.OfBoolean)

    override fun declare(property: KProperty1<Imports, Byte>): ReadWriteVarProp<Byte> =
        createImportVarProp(property, DataType.OfByte)

    override fun declare(property: KProperty1<Imports, Short>): ReadWriteVarProp<Short> =
        createImportVarProp(property, DataType.OfShort)

    override fun declare(property: KProperty1<Imports, Int>): ReadWriteVarProp<Int> =
        createImportVarProp(property, DataType.OfInt)

    override fun declare(property: KProperty1<Imports, Long>): ReadWriteVarProp<Long> =
        createImportVarProp(property, DataType.OfLong)

    override fun declare(property: KProperty1<Imports, Float>): ReadWriteVarProp<Float> =
        createImportVarProp(property, DataType.OfFloat)

    override fun declare(property: KProperty1<Imports, Double>): ReadWriteVarProp<Double> =
        createImportVarProp(property, DataType.OfDouble)

    override fun declare(property: KProperty1<Imports, ByteArray>): ReadWriteVarProp<ByteArray> =
        createImportVarProp(property, DataType.OfByteArray)

    override fun declare(property: KProperty1<Imports, String>): ReadWriteVarProp<String> =
        createImportVarProp(property, DataType.OfString)

    override fun declare(property: KProperty1<Imports, String?>): ReadWriteVarProp<String?> =
        createImportVarProp(property, DataType.OfNullableString)

    ///////////////////////////////////////////////////////////////////////////
    // Invocation
    ///////////////////////////////////////////////////////////////////////////

    private fun <I, E> invoke(
        invocable: Invocable<I, E>,
        reference: Reference<I>
    ): Reference<E> = notClosed {
        val exporter = when (invocable) {
            is InvocableImpl -> invocable.run {
                val nestedCompilation = compilation.nested<I>()
                val nestedRootName = "${name}_${nestedCompilation.id}"
                val nestedRootGetter = ImportGetter.Root<I>(nestedRootName)

                CompilationScopeImpl(nestedCompilation, nestedRootGetter).use { scope ->
                    scope.contribute(nestedCompilation, reference)
                }
            }
        }

        ExportResolvable(compilation, exporter)
    }

    override fun <I, E> Invocable<I, E>.invoke(reference: Reference<I>): Reference<E> =
        invoke(this, reference)

    override fun <E> Invocable<Unit, E>.invoke(): Reference<E> = invoke(this, UnitResolvable)

    override fun <I> Invocable<I, Unit>.invoke(reference: Reference<I>) {
        val _ = invoke(this, reference)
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