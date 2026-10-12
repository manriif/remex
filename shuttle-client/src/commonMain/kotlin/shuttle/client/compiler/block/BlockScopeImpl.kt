package shuttle.client.compiler.block

import shuttle.client.compiler.block.BlockScope.ConstantProperty
import shuttle.client.compiler.block.BlockScope.MutableProperty
import shuttle.client.compiler.controlflow.exception.Try
import shuttle.client.compiler.controlflow.exception.TryImpl
import shuttle.client.compiler.controlflow.iteration.Do
import shuttle.client.compiler.controlflow.iteration.DoImpl
import shuttle.client.compiler.controlflow.iteration.Loop
import shuttle.client.compiler.controlflow.iteration.forLoop
import shuttle.client.compiler.controlflow.iteration.whileLoop
import shuttle.client.compiler.controlflow.selection.If
import shuttle.client.compiler.controlflow.selection.IfImpl
import shuttle.client.compiler.controlflow.selection.WhenScope
import shuttle.client.compiler.controlflow.selection.WhenScopeImpl
import shuttle.client.compiler.enumeration.Enumerable
import shuttle.client.compiler.evaluation.BooleanReference
import shuttle.client.compiler.expression.Expression
import shuttle.client.compiler.expression.ExpressionInternal.Companion.impl
import shuttle.client.compiler.literal.LiteralScope
import shuttle.client.compiler.literal.LiteralScopeImpl
import shuttle.client.compiler.primitive.PrimitiveMetadata
import shuttle.client.compiler.primitive.array.ByteArrayReference
import shuttle.client.compiler.primitive.char.CharReference
import shuttle.client.compiler.primitive.number.ByteReference
import shuttle.client.compiler.primitive.number.DoubleReference
import shuttle.client.compiler.primitive.number.FloatReference
import shuttle.client.compiler.primitive.number.IntReference
import shuttle.client.compiler.primitive.number.LongReference
import shuttle.client.compiler.primitive.number.ShortReference
import shuttle.client.compiler.primitive.string.StringReference
import shuttle.client.compiler.reference.PrimitiveReference.Companion.impl
import shuttle.client.compiler.reference.Reference.Primitive
import shuttle.client.compiler.variable.ConstantVariable
import shuttle.client.compiler.variable.LocalVariable
import shuttle.client.compiler.variable.WritableVariable
import shuttle.client.exports.ExportAdapterDescriptorScope
import shuttle.client.exports.ExportEntry
import shuttle.client.exports.ExportInterceptor
import shuttle.client.invocable.Invocable
import shuttle.client.invocable.InvocableImpl
import shuttle.client.invocable.InvocableImpl.Companion.impl
import shuttle.closeable.UnsafeCloseableScope
import kotlin.reflect.KProperty
import kotlin.reflect.KProperty1

internal class BlockScopeImpl<R : Any>(
    private val block: Block<R>,
    private val interceptor: ReturnInterceptor<R>,
    private val returnMarker: BlockMarker
) : BlockScope<R>,
    LiteralScope by LiteralScopeImpl,
    UnsafeCloseableScope() {

    ///////////////////////////////////////////////////////////////////////////
    // Runtime
    ///////////////////////////////////////////////////////////////////////////

    override fun Abort(resultCode: IntReference): Nothing = notClosed {
        throw AbortBlockException(resultCode.impl.source)
    }

    override fun Return(value: R): Nothing = notClosed {
        throw ValueReturnException(returnMarker, interceptor, value)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Invocation
    ///////////////////////////////////////////////////////////////////////////

    private fun <In, Im, E : Any> invoke(
        invocable: InvocableImpl<In, Im, E, *>,
        import: Im
    ): E = notClosed {
        val exports = linkedMapOf<KProperty1<E, Primitive<*, *>>, ExportEntry<E, *>>()
        val childInterceptor = ExportInterceptor(exports)

        val export = ExportAdapterDescriptorScope(block.variables, exports).use { scope ->
            invocable.exportAdapter.run { scope.describe() }
        }

        val childReturnMarker = block.marker("${invocable.name}_return")
        val childBlock = block.detached(invocable.name, childInterceptor, childReturnMarker)

        invocable(childBlock, import, exports.values.map { it.variable })
        childReturnMarker.mark()

        return export
    }

    override fun <I, E : Any> Invocable<*, I, E, *>.invoke(import: I): E = invoke(impl, import)

    override fun <E : Any> Invocable<Unit, Unit, E, *>.invoke(): E = invoke(impl, Unit)

    override fun <I> Invocable<*, I, Unit, Unit>.invoke(import: I) = invoke(impl, import)

    override fun Invocable<Unit, Unit, Unit, Unit>.invoke() = invoke(impl, Unit)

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

    override fun Mutable(initialValue: ByteArray): MutableProperty<ByteArrayReference> =
        createInitializedProperty(byteArray, initialValue)

    ///////////////////////////////////////////////////////////////////////////
    // Uninitialized references
    ///////////////////////////////////////////////////////////////////////////

    private inline fun <T, P : Primitive<T, P>> createUninitializedProperty(
        metadata: PrimitiveMetadata<T, P>,
        property: KProperty<*>,
        pushAndStore: (WritableVariable<T>) -> Unit
    ): MutableProperty<P> = notClosed {
        val variable = block.variables.createUninitialized(property.name, metadata.type)
        pushAndStore(variable)
        LocalVariable.Property(block, metadata.factory) { variable }
    }

    override fun <T, P : Primitive<T, P>> P.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<P> = impl.run {
        createUninitializedProperty(metadata, property) { variable ->
            source.push(block)
            variable.store(block)
        }
    }

    private fun <T, P : Primitive<T, P>> Expression<P>.createUninitializedProperty(
        metadata: PrimitiveMetadata<T, P>,
        property: KProperty<*>
    ): MutableProperty<P> = createUninitializedProperty(metadata, property) { variable ->
        impl.handleBranches { contextBlock, value ->
            value.impl.source.push(contextBlock)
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
        TryImpl(block.detached("try"), body)
    }

    override fun <T> If(
        evaluation: BooleanReference,
        body: @BlockDsl (BlockScope<R>.() -> T)
    ): If<R, T> = notClosed {
        IfImpl(block.detached("if"), evaluation, body)
    }

    override fun <T> When(body: @BlockDsl (WhenScope<R, T>.() -> Unit)) = notClosed {
        WhenScopeImpl<R, T>(block.detached("when")).apply(body)
    }

    override fun Do(body: BlockScope<R>.(Loop) -> Unit): Do = notClosed {
        DoImpl(block.detached("do"), body)
    }

    override fun While(
        evaluation: BooleanReference,
        body: @BlockDsl (BlockScope<R>.(Loop) -> Unit)
    ) = notClosed {
        whileLoop(block.detached("while"), evaluation, body)
    }

    override fun <T> For(
        enumerable: Enumerable<T>,
        body: @BlockDsl (BlockScope<R>.(loop: Loop, value: T) -> Unit)
    ) = notClosed {
        forLoop(block.detached("for"), enumerable, body)
    }
}