package shuttle.client.compiler.block

import shuttle.client.compiler.array.ByteArrayReference
import shuttle.client.compiler.block.BlockScope.ConstantProperty
import shuttle.client.compiler.block.BlockScope.MutableProperty
import shuttle.client.compiler.char.CharReference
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
import shuttle.client.compiler.expression.Expression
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
import shuttle.client.compiler.reference.OutputReference
import shuttle.client.compiler.reference.PrimitiveMetadata
import shuttle.client.compiler.reference.Reference
import shuttle.client.compiler.reference.Reference.Output
import shuttle.client.compiler.reference.Reference.Primitive
import shuttle.client.compiler.reference.ReferenceInternal
import shuttle.client.compiler.reference.UnitReference
import shuttle.client.compiler.string.NullableStringReference
import shuttle.client.compiler.string.StringReference
import shuttle.client.compiler.variable.ConstantVariable
import shuttle.client.compiler.variable.LocalVariable
import shuttle.client.compiler.variable.UninitializedVariable
import shuttle.client.compiler.variable.WritableVariable
import shuttle.client.exports.OutputExporter
import shuttle.client.imports.BoundImport
import shuttle.client.imports.Import
import shuttle.client.invocable.Invocable
import shuttle.client.invocable.InvocableImpl
import shuttle.closeable.UnsafeCloseableScope
import kotlin.reflect.KProperty
import shuttle.client.compiler.expression.ExpressionInternal.Companion.impl as expressionImpl
import shuttle.client.compiler.reference.PrimitiveReference.Companion.impl as primitiveImpl
import shuttle.client.invocable.InvocableImpl.Companion.impl as invocableImpl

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

        OutputReference(
            export = export,
            mapper = invocable.exportMapper,
            variables = variables.toMap(),
        )
    }

    override fun <I, O> Invocable<I, O>.invoke(input: Reference<I>): Output<O> =
        invoke(invocableImpl, input)

    override fun <O> Invocable<Unit, O>.invoke(): Output<O> =
        invoke(invocableImpl, UnitReference)

    override fun <I> Invocable<I, Unit>.invoke(input: Reference<I>) {
        val _ = invoke(invocableImpl, input)
    }

    override fun Invocable<Unit, Unit>.invoke() {
        val _ = invoke(invocableImpl, UnitReference)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Literals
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
    // Import references
    ///////////////////////////////////////////////////////////////////////////

    override fun <P> Import<P>.getValue(
        thisRef: Any?,
        property: KProperty<*>
    ): P = notClosed {
        when (this) {
            is BoundImport -> getOrCreatePrimitive(block, property.name)
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Constant references
    ///////////////////////////////////////////////////////////////////////////

    private fun <T, R : Primitive<T, R>> createConstantProperty(
        metadata: PrimitiveMetadata<T, R>,
        value: T
    ): ConstantProperty<R> = notClosed {
        ConstantVariable.Property(block.variables, metadata.type.toValue(value), metadata.factory)
    }

    override fun Constant(value: Boolean): ConstantProperty<BooleanReference> =
        createConstantProperty(boolean, value)

    override fun Constant(value: Byte): ConstantProperty<ByteReference> =
        createConstantProperty(byte, value)

    override fun Constant(value: Short): ConstantProperty<ShortReference> =
        createConstantProperty(short, value)

    override fun Constant(value: Int): ConstantProperty<IntReference> =
        createConstantProperty(int, value)

    override fun Constant(value: Long): ConstantProperty<LongReference> =
        createConstantProperty(long, value)

    override fun Constant(value: Float): ConstantProperty<FloatReference> =
        createConstantProperty(float, value)

    override fun Constant(value: Double): ConstantProperty<DoubleReference> =
        createConstantProperty(double, value)

    override fun Constant(value: Char): ConstantProperty<CharReference> =
        createConstantProperty(char, value)

    override fun Constant(value: String): ConstantProperty<StringReference> =
        createConstantProperty(string, value)

    override fun Constant(value: String?): ConstantProperty<NullableStringReference> =
        createConstantProperty(nullableString, value)

    override fun Constant(value: ByteArray): ConstantProperty<ByteArrayReference> =
        createConstantProperty(byteArray, value)

    ///////////////////////////////////////////////////////////////////////////
    // Initialized references
    ///////////////////////////////////////////////////////////////////////////

    private fun <T, R : Primitive<T, R>> createInitializedProperty(
        metadata: PrimitiveMetadata<T, R>,
        initialValue: T
    ): MutableProperty<R> = notClosed {
        LocalVariable.Property(block, metadata.factory) { name ->
            block.variables.createInitialized(name, metadata.type.toValue(initialValue))
        }
    }

    override fun Mutable(initialValue: Boolean): MutableProperty<BooleanReference> =
        createInitializedProperty(boolean, initialValue)

    override fun Mutable(initialValue: Byte): MutableProperty<ByteReference> =
        createInitializedProperty(byte, initialValue)

    override fun Mutable(initialValue: Short): MutableProperty<ShortReference> =
        createInitializedProperty(short, initialValue)

    override fun Mutable(initialValue: Int): MutableProperty<IntReference> =
        createInitializedProperty(int, initialValue)

    override fun Mutable(initialValue: Long): MutableProperty<LongReference> =
        createInitializedProperty(long, initialValue)

    override fun Mutable(initialValue: Float): MutableProperty<FloatReference> =
        createInitializedProperty(float, initialValue)

    override fun Mutable(initialValue: Double): MutableProperty<DoubleReference> =
        createInitializedProperty(double, initialValue)

    override fun Mutable(initialValue: Char): MutableProperty<CharReference> =
        createInitializedProperty(char, initialValue)

    override fun Mutable(initialValue: String): MutableProperty<StringReference> =
        createInitializedProperty(string, initialValue)

    override fun Mutable(initialValue: String?): MutableProperty<NullableStringReference> =
        createInitializedProperty(nullableString, initialValue)

    override fun Mutable(initialValue: ByteArray): MutableProperty<ByteArrayReference> =
        createInitializedProperty(byteArray, initialValue)

    ///////////////////////////////////////////////////////////////////////////
    // Uninitialized references
    ///////////////////////////////////////////////////////////////////////////

    private inline fun <T, P: Primitive<T, P>> createUninitializedProperty(
        metadata: PrimitiveMetadata<T, P>,
        property: KProperty<*>,
        push: (WritableVariable<T>) -> Unit
    ): MutableProperty<P> = notClosed {
        val variable = block.variables.createUninitialized(property.name, metadata.type)
        push(variable)
        LocalVariable.Property(block, metadata.factory) { variable }
    }

    override fun <T, P : Primitive<T, P>> P.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<P> = primitiveImpl.run {
        createUninitializedProperty(metadata, property) { variable ->
            source.push(block)
            block.addInstruction(VariableInstructionResolver.Store(variable))
        }
    }

    private fun <T, P : Primitive<T, P>> Expression<P>.createUninitializedProperty(
        metadata: PrimitiveMetadata<T, P>,
        property: KProperty<*>
    ): MutableProperty<P> = createUninitializedProperty(metadata, property) { variable ->
        expressionImpl.handleBranches { contextBlock, value ->
            value.primitiveImpl.source.push(contextBlock)
            contextBlock.addInstruction(VariableInstructionResolver.Store(variable))
        }
    }

    override fun Expression<BooleanReference>.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ) =
        createUninitializedProperty(boolean, property)

    override fun Expression<ByteReference>.provideDelegate(thisRef: Any?, property: KProperty<*>) =
        createUninitializedProperty(byte, property)

    override fun Expression<ShortReference>.provideDelegate(thisRef: Any?, property: KProperty<*>) =
        createUninitializedProperty(short, property)

    override fun Expression<IntReference>.provideDelegate(thisRef: Any?, property: KProperty<*>) =
        createUninitializedProperty(int, property)

    override fun Expression<LongReference>.provideDelegate(thisRef: Any?, property: KProperty<*>) =
        createUninitializedProperty(long, property)

    override fun Expression<FloatReference>.provideDelegate(thisRef: Any?, property: KProperty<*>) =
        createUninitializedProperty(float, property)

    override fun Expression<DoubleReference>.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ) = createUninitializedProperty(double, property)

    override fun Expression<StringReference>.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ) = createUninitializedProperty(string, property)

    override fun Expression<NullableStringReference>.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ) = createUninitializedProperty(nullableString, property)

    override fun Expression<ByteArrayReference>.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ) = createUninitializedProperty(byteArray, property)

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
        applyEvaluation(evaluation)
        applyBody(body)
    }

    override fun <T> For(
        enumerable: Enumerable<T>,
        body: @BlockDsl (BlockScope.(loop: Loop, value: T) -> Unit)
    ) {
        TODO("Not yet implemented")
    }
}