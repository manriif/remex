package shuttle.client.compiler.block

import shuttle.client.compiler.array.ByteArrayReference
import shuttle.client.compiler.block.BlockScope.ConstantProperty
import shuttle.client.compiler.block.BlockScope.MutableProperty
import shuttle.client.compiler.char.CharReference
import shuttle.client.compiler.expression.Expression
import shuttle.client.compiler.expression.ExpressionInternal.Companion.impl
import shuttle.client.compiler.controlflow.exception.Try
import shuttle.client.compiler.controlflow.exception.TryImpl
import shuttle.client.compiler.controlflow.iteration.Do
import shuttle.client.compiler.controlflow.iteration.DoImpl
import shuttle.client.compiler.controlflow.iteration.IterationFlow
import shuttle.client.compiler.controlflow.iteration.Loop
import shuttle.client.compiler.controlflow.selection.If
import shuttle.client.compiler.controlflow.selection.IfImpl
import shuttle.client.compiler.controlflow.selection.WhenScope
import shuttle.client.compiler.controlflow.selection.WhenScopeImpl
import shuttle.client.compiler.enumeration.Enumerable
import shuttle.client.compiler.evaluation.BooleanReference
import shuttle.client.compiler.instruction.VariableInstructionResolver
import shuttle.client.compiler.literal.BooleanLiteral
import shuttle.client.compiler.literal.ByteLiteral
import shuttle.client.compiler.literal.CharLiteral
import shuttle.client.compiler.literal.DoubleLiteral
import shuttle.client.compiler.literal.FloatLiteral
import shuttle.client.compiler.literal.IntLiteral
import shuttle.client.compiler.literal.LongLiteral
import shuttle.client.compiler.literal.ShortLiteral
import shuttle.client.compiler.number.ByteReference
import shuttle.client.compiler.number.DoubleReference
import shuttle.client.compiler.number.FloatReference
import shuttle.client.compiler.number.IntReference
import shuttle.client.compiler.number.LongReference
import shuttle.client.compiler.number.ShortReference
import shuttle.client.compiler.reference.ReferenceInternal
import shuttle.client.compiler.variable.ConstantVariable
import shuttle.client.compiler.variable.LocalVariable
import shuttle.client.compiler.reference.OutputArgument
import shuttle.client.compiler.reference.PrimitiveReference.Companion.impl
import shuttle.client.compiler.reference.Reference
import shuttle.client.compiler.reference.Reference.Output
import shuttle.client.compiler.reference.Reference.Primitive
import shuttle.client.compiler.variable.UninitializedVariable
import shuttle.client.compiler.reference.UnitReference
import shuttle.client.compiler.string.NullableStringReference
import shuttle.client.compiler.string.StringReference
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
        input: Reference<In>
    ): Output<Out> = notClosed {
        val variables = mutableMapOf<String, UninitializedVariable<*>>()
        val exporter = OutputExporter(variables)

        val importer = when (input) {
            is ReferenceInternal -> input.createImporter()
        }

        val invocationBlock = block.detached(invocable.name)
        val export = invocable.contribute(invocationBlock, importer, exporter)

        OutputArgument(
            export = export,
            exportMapper = invocable.exportMapper,
            variables = variables.toMap(),
        )
    }

    override fun <I, O> Invocable<I, O>.invoke(input: Reference<I>): Output<O> =
        invoke(impl, input)

    override fun <O> Invocable<Unit, O>.invoke(): Output<O> =
        invoke(impl, UnitReference)

    override fun <I> Invocable<I, Unit>.invoke(input: Reference<I>) {
        val _ = invoke(impl, input)
    }

    override fun Invocable<Unit, Unit>.invoke() {
        val _ = invoke(impl, UnitReference)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Unreferenced
    ///////////////////////////////////////////////////////////////////////////

    override fun Literal(value: Boolean): BooleanReference = BooleanReference(BooleanLiteral(value))

    override fun Literal(value: Byte): ByteReference = ByteReference(ByteLiteral(value))

    override fun Literal(value: Short): ShortReference = ShortReference(ShortLiteral(value))

    override fun Literal(value: Int): IntReference = IntReference(IntLiteral(value))

    override fun Literal(value: Long): LongReference = LongReference(LongLiteral(value))

    override fun Literal(value: Float): FloatReference = FloatReference(FloatLiteral(value))

    override fun Literal(value: Double): DoubleReference = DoubleReference(DoubleLiteral(value))

    override fun Literal(value: Char): CharReference = CharReference(CharLiteral(value))

    ///////////////////////////////////////////////////////////////////////////
    // Constant references
    ///////////////////////////////////////////////////////////////////////////

    private fun <R : Primitive<R>> createConstantProperty(
        value: Value<*>,
        factory: (StackValueSource) -> R
    ): ConstantProperty<R> = notClosed {
        ConstantVariable.Property(block.variables, value, factory)
    }

    override fun Constant(value: Boolean): ConstantProperty<BooleanReference> =
        createConstantProperty(Value.OfBoolean(value), ::BooleanReference)

    override fun Constant(value: Byte): ConstantProperty<ByteReference> =
        createConstantProperty(Value.OfByte(value), ::ByteReference)

    override fun Constant(value: Short): ConstantProperty<ShortReference> =
        createConstantProperty(Value.OfShort(value), ::ShortReference)

    override fun Constant(value: Int): ConstantProperty<IntReference> =
        createConstantProperty(Value.OfInt(value), ::IntReference)

    override fun Constant(value: Long): ConstantProperty<LongReference> =
        createConstantProperty(Value.OfLong(value), ::LongReference)

    override fun Constant(value: Float): ConstantProperty<FloatReference> =
        createConstantProperty(Value.OfFloat(value), ::FloatReference)

    override fun Constant(value: Double): ConstantProperty<DoubleReference> =
        createConstantProperty(Value.OfDouble(value), ::DoubleReference)

    override fun Constant(value: Char): ConstantProperty<CharReference> =
        createConstantProperty(Value.OfChar(value), ::CharReference)

    override fun Constant(value: String): ConstantProperty<StringReference> =
        createConstantProperty(Value.OfString(value), ::StringReference)

    override fun Constant(value: String?): ConstantProperty<NullableStringReference> =
        createConstantProperty(Value.OfNullableString(value), ::NullableStringReference)

    override fun Constant(value: ByteArray): ConstantProperty<ByteArrayReference> =
        createConstantProperty(Value.OfByteArray(value), ::ByteArrayReference)

    ///////////////////////////////////////////////////////////////////////////
    // Initialized references
    ///////////////////////////////////////////////////////////////////////////

    private fun <R : Primitive<R>> createInitializedProperty(
        initialValue: Value<*>,
        factory: (StackValueSource) -> R
    ): MutableProperty<R> = notClosed {
        LocalVariable.Property(block, factory) { name ->
            block.variables.createInitialized(name, initialValue)
        }
    }

    override fun Mutable(initialValue: Boolean): MutableProperty<BooleanReference> =
        createInitializedProperty(Value.OfBoolean(initialValue), ::BooleanReference)

    override fun Mutable(initialValue: Byte): MutableProperty<ByteReference> =
        createInitializedProperty(Value.OfByte(initialValue), ::ByteReference)

    override fun Mutable(initialValue: Short): MutableProperty<ShortReference> =
        createInitializedProperty(Value.OfShort(initialValue), ::ShortReference)

    override fun Mutable(initialValue: Int): MutableProperty<IntReference> =
        createInitializedProperty(Value.OfInt(initialValue), ::IntReference)

    override fun Mutable(initialValue: Long): MutableProperty<LongReference> =
        createInitializedProperty(Value.OfLong(initialValue), ::LongReference)

    override fun Mutable(initialValue: Float): MutableProperty<FloatReference> =
        createInitializedProperty(Value.OfFloat(initialValue), ::FloatReference)

    override fun Mutable(initialValue: Double): MutableProperty<DoubleReference> =
        createInitializedProperty(Value.OfDouble(initialValue), ::DoubleReference)

    override fun Mutable(initialValue: Char): MutableProperty<CharReference> =
        createInitializedProperty(Value.OfChar(initialValue), ::CharReference)

    override fun Mutable(initialValue: String): MutableProperty<StringReference> =
        createInitializedProperty(Value.OfString(initialValue), ::StringReference)

    override fun Mutable(initialValue: String?): MutableProperty<NullableStringReference> =
        createInitializedProperty(Value.OfNullableString(initialValue), ::NullableStringReference)

    override fun Mutable(initialValue: ByteArray): MutableProperty<ByteArrayReference> =
        createInitializedProperty(Value.OfByteArray(initialValue), ::ByteArrayReference)

    ///////////////////////////////////////////////////////////////////////////
    // Uninitialized references from another reference
    ///////////////////////////////////////////////////////////////////////////

    private fun <P : Primitive<P>> StackValueSource.Owner.createUninitializedProperty(
        property: KProperty<*>,
        type: ValueType<*>,
        factory: (StackValueSource) -> P,
    ): MutableProperty<P> = notClosed {
        val variable = block.variables.createUninitialized(property.name, type)
        source.push(block)
        block.addInstruction(VariableInstructionResolver.Store(variable))
        return LocalVariable.Property(block, factory) { variable }
    }

    override fun BooleanReference.provideDelegate(thisRef: Any?, property: KProperty<*>) =
        createUninitializedProperty(property, OfBoolean, ::BooleanReference)

    override fun ByteReference.provideDelegate(thisRef: Any?, property: KProperty<*>) =
        createUninitializedProperty(property, OfByte, ::ByteReference)

    override fun ShortReference.provideDelegate(thisRef: Any?, property: KProperty<*>) =
        createUninitializedProperty(property, OfShort, ::ShortReference)

    override fun IntReference.provideDelegate(thisRef: Any?, property: KProperty<*>) =
        createUninitializedProperty(property, OfInt, ::IntReference)

    override fun LongReference.provideDelegate(thisRef: Any?, property: KProperty<*>) =
        createUninitializedProperty(property, OfLong, ::LongReference)

    override fun FloatReference.provideDelegate(thisRef: Any?, property: KProperty<*>) =
        createUninitializedProperty(property, OfFloat, ::FloatReference)

    override fun DoubleReference.provideDelegate(thisRef: Any?, property: KProperty<*>) =
        createUninitializedProperty(property, OfDouble, ::DoubleReference)

    override fun StringReference.provideDelegate(thisRef: Any?, property: KProperty<*>) =
        createUninitializedProperty(property, OfString, ::StringReference)

    override fun NullableStringReference.provideDelegate(thisRef: Any?, property: KProperty<*>) =
        createUninitializedProperty(property, OfNullableString, ::NullableStringReference)

    override fun ByteArrayReference.provideDelegate(thisRef: Any?, property: KProperty<*>) =
        createUninitializedProperty(property, OfByteArray, ::ByteArrayReference)

    ///////////////////////////////////////////////////////////////////////////
    // Uninitialized references from an expression
    ///////////////////////////////////////////////////////////////////////////

    private fun <P : Primitive<P>> Expression<P>.createUninitializedProperty(
        property: KProperty<*>,
        type: ValueType<*>,
        factory: (StackValueSource) -> P,
    ): MutableProperty<P> = notClosed {
        val variable = block.variables.createUninitialized(property.name, type)

        impl.handleBranches { contextBlock, value ->
            value.impl.source.push(contextBlock)
            contextBlock.addInstruction(VariableInstructionResolver.Store(variable))
        }

        return LocalVariable.Property(block, factory) { variable }
    }

    override fun Expression<BooleanReference>.provideDelegate(thisRef: Any?, property: KProperty<*>) =
        createUninitializedProperty(property, OfBoolean, ::BooleanReference)

    override fun Expression<ByteReference>.provideDelegate(thisRef: Any?, property: KProperty<*>) =
        createUninitializedProperty(property, OfByte, ::ByteReference)

    override fun Expression<ShortReference>.provideDelegate(thisRef: Any?, property: KProperty<*>) =
        createUninitializedProperty(property, OfShort, ::ShortReference)

    override fun Expression<IntReference>.provideDelegate(thisRef: Any?, property: KProperty<*>) =
        createUninitializedProperty(property, OfInt, ::IntReference)

    override fun Expression<LongReference>.provideDelegate(thisRef: Any?, property: KProperty<*>) =
        createUninitializedProperty(property, OfLong, ::LongReference)

    override fun Expression<FloatReference>.provideDelegate(thisRef: Any?, property: KProperty<*>) =
        createUninitializedProperty(property, OfFloat, ::FloatReference)

    override fun Expression<DoubleReference>.provideDelegate(thisRef: Any?, property: KProperty<*>) =
        createUninitializedProperty(property, OfDouble, ::DoubleReference)

    override fun Expression<StringReference>.provideDelegate(thisRef: Any?, property: KProperty<*>) =
        createUninitializedProperty(property, OfString, ::StringReference)

    override fun Expression<NullableStringReference>.provideDelegate(thisRef: Any?, property: KProperty<*>) =
        createUninitializedProperty(property, OfNullableString, ::NullableStringReference)

    override fun Expression<ByteArrayReference>.provideDelegate(thisRef: Any?, property: KProperty<*>) =
        createUninitializedProperty(property, OfByteArray, ::ByteArrayReference)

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
    // Control flow
    ///////////////////////////////////////////////////////////////////////////

    override fun <T> Try(body: BlockScope.() -> T): Try<T> = notClosed {
        TryImpl(block.detached("try"), body)
    }

    override fun <T> If(
        evaluation: BooleanReference,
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
        evaluation: BooleanReference,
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