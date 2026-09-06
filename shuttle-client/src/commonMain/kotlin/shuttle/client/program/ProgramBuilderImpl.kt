package shuttle.client.program

import shuttle.client.compiler.Compilation
import shuttle.client.compiler.instructions.VariableInstructionResolver
import shuttle.client.compiler.references.ArgumentReference
import shuttle.client.compiler.references.ConstantVariable
import shuttle.client.compiler.references.InitializedVariable
import shuttle.client.compiler.references.OutputArgument
import shuttle.client.compiler.references.ReadableVariable
import shuttle.client.compiler.references.Reference
import shuttle.client.compiler.references.Reference.Argument
import shuttle.client.compiler.references.Reference.Exportable
import shuttle.client.compiler.references.Reference.Input
import shuttle.client.compiler.references.Reference.Output
import shuttle.client.compiler.references.Reference.Readable
import shuttle.client.compiler.references.UninitializedVariable
import shuttle.client.compiler.references.UnitReference
import shuttle.client.exports.CompositeExport
import shuttle.client.exports.Export
import shuttle.client.exports.ExportResolver
import shuttle.client.exports.NamedExport
import shuttle.client.exports.OutputExportResolver
import shuttle.client.imports.Import
import shuttle.client.imports.ResolvableImport
import shuttle.client.imports.ResolvedImport
import shuttle.client.invocable.Invocable
import shuttle.client.invocable.InvocableImpl
import shuttle.client.invocable.InvocableImpl.Companion.impl
import shuttle.client.program.ProgramBuilder.ValProp
import shuttle.client.program.ProgramBuilder.VarProp
import shuttle.closeable.UnsafeCloseableScope
import shuttle.value.Value
import kotlin.reflect.KProperty

