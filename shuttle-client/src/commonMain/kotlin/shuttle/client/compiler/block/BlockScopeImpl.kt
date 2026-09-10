package shuttle.client.compiler.block

import shuttle.client.compiler.block.BlockScope.ValProp
import shuttle.client.compiler.block.BlockScope.VarProp
import shuttle.client.compiler.controlflow.Do
import shuttle.client.compiler.controlflow.DoControlFlow
import shuttle.client.compiler.controlflow.If
import shuttle.client.compiler.controlflow.Loop
import shuttle.client.compiler.controlflow.LoopControlFlow
import shuttle.client.compiler.controlflow.When
import shuttle.client.compiler.evaluation.Evaluatable
import shuttle.client.compiler.exception.Try
import shuttle.client.compiler.exception.TryImpl
import shuttle.client.primitives.BooleanPrimitive
import shuttle.client.primitives.ByteArrayPrimitive
import shuttle.client.primitives.BytePrimitive
import shuttle.client.primitives.CharPrimitive
import shuttle.client.primitives.DoublePrimitive
import shuttle.client.primitives.FloatPrimitive
import shuttle.client.primitives.IntPrimitive
import shuttle.client.primitives.LongPrimitive
import shuttle.client.primitives.NullableStringPrimitive
import shuttle.client.primitives.Primitive
import shuttle.client.primitives.ShortPrimitive
import shuttle.client.primitives.StringPrimitive
import shuttle.client.compiler.references.ArgumentReference
import shuttle.client.compiler.references.ConstantVariable
import shuttle.client.compiler.references.InitializedVariable
import shuttle.client.compiler.references.OutputArgument
import shuttle.client.compiler.references.ReadableVariable
import shuttle.client.compiler.references.Reference.Argument
import shuttle.client.compiler.references.Reference.Output
import shuttle.client.compiler.references.UninitializedVariable
import shuttle.client.compiler.references.UnitReference
import shuttle.client.exports.OutputExporter
import shuttle.client.invocable.Invocable
import shuttle.client.invocable.InvocableImpl
import shuttle.client.invocable.InvocableImpl.Companion.impl
import shuttle.closeable.UnsafeCloseableScope
import shuttle.value.Value

