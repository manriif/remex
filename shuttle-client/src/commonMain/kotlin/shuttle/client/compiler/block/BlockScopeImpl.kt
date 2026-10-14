package shuttle.client.compiler.block

import shuttle.client.adapter.ExportAdapterDescriptorScope
import shuttle.client.adapter.ExportEntry
import shuttle.client.adapter.ExportInterceptor
import shuttle.client.compiler.flow.IfImpl
import shuttle.client.compiler.flow.TryImpl
import shuttle.client.compiler.flow.WhenScopeImpl
import shuttle.client.compiler.flow.doWhileLoop
import shuttle.client.compiler.flow.forLoop
import shuttle.client.compiler.flow.whileLoop
import shuttle.client.compiler.reference.PrimitiveType
import shuttle.client.compiler.variable.LocalVariable
import shuttle.client.dsl.BlockScope
import shuttle.client.dsl.BlockScope.ConstantProvider
import shuttle.client.dsl.BlockScope.MutableProperty
import shuttle.client.dsl.BlockScope.MutableProvider
import shuttle.client.dsl.Expression
import shuttle.client.dsl.ExpressionInternal.Companion.impl
import shuttle.client.dsl.LiteralScope
import shuttle.client.dsl.flow.DoWhileCondition
import shuttle.client.dsl.flow.DoWhileScope
import shuttle.client.dsl.flow.If
import shuttle.client.dsl.flow.LoopControl
import shuttle.client.dsl.flow.Try
import shuttle.client.dsl.flow.WhenScope
import shuttle.client.dsl.range.Enumerable
import shuttle.client.dsl.reference.BooleanReference
import shuttle.client.dsl.reference.ByteArrayReference
import shuttle.client.dsl.reference.ByteReference
import shuttle.client.dsl.reference.CharReference
import shuttle.client.dsl.reference.Condition
import shuttle.client.dsl.reference.DoubleReference
import shuttle.client.dsl.reference.FloatReference
import shuttle.client.dsl.reference.IntReference
import shuttle.client.dsl.reference.LongReference
import shuttle.client.dsl.reference.PrimitiveReference
import shuttle.client.dsl.reference.PrimitiveReferenceInternal.Companion.impl
import shuttle.client.dsl.reference.ShortReference
import shuttle.client.dsl.reference.StringReference
import shuttle.client.invocable.Invocable
import shuttle.client.invocable.InvocableImpl
import shuttle.client.invocable.InvocableImpl.Companion.impl
import shuttle.closeable.UnsafeCloseableScope
import kotlin.properties.PropertyDelegateProvider
import kotlin.properties.ReadOnlyProperty
import kotlin.reflect.KProperty
import kotlin.reflect.KProperty1