internal class ProgramBuilderImpl<Api>(
    private val compilation: Compilation,
    override val api: Api,
    private val exportResolver: ExportResolver
) : ProgramBuilder<Api>,
    UnsafeCloseableScope() {

    ///////////////////////////////////////////////////////////////////////////
    // Constant global references
    ///////////////////////////////////////////////////////////////////////////

    private fun <T> createConstantProperty(value: Value<T>): ValProp<T> = notClosed {
        ConstantVariable.Property(compilation.variables, value)
    }

    override fun Val(value: Boolean): ValProp<Boolean> =
        createConstantProperty(Value.OfBoolean(value))

    override fun Val(value: Byte): ValProp<Byte> =
        createConstantProperty(Value.OfByte(value))

    override fun Val(value: Short): ValProp<Short> =
        createConstantProperty(Value.OfShort(value))

    override fun Val(value: Int): ValProp<Int> =
        createConstantProperty(Value.OfInt(value))

    override fun Val(value: Long): ValProp<Long> =
        createConstantProperty(Value.OfLong(value))

    override fun Val(value: Float): ValProp<Float> =
        createConstantProperty(Value.OfFloat(value))

    override fun Val(value: Double): ValProp<Double> =
        createConstantProperty(Value.OfDouble(value))

    override fun Val(value: Char): ValProp<Char> =
        createConstantProperty(Value.OfChar(value))

    override fun Val(value: String): ValProp<String> =
        createConstantProperty(Value.OfString(value))

    override fun Val(value: String?): ValProp<String?> =
        createConstantProperty(Value.OfNullableString(value))

    override fun Val(value: ByteArray): ValProp<ByteArray> =
        createConstantProperty(Value.OfByteArray(value))

    ///////////////////////////////////////////////////////////////////////////
    // Initialized local references
    ///////////////////////////////////////////////////////////////////////////

    private fun <T> createInitializedProperty(initialValue: Value<T>): VarProp<T> = notClosed {
        InitializedVariable.Property(compilation, initialValue)
    }

    override fun Var(initialValue: Boolean): VarProp<Boolean> =
        createInitializedProperty(Value.OfBoolean(initialValue))

    override fun Var(initialValue: Byte): VarProp<Byte> =
        createInitializedProperty(Value.OfByte(initialValue))

    override fun Var(initialValue: Short): VarProp<Short> =
        createInitializedProperty(Value.OfShort(initialValue))

    override fun Var(initialValue: Int): VarProp<Int> =
        createInitializedProperty(Value.OfInt(initialValue))

    override fun Var(initialValue: Long): VarProp<Long> =
        createInitializedProperty(Value.OfLong(initialValue))

    override fun Var(initialValue: Float): VarProp<Float> =
        createInitializedProperty(Value.OfFloat(initialValue))

    override fun Var(initialValue: Double): VarProp<Double> =
        createInitializedProperty(Value.OfDouble(initialValue))

    override fun Var(initialValue: Char): VarProp<Char> =
        createInitializedProperty(Value.OfChar(initialValue))

    override fun Var(initialValue: String): VarProp<String> =
        createInitializedProperty(Value.OfString(initialValue))

    override fun Var(initialValue: String?): VarProp<String?> =
        createInitializedProperty(Value.OfNullableString(initialValue))

    override fun Var(initialValue: ByteArray): VarProp<ByteArray> =
        createInitializedProperty(Value.OfByteArray(initialValue))

    ///////////////////////////////////////////////////////////////////////////
    // Import references
    ///////////////////////////////////////////////////////////////////////////

    override fun <T> Import.Resolvable<T>.getValue(
        thisRef: Any?,
        property: KProperty<*>
    ): Input<T> = notClosed {
        when (this) {
            is ResolvableImport<T> -> createReference(property.name)
        }
    }

    override fun <T> Import.Resolved<T>.getValue(
        thisRef: Any?,
        property: KProperty<*>
    ): Readable<T> = notClosed {
        when (this) {
            is ResolvedImport<T> -> getOrCreateVariable(compilation, property.name)
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Invocation
    ///////////////////////////////////////////////////////////////////////////

    private fun <Input, Exp, Output> invoke(
        invocable: InvocableImpl<Input, *, Exp, Output>,
        input: Argument<Input>
    ): Reference.Output<Output> = notClosed {
        val importResolver = when (input) {
            is ArgumentReference -> input.createResolver()
        }

        val propertyExports = linkedMapOf<String, NamedExport<*>>()
        val exportVariables = linkedMapOf<NamedExport<*>, UninitializedVariable<*>>()
        val exportResolver = OutputExportResolver(propertyExports, exportVariables)

        val export = compilation.nested(invocable.name) {
            invocable.contribute(this, importResolver, exportResolver)
        }

        OutputArgument(
            export = export,
            exporter = invocable.exporter,
            exportVariables = exportVariables.toMap()
        )
    }

    override fun <I, O> Invocable<I, O>.invoke(input: Argument<I>): Output<O> =
        invoke(impl, input)

    override fun <O> Invocable<Unit, O>.invoke(): Output<O> =
        invoke(impl, UnitReference)

    override fun <I> Invocable<I, Unit>.invoke(input: Argument<I>) {
        val _ = invoke(impl, input)
    }

    override fun Invocable<Unit, Unit>.invoke() {
        val _ = invoke(impl, UnitReference)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Runtime
    ///////////////////////////////////////////////////////////////////////////

    override fun exit(): Nothing {
        TODO("Not yet implemented")
    }

    ///////////////////////////////////////////////////////////////////////////
    //  Export
    ///////////////////////////////////////////////////////////////////////////

    override fun <T> Exportable<T>.export(): Export<T> {
        val block = compilation.currentBlock

        return when (this) {
            is ReadableVariable -> {
                block.addInstruction(VariableInstructionResolver.Load(this))
                exportResolver.export(compilation, name, type)
            }

            is OutputArgument<*, T> -> CompositeExport(export, exporter, exportVariables.map { entry ->
                block.addInstruction(VariableInstructionResolver.Load(entry.value))
                exportResolver.export(compilation, entry.key.name, entry.value.type)
            })
        }
    }
}