internal class BlockScopeImpl(val block: Block) :
    BlockScope,
    UnsafeCloseableScope() {

    ///////////////////////////////////////////////////////////////////////////
    // Runtime
    ///////////////////////////////////////////////////////////////////////////

    override fun Abort(resultCode: Int): Nothing {
        TODO("Not yet implemented")
    }

    ///////////////////////////////////////////////////////////////////////////
    // Invocation
    ///////////////////////////////////////////////////////////////////////////

    private fun <In, Exp, Out> invoke(
        invocable: InvocableImpl<In, *, Exp, Out>,
        input: Argument<In>
    ): Output<Out> = notClosed {
        val variables = mutableMapOf<String, UninitializedVariable<*>>()
        val exportResolver = OutputExporter(variables)

        val importResolver = when (input) {
            is ArgumentReference -> input.createResolver()
        }

        val invocationBlock = block.detached(invocable.name)
        val export = invocable.contribute(invocationBlock, importResolver, exportResolver)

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

    private fun <T, P: Primitive<T>> createConstantProperty(
        value: Value<T>,
        primitiveConstructor: (ReadableVariable<T>) -> P
    ): ValProp<P> = notClosed {
        ConstantVariable.Property(block.variables, value, primitiveConstructor)
    }

    override fun Val(value: Boolean): ValProp<BooleanPrimitive> =
        createConstantProperty(Value.OfBoolean(value), ::BooleanPrimitive)

    override fun Val(value: Byte): ValProp<BytePrimitive> =
        createConstantProperty(Value.OfByte(value), ::BytePrimitive)

    override fun Val(value: Short): ValProp<ShortPrimitive> =
        createConstantProperty(Value.OfShort(value), ::ShortPrimitive)

    override fun Val(value: Int): ValProp<IntPrimitive> =
        createConstantProperty(Value.OfInt(value), ::IntPrimitive)

    override fun Val(value: Long): ValProp<LongPrimitive> =
        createConstantProperty(Value.OfLong(value), ::LongPrimitive)

    override fun Val(value: Float): ValProp<FloatPrimitive> =
        createConstantProperty(Value.OfFloat(value), ::FloatPrimitive)

    override fun Val(value: Double): ValProp<DoublePrimitive> =
        createConstantProperty(Value.OfDouble(value), ::DoublePrimitive)

    override fun Val(value: Char): ValProp<CharPrimitive> =
        createConstantProperty(Value.OfChar(value), ::CharPrimitive)

    override fun Val(value: String): ValProp<StringPrimitive> =
        createConstantProperty(Value.OfString(value), ::StringPrimitive)

    override fun Val(value: String?): ValProp<NullableStringPrimitive> =
        createConstantProperty(Value.OfNullableString(value), ::NullableStringPrimitive)

    override fun Val(value: ByteArray): ValProp<ByteArrayPrimitive> =
        createConstantProperty(Value.OfByteArray(value), ::ByteArrayPrimitive)

    ///////////////////////////////////////////////////////////////////////////
    // Initialized local references
    ///////////////////////////////////////////////////////////////////////////

    private fun <T, P: Primitive<T>> createInitializedProperty(
        initialValue: Value<T>,
        primitiveConstructor: (ReadableVariable<T>) -> P
    ): VarProp<P> = notClosed {
        InitializedVariable.Property(block, initialValue, primitiveConstructor)
    }

    override fun Var(initialValue: Boolean): VarProp<BooleanPrimitive> =
        createInitializedProperty(Value.OfBoolean(initialValue), ::BooleanPrimitive)

    override fun Var(initialValue: Byte): VarProp<BytePrimitive> =
        createInitializedProperty(Value.OfByte(initialValue), ::BytePrimitive)

    override fun Var(initialValue: Short): VarProp<ShortPrimitive> =
        createInitializedProperty(Value.OfShort(initialValue), ::ShortPrimitive)

    override fun Var(initialValue: Int): VarProp<IntPrimitive> =
        createInitializedProperty(Value.OfInt(initialValue), ::IntPrimitive)

    override fun Var(initialValue: Long): VarProp<LongPrimitive> =
        createInitializedProperty(Value.OfLong(initialValue), ::LongPrimitive)

    override fun Var(initialValue: Float): VarProp<FloatPrimitive> =
        createInitializedProperty(Value.OfFloat(initialValue), ::FloatPrimitive)

    override fun Var(initialValue: Double): VarProp<DoublePrimitive> =
        createInitializedProperty(Value.OfDouble(initialValue), ::DoublePrimitive)

    override fun Var(initialValue: Char): VarProp<CharPrimitive> =
        createInitializedProperty(Value.OfChar(initialValue), ::CharPrimitive)

    override fun Var(initialValue: String): VarProp<StringPrimitive> =
        createInitializedProperty(Value.OfString(initialValue), ::StringPrimitive)

    override fun Var(initialValue: String?): VarProp<NullableStringPrimitive> =
        createInitializedProperty(Value.OfNullableString(initialValue), ::NullableStringPrimitive)

    override fun Var(initialValue: ByteArray): VarProp<ByteArrayPrimitive> =
        createInitializedProperty(Value.OfByteArray(initialValue), ::ByteArrayPrimitive)

    ///////////////////////////////////////////////////////////////////////////
    // Exception
    ///////////////////////////////////////////////////////////////////////////

    override fun Try(body: BlockScope.() -> Unit): Try = notClosed {
        TryImpl(block.detached("try"), body)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Control flow
    ///////////////////////////////////////////////////////////////////////////

    override fun If(
        evaluatable: Evaluatable,
        body: @BlockDsl (BlockScope.() -> Unit)
    ): If {
        TODO("Not yet implemented")
    }

    override fun When(body: @BlockDsl (When.() -> When.Else)) {
        TODO("Not yet implemented")
    }

    override fun For(body: @BlockDsl (BlockScope.(Loop) -> Unit)) {
        TODO("Not yet implemented")
    }

    override fun While(
        evaluatable: Evaluatable,
        body: @BlockDsl (BlockScope.(Loop) -> Unit)
    ): Unit = LoopControlFlow(block.detached("while")).run {
        applyConditions(evaluatable)
        applyBody(body)
    }

    override fun Do(body: BlockScope.(Loop) -> Unit): Do = notClosed {
        DoControlFlow(block.detached("do"), body)
    }
}