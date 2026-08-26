package shuttle.client.compiler

import shuttle.client.external.ExportDescriptor
import shuttle.client.external.ExportDescriptorScope
import shuttle.client.external.ImportDescriptor
import shuttle.client.invocable.Invocable
import shuttle.client.invocable.InvocableImpl
import shuttle.client.program.Program
import shuttle.client.reference.ExportResolvable
import shuttle.client.reference.ExportResolver
import shuttle.client.reference.ExportVariable
import shuttle.client.reference.ExportSetter
import shuttle.client.reference.ImportGetter
import shuttle.client.reference.ImportResolvable
import shuttle.client.reference.ImportResolver
import shuttle.client.reference.ImportVariable
import shuttle.client.reference.LocalResolvable
import shuttle.client.reference.LocalVariable
import shuttle.client.reference.Reference
import shuttle.client.reference.UnitReference
import shuttle.client.reference.ValueResolver
import shuttle.client.reference.Variable
import shuttle.client.reference.VariableRegistry
import shuttle.client.reference.impl
import shuttle.closeable.UnsafeCloseableScope
import shuttle.instruction.FunctionScope
import shuttle.value.DataType
import shuttle.value.Value
import kotlin.reflect.KMutableProperty1
import kotlin.reflect.KProperty1
import shuttle.client.compiler.ProgramScope.ReadOnlyResProp as ReadRefProp
import shuttle.client.compiler.ProgramScope.ReadOnlyVarProp as ReadVarProp
import shuttle.client.compiler.ProgramScope.ReadWriteResProp as WriteRefProp
import shuttle.client.compiler.ProgramScope.ReadWriteVarProp as WriteVarProp