internal class BlockScopeImpl<R : Any>(
    private val block: Block<R>,
    private val interceptor: ReturnInterceptor<R>,
    private val returnLabel: Label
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
        throw ReturnBlockInterruption(returnLabel, interceptor, value)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Invocation
    ///////////////////////////////////////////////////////////////////////////

    private fun <In, Im, E : Any> invoke(
        invocable: InvocableImpl<In, Im, E, *>,
        import: Im
    ): E = notClosed {
        val exports = linkedMapOf<KProperty1<E, PrimitiveReference<*, *>>, ExportEntry<*>>()
        val childInterceptor = ExportInterceptor(exports)

        val export = ExportAdapterDescriptorScope(block.variables, exports).use { scope ->
            invocable.exportAdapter.run { scope.describe() }
        }

        val childReturnLabel = block.label("${invocable.name}_return")
        val childBlock = block.child(invocable.name, childInterceptor, childReturnLabel)

        invocable.expandInPlace(childBlock, import, exports.values.map { it.variable })
        childReturnLabel.place()

        return export
    }

    override fun <I, E : Any> Invocable<*, I, E, *>.invoke(import: I): E = invoke(impl, import)

    override fun <E : Any> Invocable<Unit, Unit, E, *>.invoke(): E = invoke(impl, Unit)

    override fun <I> Invocable<*, I, Unit, Unit>.invoke(import: I) = invoke(impl, import)

    override fun Invocable<Unit, Unit, Unit, Unit>.invoke() = invoke(impl, Unit)

    ///////////////////////////////////////////////////////////////////////////
    // Constant references
    ///////////////////////////////////////////////////////////////////////////

    private fun <T, R : PrimitiveReference<T, R>> createConstant(
        type: PrimitiveType<T, R>,
        name: String,
        value: T
    ): R = type(block.variables.createConstant(name, type.valueType.toValue(value)))

    private fun <T, R : PrimitiveReference<T, R>> createConstantProperty(
        type: PrimitiveType<T, R>,
        value: T
    ): ConstantProvider<R> = PropertyDelegateProvider { _, property ->
        notClosed {
            val reference = createConstant(type, property.name, value)
            ReadOnlyProperty { _, _ -> reference }
        }
    }

    override fun Constant(value: Boolean): ConstantProvider<BooleanReference> =
        createConstantProperty(boolean, value)

    override fun Constant(value: Byte): ConstantProvider<ByteReference> =
        createConstantProperty(byte, value)

    override fun Constant(value: Short): ConstantProvider<ShortReference> =
        createConstantProperty(short, value)

    override fun Constant(value: Int): ConstantProvider<IntReference> =
        createConstantProperty(int, value)

    override fun Constant(value: Long): ConstantProvider<LongReference> =
        createConstantProperty(long, value)

    override fun Constant(value: Float): ConstantProvider<FloatReference> =
        createConstantProperty(float, value)

    override fun Constant(value: Double): ConstantProvider<DoubleReference> =
        createConstantProperty(double, value)

    override fun Constant(value: Char): ConstantProvider<CharReference> =
        createConstantProperty(char, value)

    override fun Constant(value: String): ConstantProvider<StringReference> =
        createConstantProperty(string, value)

    override fun Constant(value: ByteArray): ConstantProvider<ByteArrayReference> =
        createConstantProperty(byteArray, value)

    ///////////////////////////////////////////////////////////////////////////
    // Mutable references
    ///////////////////////////////////////////////////////////////////////////

    private fun <T, P : PrimitiveReference<T, P>> createMutableProperty(
        initialValue: (name: String) -> P
    ): MutableProvider<P> = PropertyDelegateProvider { thisRef, property ->
        // The initial value is stored at the declaration, so a loop resets it on every iteration.
        initialValue(property.name).provideDelegate(thisRef, property)
    }

    override fun Mutable(initialValue: Boolean): MutableProvider<BooleanReference> =
        createMutableProperty { Literal(initialValue) }

    override fun Mutable(initialValue: Byte): MutableProvider<ByteReference> =
        createMutableProperty { Literal(initialValue) }

    override fun Mutable(initialValue: Short): MutableProvider<ShortReference> =
        createMutableProperty { Literal(initialValue) }

    override fun Mutable(initialValue: Int): MutableProvider<IntReference> =
        createMutableProperty { Literal(initialValue) }

    override fun Mutable(initialValue: Long): MutableProvider<LongReference> =
        createMutableProperty { Literal(initialValue) }

    override fun Mutable(initialValue: Float): MutableProvider<FloatReference> =
        createMutableProperty { Literal(initialValue) }

    override fun Mutable(initialValue: Double): MutableProvider<DoubleReference> =
        createMutableProperty { Literal(initialValue) }

    override fun Mutable(initialValue: Char): MutableProvider<CharReference> =
        createMutableProperty { Literal(initialValue) }

    override fun Mutable(initialValue: String): MutableProvider<StringReference> =
        createMutableProperty { name -> createConstant(string, name, initialValue) }

    override fun Mutable(initialValue: ByteArray): MutableProvider<ByteArrayReference> =
        createMutableProperty { name -> createConstant(byteArray, name, initialValue) }

    ///////////////////////////////////////////////////////////////////////////
    // Variable references
    ///////////////////////////////////////////////////////////////////////////

    override fun <T, P : PrimitiveReference<T, P>> P.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<P> = notClosed {
        val reference = impl
        val variable = block.variables.createLocal(property.name, reference.type.valueType)

        reference.operand.emit(block)
        variable.store(block)

        LocalVariable.Property(block, variable, reference.type(variable))
    }

    override fun <T, R : PrimitiveReference<T, R>> Expression<R>.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<R> = notClosed {
        var variable: LocalVariable<T>? = null
        var type: PrimitiveType<T, R>? = null

        impl.handleBranches { contextBlock, value ->
            val reference = value.impl

            if (variable == null) {
                type = reference.type
                variable = block.variables.createLocal(property.name, type.valueType)
            }

            reference.operand.emit(contextBlock)
            variable.store(contextBlock)
        }

        check(variable != null && type != null) {
            "Expression never yields a value. Every branch returns, aborts or throws."
        }

        LocalVariable.Property(block, variable, type(variable))
    }

    ///////////////////////////////////////////////////////////////////////////
    // Control flow
    ///////////////////////////////////////////////////////////////////////////

    override fun <T> Try(body: BlockScope<R>.() -> T): Try<R, T> = notClosed {
        TryImpl(block.child("try"), body)
    }

    override fun <T> If(
        condition: Condition,
        body: BlockScope<R>.() -> T
    ): If<R, T> = notClosed {
        IfImpl(block.child("if"), condition, body)
    }

    override fun <T> When(body: WhenScope<R, T>.() -> Unit) = notClosed {
        WhenScopeImpl<R, T>(block.child("when")).apply(body)
    }

    override fun DoWhile(body: DoWhileScope<R>.(LoopControl) -> DoWhileCondition) = notClosed {
        doWhileLoop(block.child("do_while"), body)
    }

    override fun While(
        condition: Condition,
        body: BlockScope<R>.(LoopControl) -> Unit
    ) = notClosed {
        whileLoop(block.child("while"), condition, body)
    }

    override fun <T> For(
        enumerable: Enumerable<T>,
        body: BlockScope<R>.(control: LoopControl, value: T) -> Unit
    ) = notClosed {
        forLoop(block.child("for"), enumerable, body)
    }
}