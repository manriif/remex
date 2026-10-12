package shuttle.client.compiler.block

import shuttle.client.dsl.BlockScope.ConstantProperty
import shuttle.client.dsl.BlockScope.MutableProperty
import shuttle.client.dsl.flow.Try
import shuttle.client.compiler.flow.TryImpl
import shuttle.client.dsl.flow.DoWhile
import shuttle.client.compiler.flow.DoWhileImpl
import shuttle.client.dsl.flow.LoopControl
import shuttle.client.dsl.flow.If
import shuttle.client.compiler.flow.IfImpl
import shuttle.client.dsl.flow.WhenScope
import shuttle.client.compiler.flow.WhenScopeImpl
import shuttle.client.dsl.range.Enumerable
import shuttle.client.compiler.flow.forLoop
import shuttle.client.compiler.flow.whileLoop
import shuttle.client.dsl.reference.BooleanReference
import shuttle.client.dsl.Expression
import shuttle.client.dsl.ExpressionInternal.Companion.impl
import shuttle.client.dsl.LiteralScope
import shuttle.client.compiler.literal.LiteralScopeImpl
import shuttle.client.compiler.reference.PrimitiveType
import shuttle.client.dsl.reference.ByteArrayReference
import shuttle.client.dsl.reference.CharReference
import shuttle.client.dsl.reference.ByteReference
import shuttle.client.dsl.reference.DoubleReference
import shuttle.client.dsl.reference.FloatReference
import shuttle.client.dsl.reference.IntReference
import shuttle.client.dsl.reference.LongReference
import shuttle.client.dsl.reference.ShortReference
import shuttle.client.dsl.reference.StringReference
import shuttle.client.dsl.reference.PrimitiveReferenceInternal.Companion.impl
import shuttle.client.dsl.reference.PrimitiveReference
import shuttle.client.compiler.variable.ConstantVariable
import shuttle.client.compiler.variable.LocalVariable
import shuttle.client.compiler.variable.WritableVariable
import shuttle.client.dsl.BlockDsl
import shuttle.client.dsl.BlockScope
import shuttle.client.adapter.ExportAdapterDescriptorScope
import shuttle.client.adapter.ExportEntry
import shuttle.client.adapter.ExportInterceptor
import shuttle.client.invocable.Invocable
import shuttle.client.invocable.InvocableImpl
import shuttle.client.invocable.InvocableImpl.Companion.impl
import shuttle.closeable.UnsafeCloseableScope
import kotlin.reflect.KProperty
import kotlin.reflect.KProperty1

/**
 * TODO reset variables in loop
 */
