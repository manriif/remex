package shuttle.client.compiler.block

import shuttle.client.compiler.block.BlockScope.ValProp
import shuttle.client.compiler.block.BlockScope.VarProp
import shuttle.client.compiler.controlflow.Do
import shuttle.client.compiler.controlflow.DoControlFlow
import shuttle.client.compiler.controlflow.If
import shuttle.client.compiler.controlflow.Loop
import shuttle.client.compiler.controlflow.LoopControlFlow
import shuttle.client.compiler.controlflow.When
import shuttle.client.compiler.enumerables.Enumerable
import shuttle.client.compiler.evaluation.Evaluation
import shuttle.client.compiler.evaluation.EvaluationBase.Companion.impl
import shuttle.client.compiler.exception.Try
import shuttle.client.compiler.exception.TryImpl
import shuttle.client.compiler.instructions.VariableInstructionResolver
import shuttle.client.compiler.numbers.Numeric
import shuttle.client.compiler.numbers.Numeric.Float32
import shuttle.client.compiler.numbers.Numeric.Float64
import shuttle.client.compiler.numbers.Numeric.Int16
import shuttle.client.compiler.numbers.Numeric.Int32
import shuttle.client.compiler.numbers.Numeric.Int64
import shuttle.client.compiler.numbers.Numeric.Int8
import shuttle.client.compiler.numbers.NumericImpl
import shuttle.client.compiler.primitives.BooleanPrimitive
import shuttle.client.compiler.primitives.ByteArrayPrimitive
import shuttle.client.compiler.primitives.BytePrimitive
import shuttle.client.compiler.primitives.CharPrimitive
import shuttle.client.compiler.primitives.DoublePrimitive
import shuttle.client.compiler.primitives.FloatPrimitive
import shuttle.client.compiler.primitives.IntPrimitive
import shuttle.client.compiler.primitives.LongPrimitive
import shuttle.client.compiler.primitives.NullableStringPrimitive
import shuttle.client.compiler.primitives.Primitive
import shuttle.client.compiler.primitives.ShortPrimitive
import shuttle.client.compiler.primitives.StringPrimitive
import shuttle.client.compiler.references.ArgumentReference
import shuttle.client.compiler.references.ConstantVariable
import shuttle.client.compiler.references.LocalVariable
import shuttle.client.compiler.references.OutputArgument
import shuttle.client.compiler.references.ReadableVariable
import shuttle.client.compiler.references.Reference.Argument
import shuttle.client.compiler.references.Reference.Output
import shuttle.client.compiler.references.UninitializedVariable
import shuttle.client.compiler.references.UnitReference
import shuttle.client.exports.OutputExporter
import shuttle.client.imports.BoundImport
import shuttle.client.imports.Import
import shuttle.client.invocable.Invocable
import shuttle.client.invocable.InvocableImpl
import shuttle.client.invocable.InvocableImpl.Companion.impl
import shuttle.closeable.UnsafeCloseableScope
import shuttle.value.Value
import shuttle.value.ValueType
import kotlin.reflect.KProperty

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
        val exporter = OutputExporter(variables)

        val importer = when (input) {
            is ArgumentReference -> input.createImporter()
        }

        val invocationBlock = block.detached(invocable.name)
        val export = invocable.contribute(invocationBlock, importer, exporter)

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

    private fun <T, P : Primitive<T>> createConstantProperty(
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

    private fun <T, P : Primitive<T>> createInitializedProperty(
        initialValue: Value<T>,
        primitiveConstructor: (ReadableVariable<T>) -> P
    ): VarProp<P> = notClosed {
        LocalVariable.Property(block, primitiveConstructor) { name ->
            block.variables.createInitialized(name, initialValue)
        }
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
    // Uninitialized local references
    ///////////////////////////////////////////////////////////////////////////

    private inline fun <T, P : Primitive<T>> createUninitializedProperty(
        property: KProperty<*>,
        type: ValueType<T>,
        noinline primitiveConstructor: (ReadableVariable<T>) -> P,
        load: () -> Unit
    ): VarProp<P> = notClosed {
        val variable = block.variables.createUninitialized(property.name, type)
        load()
        block.addInstruction(VariableInstructionResolver.Store(variable))
        return LocalVariable.Property(block, primitiveConstructor) { variable }
    }

    private fun <T, P : Primitive<T>> Numeric.createUninitializedNumberProperty(
        property: KProperty<*>,
        type: ValueType<T>,
        primitiveConstructor: (ReadableVariable<T>) -> P
    ): VarProp<P> = createUninitializedProperty(
        property = property,
        type = type,
        primitiveConstructor = primitiveConstructor,
        load = {
            when (this) {
                is NumericImpl -> addLoadInstruction(block)
            }
        }
    )

    override fun Evaluation.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): VarProp<BooleanPrimitive> = createUninitializedProperty(
        property = property,
        type = OfBoolean,
        primitiveConstructor = ::BooleanPrimitive,
        load = { impl.addLoadInstruction(block) }
    )

    override fun Int8.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): VarProp<BytePrimitive> = createUninitializedNumberProperty(
        property = property,
        type = OfByte,
        primitiveConstructor = ::BytePrimitive
    )

    override fun Int16.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): VarProp<ShortPrimitive> = createUninitializedNumberProperty(
        property = property,
        type = OfShort,
        primitiveConstructor = ::ShortPrimitive
    )

    override fun Int32.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): VarProp<IntPrimitive> = createUninitializedNumberProperty(
        property = property,
        type = OfInt,
        primitiveConstructor = ::IntPrimitive
    )

    override fun Int64.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): VarProp<LongPrimitive> = createUninitializedNumberProperty(
        property = property,
        type = OfLong,
        primitiveConstructor = ::LongPrimitive
    )

    override fun Float32.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): VarProp<FloatPrimitive> = createUninitializedNumberProperty(
        property = property,
        type = OfFloat,
        primitiveConstructor = ::FloatPrimitive
    )

    override fun Float64.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): VarProp<DoublePrimitive> = createUninitializedNumberProperty(
        property = property,
        type = OfDouble,
        primitiveConstructor = ::DoublePrimitive
    )

    ///////////////////////////////////////////////////////////////////////////
    // Import references
    ///////////////////////////////////////////////////////////////////////////

    override fun <P> Import<P>.getValue(
        thisRef: Any?,
        property: KProperty<*>
    ): P = notClosed {
        when (this) {
            is BoundImport<P> -> getOrCreatePrimitive(block, property.name)
        }
    }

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
        evaluation: Evaluation,
        body: @BlockDsl (BlockScope.() -> Unit)
    ): If {
        TODO("Not yet implemented")
    }

    override fun When(body: @BlockDsl (When.() -> When.Else)) {
        TODO("Not yet implemented")
    }

    override fun Do(body: BlockScope.(Loop) -> Unit): Do = notClosed {
        DoControlFlow(block.detached("do"), body)
    }

    override fun While(
        evaluation: Evaluation,
        body: @BlockDsl (BlockScope.(Loop) -> Unit)
    ): Unit = LoopControlFlow(block.detached("while")).run {
        applyConditions(evaluation)
        applyBody(body)
    }

    override fun <T> For(
        enumerable: Enumerable<T>,
        body: @BlockDsl (BlockScope.(loop: Loop, value: Argument<T>) -> Unit)
    ) {
        TODO("Not yet implemented")
    }
}