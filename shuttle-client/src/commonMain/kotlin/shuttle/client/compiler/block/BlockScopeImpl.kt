package shuttle.client.compiler.block

import shuttle.client.compiler.Compilation
import shuttle.client.compiler.block.BlockScope.ValProp
import shuttle.client.compiler.block.BlockScope.VarProp
import shuttle.client.compiler.controlflow.Do
import shuttle.client.compiler.controlflow.If
import shuttle.client.compiler.controlflow.Loop
import shuttle.client.compiler.controlflow.When
import shuttle.client.compiler.evaluation.Evaluation
import shuttle.client.compiler.exception.Try
import shuttle.client.compiler.exception.TryImpl
import shuttle.client.compiler.references.ArgumentReference
import shuttle.client.compiler.references.ConstantVariable
import shuttle.client.compiler.references.InitializedVariable
import shuttle.client.compiler.references.OutputArgument
import shuttle.client.compiler.references.Reference.Argument
import shuttle.client.compiler.references.Reference.Output
import shuttle.client.compiler.references.UninitializedVariable
import shuttle.client.compiler.references.UnitReference
import shuttle.client.exports.OutputExporter
import shuttle.client.invocable.Invocable
import shuttle.client.invocable.InvocableImpl
import shuttle.client.invocable.InvocableImpl.Companion.impl
import shuttle.closeable.CloseableScope
import shuttle.value.Value

internal class BlockScopeImpl(
    val compilation: Compilation,
    val block: Block,
    val scope: CloseableScope
) : BlockScope {

    ///////////////////////////////////////////////////////////////////////////
    // Invocation
    ///////////////////////////////////////////////////////////////////////////

    private fun <In, Exp, Out> invoke(
        invocable: InvocableImpl<In, *, Exp, Out>,
        input: Argument<In>
    ): Output<Out> = scope.notClosed {
        val variables = mutableMapOf<String, UninitializedVariable<*>>()
        val exportResolver = OutputExporter(variables)

        val importResolver = when (input) {
            is ArgumentReference -> input.createResolver()
        }

        val export = compilation.named(invocable.name) { nestedCompilation ->
            invocable.contribute(nestedCompilation, block, importResolver, exportResolver)
        }

        OutputArgument(
            export = export,
            exportMapper = invocable.exportMapper,
            variables = variables.toMap(),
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
    // Constant global references
    ///////////////////////////////////////////////////////////////////////////

    private fun <T> createConstantProperty(value: Value<T>): ValProp<T> = scope.notClosed {
        ConstantVariable.Property(block.variables, value)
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

    private fun <T> createInitProperty(initialValue: Value<T>): VarProp<T> = scope.notClosed {
        InitializedVariable.Property(block, initialValue)
    }

    override fun Var(initialValue: Boolean): VarProp<Boolean> =
        createInitProperty(Value.OfBoolean(initialValue))

    override fun Var(initialValue: Byte): VarProp<Byte> =
        createInitProperty(Value.OfByte(initialValue))

    override fun Var(initialValue: Short): VarProp<Short> =
        createInitProperty(Value.OfShort(initialValue))

    override fun Var(initialValue: Int): VarProp<Int> =
        createInitProperty(Value.OfInt(initialValue))

    override fun Var(initialValue: Long): VarProp<Long> =
        createInitProperty(Value.OfLong(initialValue))

    override fun Var(initialValue: Float): VarProp<Float> =
        createInitProperty(Value.OfFloat(initialValue))

    override fun Var(initialValue: Double): VarProp<Double> =
        createInitProperty(Value.OfDouble(initialValue))

    override fun Var(initialValue: Char): VarProp<Char> =
        createInitProperty(Value.OfChar(initialValue))

    override fun Var(initialValue: String): VarProp<String> =
        createInitProperty(Value.OfString(initialValue))

    override fun Var(initialValue: String?): VarProp<String?> =
        createInitProperty(Value.OfNullableString(initialValue))

    override fun Var(initialValue: ByteArray): VarProp<ByteArray> =
        createInitProperty(Value.OfByteArray(initialValue))

    ///////////////////////////////////////////////////////////////////////////
    // Exception
    ///////////////////////////////////////////////////////////////////////////

    override fun Try(body: BlockScope.() -> Unit): Try = scope.notClosed {
        val impl = TryImpl(block, body)
        block.addCloseable(impl)
        return impl
    }

    ///////////////////////////////////////////////////////////////////////////
    // Control flow
    ///////////////////////////////////////////////////////////////////////////

    override fun Do(body: BlockScope.() -> Unit): Do {
        TODO("Not yet implemented")
    }

    override fun While(
        evaluation: Evaluation,
        body: Loop.() -> Unit
    ) {
        TODO("Not yet implemented")
    }

    override fun For(body: Loop.() -> Unit) {
        TODO("Not yet implemented")
    }

    override fun If(
        evaluation: Evaluation,
        body: BlockScope.() -> Unit
    ): If {
        TODO("Not yet implemented")
    }

    override fun When(body: When.() -> When.Else) {
        TODO("Not yet implemented")
    }

    override fun Return(): Nothing {
        TODO("Not yet implemented")
    }
}