internal class BlockScopeImpl<R : Any>(
    private val block: Block<R>,
    private val interceptor: ReturnInterceptor<R>,
    private val returnMarker: Label
) : BlockScope<R>,
    LiteralScope by LiteralScopeImpl,
    UnsafeCloseableScope() {

    ///////////////////////////////////////////////////////////////////////////
    // Runtime
    ///////////////////////////////////////////////////////////////////////////

    override fun Abort(exitCode: IntReference): Nothing = notClosed {
        throw AbortBlockInterruption(exitCode.impl.operand)
    }

    override fun Return(value: R): Nothing = notClosed {
        throw ReturnBlockInterruption(returnMarker, interceptor, value)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Invocation
    ///////////////////////////////////////////////////////////////////////////

    private fun <In, Im, E : Any> invoke(
        invocable: InvocableImpl<In, Im, E, *>,
        import: Im
    ): E = notClosed {
        val exports = linkedMapOf<KProperty1<E, PrimitiveReference<*, *>>, ExportEntry<E, *>>()
        val childInterceptor = ExportInterceptor(exports)

        val export = ExportAdapterDescriptorScope(block.variables, exports).use { scope ->
            invocable.exportAdapter.run { scope.describe() }
        }

        val childReturnMarker = block.marker("${invocable.name}_return")
        val childBlock = block.child(invocable.name, childInterceptor, childReturnMarker)

        invocable.expandInPlace(childBlock, import, exports.values.map { it.variable })
        childReturnMarker.place()

        return export
    }

    override fun <I, E : Any> Invocable<*, I, E, *>.invoke(import: I): E = invoke(impl, import)

    override fun <E : Any> Invocable<Unit, Unit, E, *>.invoke(): E = invoke(impl, Unit)

    override fun <I> Invocable<*, I, Unit, Unit>.invoke(import: I) = invoke(impl, import)

    override fun Invocable<Unit, Unit, Unit, Unit>.invoke() = invoke(impl, Unit)

    ///////////////////////////////////////////////////////////////////////////
    // Constant references
    ///////////////////////////////////////////////////////////////////////////

    private fun <T, R : PrimitiveReference<T, R>> createConstantProperty(
        type: PrimitiveType<T, R>,
        value: T
    ): ConstantProperty<R> = notClosed {
        ConstantVariable.Property(block.variables, type.valueType.toValue(value), type::invoke)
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

    override fun Constant(value: ByteArray): ConstantProperty<ByteArrayReference> =
        createConstantProperty(byteArray, value)

    ///////////////////////////////////////////////////////////////////////////
    // Initialized references
    ///////////////////////////////////////////////////////////////////////////

    private fun <T, R : PrimitiveReference<T, R>> createInitializedProperty(
        type: PrimitiveType<T, R>,
        initialValue: T
    ): MutableProperty<R> = notClosed {
        LocalVariable.Property(block, type::invoke) { name ->
            block.variables.createInitialized(name, type.valueType.toValue(initialValue))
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

    override fun Mutable(initialValue: ByteArray): MutableProperty<ByteArrayReference> =
        createInitializedProperty(byteArray, initialValue)

    ///////////////////////////////////////////////////////////////////////////
    // Uninitialized references
    ///////////////////////////////////////////////////////////////////////////

    private inline fun <T, P : PrimitiveReference<T, P>> createUninitializedProperty(
        type: PrimitiveType<T, P>,
        property: KProperty<*>,
        pushAndStore: (WritableVariable<T>) -> Unit
    ): MutableProperty<P> = notClosed {
        val variable = block.variables.createUninitialized(property.name, type.valueType)
        pushAndStore(variable)
        LocalVariable.Property(block, type::invoke) { variable }
    }

    override fun <T, P : PrimitiveReference<T, P>> P.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<P> = impl.run {
        createUninitializedProperty(type, property) { variable ->
            operand.emit(block)
            variable.store(block)
        }
    }

    private fun <T, P : PrimitiveReference<T, P>> Expression<P>.createUninitializedProperty(
        type: PrimitiveType<T, P>,
        property: KProperty<*>
    ): MutableProperty<P> = createUninitializedProperty(type, property) { variable ->
        impl.handleBranches { contextBlock, value ->
            value.impl.operand.emit(contextBlock)
            variable.store(contextBlock)
        }
    }

    override fun Expression<BooleanReference>.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ) = createUninitializedProperty(boolean, property)

    override fun Expression<ByteReference>.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ) = createUninitializedProperty(byte, property)

    override fun Expression<ShortReference>.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ) = createUninitializedProperty(short, property)

    override fun Expression<IntReference>.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ) = createUninitializedProperty(int, property)

    override fun Expression<LongReference>.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ) = createUninitializedProperty(long, property)

    override fun Expression<FloatReference>.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ) = createUninitializedProperty(float, property)

    override fun Expression<DoubleReference>.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ) = createUninitializedProperty(double, property)

    override fun Expression<StringReference>.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ) = createUninitializedProperty(string, property)

    override fun Expression<ByteArrayReference>.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ) = createUninitializedProperty(byteArray, property)

    ///////////////////////////////////////////////////////////////////////////
    // Control flow
    ///////////////////////////////////////////////////////////////////////////

    override fun <T> Try(body: BlockScope<R>.() -> T): Try<R, T> = notClosed {
        TryImpl(block.child("try"), body)
    }

    override fun <T> If(
        condition: BooleanReference,
        body: @BlockDsl (BlockScope<R>.() -> T)
    ): If<R, T> = notClosed {
        IfImpl(block.child("if"), condition, body)
    }

    override fun <T> When(body: @BlockDsl (WhenScope<R, T>.() -> Unit)) = notClosed {
        WhenScopeImpl<R, T>(block.child("when")).apply(body)
    }

    override fun Do(body: BlockScope<R>.(LoopControl) -> Unit): DoWhile = notClosed {
        DoWhileImpl(block.child("do"), body)
    }

    override fun While(
        condition: BooleanReference,
        body: @BlockDsl (BlockScope<R>.(LoopControl) -> Unit)
    ) = notClosed {
        whileLoop(block.child("while"), condition, body)
    }

    override fun <T> For(
        enumerable: Enumerable<T>,
        body: @BlockDsl (BlockScope<R>.(control: LoopControl, value: T) -> Unit)
    ) = notClosed {
        forLoop(block.child("for"), enumerable, body)
    }
}