internal class ProgramScopeImpl<Imports, Exports>(
    private val compilation: Compilation,
    private val registry: VariableRegistry<Imports, Exports>
) : ProgramScope<Imports, Exports>,
    UnsafeCloseableScope() {

    private val branch: Node.Branch
        get() = compilation.currentBranch

    ///////////////////////////////////////////////////////////////////////////
    // Local variables
    ///////////////////////////////////////////////////////////////////////////

    private fun <T> createLocalVariable(initialValue: Value<T>): WriteVarProp<T> = notClosed {
        LocalVariable.Property(
            compilation = compilation,
            registry = registry,
            initialValue = initialValue
        )
    }

    override fun declare(initialValue: Boolean): WriteVarProp<Boolean> =
        createLocalVariable(Value.OfBoolean(initialValue))

    override fun declare(initialValue: Byte): WriteVarProp<Byte> =
        createLocalVariable(Value.OfByte(initialValue))

    override fun declare(initialValue: Short): WriteVarProp<Short> =
        createLocalVariable(Value.OfShort(initialValue))

    override fun declare(initialValue: Int): WriteVarProp<Int> =
        createLocalVariable(Value.OfInt(initialValue))

    override fun declare(initialValue: Long): WriteVarProp<Long> =
        createLocalVariable(Value.OfLong(initialValue))

    override fun declare(initialValue: Float): WriteVarProp<Float> =
        createLocalVariable(Value.OfFloat(initialValue))

    override fun declare(initialValue: Double): WriteVarProp<Double> =
        createLocalVariable(Value.OfDouble(initialValue))

    override fun declare(initialValue: ByteArray): WriteVarProp<ByteArray> =
        createLocalVariable(Value.OfByteArray(initialValue))

    override fun declare(initialValue: String): WriteVarProp<String> =
        createLocalVariable(Value.OfString(initialValue))

    override fun declare(initialValue: String?): WriteVarProp<String?> =
        createLocalVariable(Value.OfNullableString(initialValue))

    ///////////////////////////////////////////////////////////////////////////
    // Import variables
    ///////////////////////////////////////////////////////////////////////////

    override fun imports(): ReadRefProp<Imports> = notClosed {
        ImportResolvable.Property(
            registry = registry,
            resolver = ValueResolver.identity()
        )
    }

    override fun <T> declare(property: KProperty1<Imports, T>): ReadRefProp<T> = notClosed {
        ImportResolvable.Property(
            registry = registry,
            resolver = property
        )
    }

    private fun <T> createImportVariableProperty(
        property: KProperty1<Imports, T>,
        dataType: DataType<T>
    ): ReadVarProp<T> = notClosed {
        ImportVariable.Property(
            compilation = compilation,
            registry = registry,
            dataType = dataType,
            resolver = ImportResolver(
                reader = ImportGetter.Property(
                    resolver = ValueResolver.identity(),
                    property = property
                ),
                encoder = dataType
            )
        )
    }

    override fun declare(property: KProperty1<Imports, Boolean>): ReadVarProp<Boolean> =
        createImportVariableProperty(property, DataType.OfBoolean)

    override fun declare(property: KProperty1<Imports, Byte>): ReadVarProp<Byte> =
        createImportVariableProperty(property, DataType.OfByte)

    override fun declare(property: KProperty1<Imports, Short>): ReadVarProp<Short> =
        createImportVariableProperty(property, DataType.OfShort)

    override fun declare(property: KProperty1<Imports, Int>): ReadVarProp<Int> =
        createImportVariableProperty(property, DataType.OfInt)

    override fun declare(property: KProperty1<Imports, Long>): ReadVarProp<Long> =
        createImportVariableProperty(property, DataType.OfLong)

    override fun declare(property: KProperty1<Imports, Float>): ReadVarProp<Float> =
        createImportVariableProperty(property, DataType.OfFloat)

    override fun declare(property: KProperty1<Imports, Double>): ReadVarProp<Double> =
        createImportVariableProperty(property, DataType.OfDouble)

    override fun declare(property: KProperty1<Imports, ByteArray>): ReadVarProp<ByteArray> =
        createImportVariableProperty(property, DataType.OfByteArray)

    override fun declare(property: KProperty1<Imports, String>): ReadVarProp<String> =
        createImportVariableProperty(property, DataType.OfString)

    override fun declare(property: KProperty1<Imports, String?>): ReadVarProp<String?> =
        createImportVariableProperty(property, DataType.OfNullableString)

    ///////////////////////////////////////////////////////////////////////////
    // Export variables
    ///////////////////////////////////////////////////////////////////////////

    override fun exports(): WriteRefProp<Exports> = notClosed {
        ExportResolvable.Property(
            registry = registry,
            writer = ExportSetter.empty()
        )
    }

    override fun <T> declare(property: KMutableProperty1<Exports, T>): WriteRefProp<T> = notClosed {
        ExportResolvable.Property(
            registry = registry,
            writer = ExportSetter.Property(
                resolver = ValueResolver.identity(),
                property = property
            )
        )
    }

    private fun <T> createExportVariable(
        property: KMutableProperty1<Exports, T>,
        dataType: DataType<T>,
    ): WriteVarProp<T> = notClosed {
        ExportVariable.Property(
            compilation = compilation,
            registry = registry,
            dataType = dataType,
            resolver = ExportResolver(
                writer = ExportSetter.Property(
                    resolver = ValueResolver.identity(),
                    property = property
                ),
                decoder = dataType
            )
        )
    }

    override fun declare(property: KMutableProperty1<Exports, Boolean>): WriteVarProp<Boolean> =
        createExportVariable(property, DataType.OfBoolean)

    override fun declare(property: KMutableProperty1<Exports, Byte>): WriteVarProp<Byte> =
        createExportVariable(property, DataType.OfByte)

    override fun declare(property: KMutableProperty1<Exports, Short>): WriteVarProp<Short> =
        createExportVariable(property, DataType.OfShort)

    override fun declare(property: KMutableProperty1<Exports, Int>): WriteVarProp<Int> =
        createExportVariable(property, DataType.OfInt)

    override fun declare(property: KMutableProperty1<Exports, Long>): WriteVarProp<Long> =
        createExportVariable(property, DataType.OfLong)

    override fun declare(property: KMutableProperty1<Exports, Float>): WriteVarProp<Float> =
        createExportVariable(property, DataType.OfFloat)

    override fun declare(property: KMutableProperty1<Exports, Double>): WriteVarProp<Double> =
        createExportVariable(property, DataType.OfDouble)

    override fun declare(property: KMutableProperty1<Exports, ByteArray>): WriteVarProp<ByteArray> =
        createExportVariable(property, DataType.OfByteArray)

    override fun declare(property: KMutableProperty1<Exports, String>): WriteVarProp<String> =
        createExportVariable(property, DataType.OfString)

    override fun declare(property: KMutableProperty1<Exports, String?>): WriteVarProp<String?> =
        createExportVariable(property, DataType.OfNullableString)

    ///////////////////////////////////////////////////////////////////////////
    // Function
    ///////////////////////////////////////////////////////////////////////////

    private fun <I> loadFunctionVariables(
        reference: ImportResolvable<Imports, I>,
        descriptor: ImportDescriptor<I>
    ) {
    }

    private fun <I, E> invokeFunction(
        scope: FunctionScope,
        identifier: Short,
        importDescriptor: ImportDescriptor<I>,
        exportDescriptor: ExportDescriptor<E>,
        imports: Reference<I>,
    ): Reference<E> {
        when (imports) {
            is Variable -> branch.add(VariableInstructionProvider.Load(imports))
            UnitReference -> Unit
            is ImportResolvable<*, I> -> loadFunctionVariables(imports, importDescriptor)
            is LocalResolvable -> Unit
            is ExportResolvable<*, *> -> Unit
        }

        branch.add(CallInstructionProvider.Function(scope, identifier))

        val exportVariables = mutableListOf<ExportVariable<Exports, *>>()

        ExportDescriptorScope(registry, exportVariables).use { scope ->
            exportDescriptor.run { scope.describe() }
        }

        exportVariables.reversed().forEach { variable ->
            branch.add(VariableInstructionProvider.Store(variable.impl))
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Program
    ///////////////////////////////////////////////////////////////////////////

    private fun <I, E> invokeProgram(
        program: Program<I, E>,
        imports: Reference<I>
    ): Reference<E> {
        TODO()
    }

    ///////////////////////////////////////////////////////////////////////////
    // Invocation
    ///////////////////////////////////////////////////////////////////////////

    private fun <I, E> invoke(
        invocable: Invocable<I, E>,
        imports: Reference<I>
    ): Reference<E> = notClosed {
        when (invocable) {
            is InvocableImpl.OfFunction -> invokeFunction(
                scope = invocable.scope,
                identifier = invocable.identifier,
                importDescriptor = invocable.importDescriptor,
                exportDescriptor = invocable.exportDescriptor,
                imports = imports
            )

            is InvocableImpl.OfProgram -> invokeProgram(
                program = invocable.program,
                imports = imports
            )
        }
    }

    override fun <I, E> Invocable<I, E>.invoke(imports: Reference<I>): Reference<E> =
        invoke(this, imports)

    override fun <I> Invocable<I, Unit>.invoke(imports: Reference<I>) {
        val _ = invoke(this, imports)
    }

    override fun <E> Invocable<Unit, E>.invoke(): Reference<E> = invoke(this, UnitReference)

    override fun Invocable<Unit, Unit>.invoke() {
        val _ = invoke(this, UnitReference)
    }
}