package shuttle.client.compiler.block

import shuttle.client.compiler.block.BlockScope.ConstantProperty
import shuttle.client.compiler.block.BlockScope.MutableProperty
import shuttle.client.compiler.character.Character
import shuttle.client.compiler.controlflow.iteration.Do
import shuttle.client.compiler.controlflow.iteration.DoImpl
import shuttle.client.compiler.controlflow.selection.If
import shuttle.client.compiler.controlflow.selection.IfImpl
import shuttle.client.compiler.controlflow.iteration.Loop
import shuttle.client.compiler.controlflow.iteration.IterationFlow
import shuttle.client.compiler.controlflow.selection.WhenScopeImpl
import shuttle.client.compiler.controlflow.selection.WhenScope
import shuttle.client.compiler.enumeration.Enumerable
import shuttle.client.compiler.evaluation.BooleanInternalImpl
import shuttle.client.compiler.evaluation.Evaluation
import shuttle.client.compiler.evaluation.EvaluationInternal.Companion.impl
import shuttle.client.compiler.controlflow.exception.Try
import shuttle.client.compiler.controlflow.exception.TryImpl
import shuttle.client.compiler.evaluation.BooleanInternal
import shuttle.client.compiler.evaluation.EvaluationInternal
import shuttle.client.compiler.instruction.VariableInstructionResolver
import shuttle.client.compiler.literal.BooleanLiteral
import shuttle.client.compiler.literal.ByteLiteral
import shuttle.client.compiler.literal.CharLiteral
import shuttle.client.compiler.literal.DoubleLiteral
import shuttle.client.compiler.literal.FloatLiteral
import shuttle.client.compiler.literal.IntLiteral
import shuttle.client.compiler.literal.LongLiteral
import shuttle.client.compiler.literal.ShortLiteral
import shuttle.client.compiler.number.Float32
import shuttle.client.compiler.number.Float64
import shuttle.client.compiler.number.Int16
import shuttle.client.compiler.number.Int32
import shuttle.client.compiler.number.Int64
import shuttle.client.compiler.number.Int8
import shuttle.client.compiler.number.NumericInternal.Companion.impl
import shuttle.client.compiler.reference.ArgumentReference
import shuttle.client.compiler.reference.BooleanPrimitive
import shuttle.client.compiler.reference.BooleanReference
import shuttle.client.compiler.reference.ByteArrayPrimitive
import shuttle.client.compiler.reference.ByteArrayReference
import shuttle.client.compiler.reference.BytePrimitive
import shuttle.client.compiler.reference.ByteReference
import shuttle.client.compiler.reference.CharPrimitive
import shuttle.client.compiler.reference.CharReference
import shuttle.client.compiler.reference.ConstantVariable
import shuttle.client.compiler.reference.DoublePrimitive
import shuttle.client.compiler.reference.DoubleReference
import shuttle.client.compiler.reference.FloatPrimitive
import shuttle.client.compiler.reference.FloatReference
import shuttle.client.compiler.reference.IntPrimitive
import shuttle.client.compiler.reference.IntReference
import shuttle.client.compiler.reference.LocalVariable
import shuttle.client.compiler.reference.LongPrimitive
import shuttle.client.compiler.reference.LongReference
import shuttle.client.compiler.reference.NullableStringPrimitive
import shuttle.client.compiler.reference.NullableStringReference
import shuttle.client.compiler.reference.OutputArgument
import shuttle.client.compiler.reference.ReadableVariable
import shuttle.client.compiler.reference.Reference
import shuttle.client.compiler.reference.Reference.Argument
import shuttle.client.compiler.reference.Reference.Output
import shuttle.client.compiler.reference.Reference.Primitive
import shuttle.client.compiler.reference.ShortPrimitive
import shuttle.client.compiler.reference.ShortReference
import shuttle.client.compiler.reference.StringPrimitive
import shuttle.client.compiler.reference.StringReference
import shuttle.client.compiler.reference.UninitializedVariable
import shuttle.client.compiler.reference.UnitReference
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
    // Unreferenced
    ///////////////////////////////////////////////////////////////////////////

    override fun Literal(value: Boolean): Evaluation = BooleanInternalImpl(BooleanLiteral(value))

    override fun Literal(value: Byte): Int8 = Int8(ByteLiteral(value))

    override fun Literal(value: Short): Int16 = Int16(ShortLiteral(value))

    override fun Literal(value: Int): Int32 = Int32(IntLiteral(value))

    override fun Literal(value: Long): Int64 = Int64(LongLiteral(value))

    override fun Literal(value: Float): Float32 = Float32(FloatLiteral(value))

    override fun Literal(value: Double): Float64 = Float64(DoubleLiteral(value))

    override fun Literal(value: Char): Character = Character(CharLiteral(value))

    ///////////////////////////////////////////////////////////////////////////
    // Constant references
    ///////////////////////////////////////////////////////////////////////////

    private fun <T, R : Reference<T>> createConstantProperty(
        value: Value<T>,
        primitiveConstructor: (ReadableVariable<T>) -> R
    ): ConstantProperty<R> = notClosed {
        ConstantVariable.Property(block.variables, value, primitiveConstructor)
    }

    override fun Constant(value: Boolean): ConstantProperty<BooleanReference> =
        createConstantProperty(Value.OfBoolean(value), ::BooleanPrimitive)

    override fun Constant(value: Byte): ConstantProperty<ByteReference> =
        createConstantProperty(Value.OfByte(value), ::BytePrimitive)

    override fun Constant(value: Short): ConstantProperty<ShortReference> =
        createConstantProperty(Value.OfShort(value), ::ShortPrimitive)

    override fun Constant(value: Int): ConstantProperty<IntReference> =
        createConstantProperty(Value.OfInt(value), ::IntPrimitive)

    override fun Constant(value: Long): ConstantProperty<LongReference> =
        createConstantProperty(Value.OfLong(value), ::LongPrimitive)

    override fun Constant(value: Float): ConstantProperty<FloatReference> =
        createConstantProperty(Value.OfFloat(value), ::FloatPrimitive)

    override fun Constant(value: Double): ConstantProperty<DoubleReference> =
        createConstantProperty(Value.OfDouble(value), ::DoublePrimitive)

    override fun Constant(value: Char): ConstantProperty<CharReference> =
        createConstantProperty(Value.OfChar(value), ::CharPrimitive)

    override fun Constant(value: String): ConstantProperty<StringReference> =
        createConstantProperty(Value.OfString(value), ::StringPrimitive)

    override fun Constant(value: String?): ConstantProperty<NullableStringReference> =
        createConstantProperty(Value.OfNullableString(value), ::NullableStringPrimitive)

    override fun Constant(value: ByteArray): ConstantProperty<ByteArrayReference> =
        createConstantProperty(Value.OfByteArray(value), ::ByteArrayPrimitive)

    ///////////////////////////////////////////////////////////////////////////
    // Initialized references
    ///////////////////////////////////////////////////////////////////////////

    private fun <T, S: StackValueSource, R : Primitive<T, S>> createInitializedProperty(
        initialValue: Value<T>,
        primitiveConstructor: (ReadableVariable<T>) -> R
    ): MutableProperty<R, S> = notClosed {
        LocalVariable.Property(block, primitiveConstructor) { name ->
            block.variables.createInitialized(name, initialValue)
        }
    }

    override fun Mutable(initialValue: Boolean): MutableProperty<BooleanReference, Evaluation> =
        createInitializedProperty(Value.OfBoolean(initialValue)) { BooleanPrimitive(it) }

    override fun Mutable(initialValue: Byte): MutableProperty<ByteReference, Int8> =
        createInitializedProperty(Value.OfByte(initialValue)) { BooleanPrimitive(it) }

    override fun Mutable(initialValue: Short): MutableProperty<ShortReference, Int16> =
        createInitializedProperty(Value.OfShort(initialValue), ::ShortPrimitive)

    override fun Mutable(initialValue: Int): MutableProperty<IntReference, Int32> =
        createInitializedProperty(Value.OfInt(initialValue), ::IntPrimitive)

    override fun Mutable(initialValue: Long): MutableProperty<LongReference, Int64> =
        createInitializedProperty(Value.OfLong(initialValue), ::LongPrimitive)

    override fun Mutable(initialValue: Float): MutableProperty<FloatReference, Float32> =
        createInitializedProperty(Value.OfFloat(initialValue), ::FloatPrimitive)

    override fun Mutable(initialValue: Double): MutableProperty<DoubleReference, Float64> =
        createInitializedProperty(Value.OfDouble(initialValue), ::DoublePrimitive)

    override fun Mutable(initialValue: Char): MutableProperty<CharReference, Character> =
        createInitializedProperty(Value.OfChar(initialValue), ::CharPrimitive)

    override fun Mutable(initialValue: String): MutableProperty<StringReference, StringReference> =
        createInitializedProperty(Value.OfString(initialValue), ::StringPrimitive)

    override fun Mutable(initialValue: String?): MutableProperty<NullableStringReference, NullableStringReference> =
        createInitializedProperty(Value.OfNullableString(initialValue), ::NullableStringPrimitive)

    override fun Mutable(initialValue: ByteArray): MutableProperty<ByteArrayReference, ByteArrayReference> =
        createInitializedProperty(Value.OfByteArray(initialValue), ::ByteArrayPrimitive)

    ///////////////////////////////////////////////////////////////////////////
    // Uninitialized references
    ///////////////////////////////////////////////////////////////////////////

    private fun <T, P : Primitive<T>> createUninitializedProperty(
        source: StackValueSource,
        property: KProperty<*>,
        type: ValueType<T>,
        primitiveConstructor: (ReadableVariable<T>) -> P,
    ): MutableProperty<P> = notClosed {
        val variable = block.variables.createUninitialized(property.name, type)
        source.push(block)
        block.addInstruction(VariableInstructionResolver.Store(variable))
        return LocalVariable.Property(block, primitiveConstructor) { variable }
    }

    override fun Evaluation.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<BooleanReference, Evaluation> =
        createUninitializedProperty(impl, property, OfBoolean, ::BooleanPrimitive)

    override fun Int8.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<ByteReference, Int8> =
        createUninitializedProperty(impl, property, OfByte, ::BytePrimitive)

    override fun Int16.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<ShortReference, Int16> =
        createUninitializedProperty(impl, property, OfShort, ::ShortPrimitive)

    override fun Int32.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<IntReference, Int32> =
        createUninitializedProperty(impl, property, OfInt, ::IntPrimitive)

    override fun Int64.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<LongReference, Int64> =
        createUninitializedProperty(impl, property, OfLong, ::LongPrimitive)

    override fun Float32.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<FloatReference, Float32> =
        createUninitializedProperty(impl, property, OfFloat, ::FloatPrimitive)

    override fun Float64.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<DoubleReference, Float64> =
        createUninitializedProperty(impl, property, OfDouble, ::DoublePrimitive)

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

    override fun <T> Try(body: BlockScope.() -> T): Try<T> = notClosed {
        TryImpl(block.detached("try"), body)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Control flow
    ///////////////////////////////////////////////////////////////////////////

    override fun <T> If(
        evaluation: Evaluation,
        body: @BlockDsl (BlockScope.() -> T)
    ): If<T> = notClosed {
        IfImpl(block.detached("if"), evaluation, body)
    }

    override fun <T> When(body: @BlockDsl (WhenScope<T>.() -> Unit)) = notClosed {
        WhenScopeImpl<T>(block.detached("when"), this).apply(body)
    }

    override fun Do(body: BlockScope.(Loop) -> Unit): Do = notClosed {
        DoImpl(block.detached("do"), body)
    }

    override fun While(
        evaluation: Evaluation,
        body: @BlockDsl (BlockScope.(Loop) -> Unit)
    ): Unit = IterationFlow(block.detached("while")).run {
        applyConditions(evaluation)
        applyBody(body)
    }

    override fun <T> For(
        enumerable: Enumerable<T>,
        body: @BlockDsl (BlockScope.(loop: Loop, value: T) -> Unit)
    ) {
        TODO("Not yet implemented")
    }
}