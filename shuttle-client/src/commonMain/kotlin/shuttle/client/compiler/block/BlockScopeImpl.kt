package shuttle.client.compiler.block

import shuttle.adapter.ExportAdapter
import shuttle.adapter.TransferAdapter
import shuttle.client.adapter.ExportFields
import shuttle.client.adapter.ExporterImpl
import shuttle.client.adapter.ReferenceImporterImpl
import shuttle.client.adapter.ReferenceTransferAdapter
import shuttle.client.compiler.flow.IfImpl
import shuttle.client.compiler.flow.TryImpl
import shuttle.client.compiler.flow.WhenScopeImpl
import shuttle.client.compiler.flow.doWhileLoop
import shuttle.client.compiler.flow.forLoop
import shuttle.client.compiler.flow.whileLoop
import shuttle.client.compiler.literal.LiteralScopeImpl
import shuttle.client.compiler.reference.BuiltinType
import shuttle.client.compiler.reference.DeferredReferenceImpl
import shuttle.client.compiler.reference.FlowCollectorReferenceImpl
import shuttle.client.compiler.reference.FlowReferenceImpl
import shuttle.client.compiler.reference.JobReferenceImpl
import shuttle.client.compiler.reference.MutexReferenceImpl
import shuttle.client.compiler.reference.ThrowableReferenceImpl
import shuttle.client.compiler.reference.operand.CreateThrowableOperand
import shuttle.client.compiler.reference.operand.ElementImportSource
import shuttle.client.compiler.variable.LocalVariable
import shuttle.client.dsl.BlockScope
import shuttle.client.dsl.BlockScope.ConstantProvider
import shuttle.client.dsl.BlockScope.MutableProperty
import shuttle.client.dsl.BlockScope.MutableProvider
import shuttle.client.dsl.Expression
import shuttle.client.dsl.ExpressionInternal.Companion.impl
import shuttle.client.dsl.enumerable.Enumerable
import shuttle.client.dsl.flow.DoWhileCondition
import shuttle.client.dsl.flow.DoWhileScope
import shuttle.client.dsl.flow.If
import shuttle.client.dsl.flow.LoopControl
import shuttle.client.dsl.flow.Try
import shuttle.client.dsl.flow.WhenScope
import shuttle.client.dsl.literal.LiteralScope
import shuttle.client.dsl.reference.BooleanReference
import shuttle.client.dsl.reference.BuiltinReference
import shuttle.client.dsl.reference.ByteArrayReference
import shuttle.client.dsl.reference.ByteReference
import shuttle.client.dsl.reference.CharReference
import shuttle.client.dsl.reference.Condition
import shuttle.client.dsl.reference.DeferredReference
import shuttle.client.dsl.reference.DoubleReference
import shuttle.client.dsl.reference.FloatReference
import shuttle.client.dsl.reference.FlowCollectorReference
import shuttle.client.dsl.reference.FlowReference
import shuttle.client.dsl.reference.IntReference
import shuttle.client.dsl.reference.JobReference
import shuttle.client.dsl.reference.LongReference
import shuttle.client.dsl.reference.MutexReference
import shuttle.client.dsl.reference.OptionalReference
import shuttle.client.dsl.reference.Reference
import shuttle.client.dsl.reference.ReferenceInternal
import shuttle.client.dsl.reference.ReferenceInternal.Companion.referenceImpl
import shuttle.client.dsl.reference.ShortReference
import shuttle.client.dsl.reference.StringReference
import shuttle.client.dsl.reference.ThrowableReference
import shuttle.client.fault.Catchable
import shuttle.client.fault.CatchableImpl.Companion.impl
import shuttle.client.field.ExportField
import shuttle.client.field.FieldGetter
import shuttle.client.invocable.Invocable
import shuttle.client.invocable.InvocableImpl
import shuttle.client.invocable.InvocableImpl.Companion.impl
import shuttle.closeable.UnsafeCloseableScope
import shuttle.instruction.AwaitTaskInstruction
import shuttle.instruction.CancelTaskInstruction
import shuttle.instruction.CreateMutexInstruction
import shuttle.instruction.EchoRuntimeInstruction
import shuttle.instruction.EndTaskInstruction
import shuttle.instruction.JoinTaskInstruction
import shuttle.instruction.LaunchTaskInstruction
import shuttle.instruction.LockMutexInstruction
import shuttle.instruction.ProduceStreamInstruction
import shuttle.instruction.ReturnTaskInstruction
import shuttle.instruction.UnlockMutexInstruction
import shuttle.primitive.BooleanPrimitive
import shuttle.primitive.ByteArrayPrimitive
import shuttle.primitive.BytePrimitive
import shuttle.primitive.CharPrimitive
import shuttle.primitive.DoublePrimitive
import shuttle.primitive.FloatPrimitive
import shuttle.primitive.IntPrimitive
import shuttle.primitive.LongPrimitive
import shuttle.primitive.OptionalPrimitive
import shuttle.primitive.ShortPrimitive
import shuttle.primitive.StringPrimitive
import shuttle.value.ValueType
import kotlin.jvm.JvmName
import kotlin.properties.PropertyDelegateProvider
import kotlin.properties.ReadOnlyProperty
import kotlin.reflect.KMutableProperty
import kotlin.reflect.KProperty

internal class BlockScopeImpl<R : Any>(
    private val block: Block<R>,
    private val interceptor: ReturnInterceptor<R>,
    private val returnLabel: Label,
    private val currentBlock: CurrentBlock
) : BlockScope<R>,
    LiteralScope by LiteralScopeImpl,
    UnsafeCloseableScope() {

    ///////////////////////////////////////////////////////////////////////////
    // Runtime
    ///////////////////////////////////////////////////////////////////////////

    override fun Abort(exitCode: IntReference): Nothing = notClosed {
        throw AbortBlockInterruption(exitCode.referenceImpl.operand)
    }

    override fun Throw(throwable: ThrowableReference<*>): Nothing = notClosed {
        throw ThrowBlockInterruption(throwable.referenceImpl.operand)
    }

    override fun Return(value: R): Nothing = notClosed {
        throw ReturnBlockInterruption(returnLabel, interceptor, value)
    }

    override fun Echo(message: StringReference) = notClosed {
        message.referenceImpl.operand.emit(block)
        block.addInstruction(EchoRuntimeInstruction)
    }

    override fun Echo(message: String) = Echo(Literal(message))

    ///////////////////////////////////////////////////////////////////////////
    // Invocation
    ///////////////////////////////////////////////////////////////////////////

    private fun <In, Im, E : Any> invoke(
        invocable: InvocableImpl<In, Im, E, *>,
        import: Im
    ): E = notClosed {
        val exports = mutableListOf<ExportField<E>>()
        val childInterceptor = ReturnInterceptor(exports)

        val export = ExporterImpl(
            getter = FieldGetter.self(),
            fields = ExportFields.locals(block.variables, exports)
        ).use { scope ->
            invocable.exportAdapter.run { scope.describe() }
        }

        val childReturnLabel = block.label("${invocable.name}_return")
        val childBlock = block.child(invocable.name, childInterceptor, childReturnLabel)

        invocable.expandInPlace(childBlock, import, exports)
        childReturnLabel.place()

        return export
    }

    override fun <I, E : Any> Invocable<*, I, E, *>.invoke(import: I): E = invoke(impl, import)

    override fun <E : Any> Invocable<Unit, Unit, E, *>.invoke(): E = invoke(impl, Unit)

    override fun <I> Invocable<*, I, Unit, Unit>.invoke(import: I) = invoke(impl, import)

    override fun Invocable<Unit, Unit, Unit, Unit>.invoke() = invoke(impl, Unit)

    ///////////////////////////////////////////////////////////////////////////
    // Throwable references
    ///////////////////////////////////////////////////////////////////////////

    override fun <T> Catchable<*, T>.invoke(
        data: T,
        cause: ThrowableReference<*>?
    ): ThrowableReference<T> = notClosed {
        val operand = CreateThrowableOperand(impl, data, cause?.referenceImpl?.operand)
        ThrowableReferenceImpl(operand, impl, data)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Constant references
    ///////////////////////////////////////////////////////////////////////////

    private fun <T : Any, R : BuiltinReference<R>> createConstant(
        type: BuiltinType<T, R>,
        name: String,
        value: T
    ): R = type(block.variables.createConstant(name, type.valueType.toValue(value)))

    private fun <T : Any, R : BuiltinReference<R>> createConstantProperty(
        type: BuiltinType<T, R>,
        value: T
    ): ConstantProvider<R> = PropertyDelegateProvider { _, property ->
        notClosed {
            val reference = createConstant(type, property.name, value)
            ReadOnlyProperty { _, _ -> reference }
        }
    }

    override fun Constant(value: Boolean): ConstantProvider<BooleanReference> =
        createConstantProperty(BuiltinType.Boolean, value)

    override fun Constant(value: Byte): ConstantProvider<ByteReference> =
        createConstantProperty(BuiltinType.Byte, value)

    override fun Constant(value: Short): ConstantProvider<ShortReference> =
        createConstantProperty(BuiltinType.Short, value)

    override fun Constant(value: Int): ConstantProvider<IntReference> =
        createConstantProperty(BuiltinType.Int, value)

    override fun Constant(value: Long): ConstantProvider<LongReference> =
        createConstantProperty(BuiltinType.Long, value)

    override fun Constant(value: Float): ConstantProvider<FloatReference> =
        createConstantProperty(BuiltinType.Float, value)

    override fun Constant(value: Double): ConstantProvider<DoubleReference> =
        createConstantProperty(BuiltinType.Double, value)

    override fun Constant(value: Char): ConstantProvider<CharReference> =
        createConstantProperty(BuiltinType.Char, value)

    override fun Constant(value: String): ConstantProvider<StringReference> =
        createConstantProperty(BuiltinType.String, value)

    override fun Constant(value: ByteArray): ConstantProvider<ByteArrayReference> =
        createConstantProperty(BuiltinType.ByteArray, value)

    ///////////////////////////////////////////////////////////////////////////
    // Mutable references
    ///////////////////////////////////////////////////////////////////////////

    private fun <P : BuiltinReference<P>> createMutableProperty(
        initialValue: (name: String) -> P
    ): MutableProvider<P> = PropertyDelegateProvider { thisRef, property ->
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
        createMutableProperty { name -> createConstant(BuiltinType.String, name, initialValue) }

    override fun Mutable(initialValue: ByteArray): MutableProvider<ByteArrayReference> =
        createMutableProperty { name -> createConstant(BuiltinType.ByteArray, name, initialValue) }

    ///////////////////////////////////////////////////////////////////////////
    // Reference references
    ///////////////////////////////////////////////////////////////////////////

    override fun <R : Reference> R.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<R> = notClosed {
        val reference = referenceImpl
        val temporary = reference.operand as? LocalVariable<*>

        // Names the result in place instead of copying it. A var still needs its own cell.
        if (temporary != null && temporary.temporary && property !is KMutableProperty<*>) {
            temporary.name = property.name
            temporary.scope = block.name
            temporary.temporary = false

            return LocalVariable.Property(currentBlock, temporary, this)
        }

        val variable = block.variables.createLocal(property.name, reference.valueType)

        reference.operand.emit(block)
        variable.initialize(block, property)

        LocalVariable.Property(currentBlock, variable, reference.withOperand(variable))
    }

    override fun <R : Reference> Expression<R>.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<R> = notClosed {
        var variable: LocalVariable<*>? = null
        var reference: ReferenceInternal<R>? = null

        impl.handleBranches { contextBlock, value ->
            val branch = value.referenceImpl

            if (variable == null) {
                reference = branch
                variable = block.variables.createLocal(property.name, branch.valueType)
            }

            branch.operand.emit(contextBlock)
            variable.initialize(contextBlock, property)
        }

        check(variable != null && reference != null) {
            "Expression never yields a value: every branch returns, aborts or throws"
        }

        LocalVariable.Property(currentBlock, variable, reference.withOperand(variable))
    }

    ///////////////////////////////////////////////////////////////////////////
    // Casting
    ///////////////////////////////////////////////////////////////////////////

    override fun BooleanPrimitive.asReference(): BooleanReference = this as BooleanReference

    override fun BytePrimitive.asReference(): ByteReference = this as ByteReference

    override fun ShortPrimitive.asReference(): ShortReference = this as ShortReference

    override fun IntPrimitive.asReference(): IntReference = this as IntReference

    override fun LongPrimitive.asReference(): LongReference = this as LongReference

    override fun FloatPrimitive.asReference(): FloatReference = this as FloatReference

    override fun DoublePrimitive.asReference(): DoubleReference = this as DoubleReference

    override fun CharPrimitive.asReference(): CharReference = this as CharReference

    override fun StringPrimitive.asReference(): StringReference = this as StringReference

    override fun ByteArrayPrimitive.asReference(): ByteArrayReference = this as ByteArrayReference

    @Suppress("INAPPLICABLE_JVM_NAME", "UNCHECKED_CAST")
    @JvmName("optionalBooleanAsReference")
    override fun OptionalPrimitive<BooleanPrimitive>.asReference():
        OptionalReference<BooleanReference> = this as OptionalReference<BooleanReference>

    @Suppress("INAPPLICABLE_JVM_NAME", "UNCHECKED_CAST")
    @JvmName("optionalByteAsReference")
    override fun OptionalPrimitive<BytePrimitive>.asReference():
        OptionalReference<ByteReference> = this as OptionalReference<ByteReference>

    @Suppress("INAPPLICABLE_JVM_NAME", "UNCHECKED_CAST")
    @JvmName("optionalShortAsReference")
    override fun OptionalPrimitive<ShortPrimitive>.asReference():
        OptionalReference<ShortReference> = this as OptionalReference<ShortReference>

    @Suppress("INAPPLICABLE_JVM_NAME", "UNCHECKED_CAST")
    @JvmName("optionalIntAsReference")
    override fun OptionalPrimitive<IntPrimitive>.asReference():
        OptionalReference<IntReference> = this as OptionalReference<IntReference>

    @Suppress("INAPPLICABLE_JVM_NAME", "UNCHECKED_CAST")
    @JvmName("optionalLongAsReference")
    override fun OptionalPrimitive<LongPrimitive>.asReference():
        OptionalReference<LongReference> = this as OptionalReference<LongReference>

    @Suppress("INAPPLICABLE_JVM_NAME", "UNCHECKED_CAST")
    @JvmName("optionalFloatAsReference")
    override fun OptionalPrimitive<FloatPrimitive>.asReference():
        OptionalReference<FloatReference> = this as OptionalReference<FloatReference>

    @Suppress("INAPPLICABLE_JVM_NAME", "UNCHECKED_CAST")
    @JvmName("optionalDoubleAsReference")
    override fun OptionalPrimitive<DoublePrimitive>.asReference():
        OptionalReference<DoubleReference> = this as OptionalReference<DoubleReference>

    @Suppress("INAPPLICABLE_JVM_NAME", "UNCHECKED_CAST")
    @JvmName("optionalCharAsReference")
    override fun OptionalPrimitive<CharPrimitive>.asReference():
        OptionalReference<CharReference> = this as OptionalReference<CharReference>

    @Suppress("INAPPLICABLE_JVM_NAME", "UNCHECKED_CAST")
    @JvmName("optionalStringAsReference")
    override fun OptionalPrimitive<StringPrimitive>.asReference():
        OptionalReference<StringReference> = this as OptionalReference<StringReference>

    @Suppress("INAPPLICABLE_JVM_NAME", "UNCHECKED_CAST")
    @JvmName("optionalByteArrayAsReference")
    override fun OptionalPrimitive<ByteArrayPrimitive>.asReference():
        OptionalReference<ByteArrayReference> = this as OptionalReference<ByteArrayReference>

    ///////////////////////////////////////////////////////////////////////////
    // Control flow
    ///////////////////////////////////////////////////////////////////////////

    override fun <T> Try(body: BlockScope<R>.() -> T): Try<R, T> = notClosed {
        TryImpl(block.child("try")) { it.scoped(body) }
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

    ///////////////////////////////////////////////////////////////////////////
    // Concurrency
    ///////////////////////////////////////////////////////////////////////////

    private inline fun <T> launchTask(
        name: String,
        type: ValueType.JobHandle,
        supervised: Boolean,
        body: (taskBlock: Block<R>) -> T
    ): Pair<LocalVariable<Int>, T> {
        val endLabel = block.label("${name}_end")
        block.addInstruction { LaunchTaskInstruction(endLabel.index, supervised) }

        val result = body(block.task(name))
        endLabel.place()

        val handle = block.variables.createLocal(name, type, temporary = true)
        handle.store(block)

        return handle to result
    }

    override fun Launch(
        supervised: Boolean,
        body: BlockScope<R>.() -> Unit
    ): JobReference = notClosed {
        val (handle, _) = launchTask("launch", ValueType.OfJob, supervised) { taskBlock ->
            taskBlock.scoped(body)
            taskBlock.addInstruction(EndTaskInstruction)
        }

        JobReferenceImpl(handle)
    }

    override fun <T : OptionalReference<*>> Async(
        supervised: Boolean,
        body: BlockScope<R>.() -> T
    ): DeferredReference<T> = notClosed {
        val (handle, result) = launchTask("async", ValueType.OfDeferred, supervised) { taskBlock ->
            taskBlock.scoped(body).getOrNull()?.referenceImpl?.also { result ->
                result.operand.emit(taskBlock)
                taskBlock.addInstruction(ReturnTaskInstruction)
            }
        }

        checkNotNull(result) {
            "Async body never yields a value. It always aborts or throws."
        }

        DeferredReferenceImpl(handle, result)
    }

    override fun JobReference.Join() = notClosed {
        referenceImpl.operand.emit(block)
        block.addInstruction(JoinTaskInstruction)
    }

    override fun JobReference.Cancel() = notClosed {
        referenceImpl.operand.emit(block)
        block.addInstruction(CancelTaskInstruction)
    }

    override fun JobReference.CancelAndJoin() = notClosed {
        Cancel()
        Join()
    }

    override fun <T : OptionalReference<*>> DeferredReference<T>.Await(): T = notClosed {
        val variable = block.variables.createLocal("await", result.valueType, temporary = true)

        operand.emit(block)
        block.addInstruction(AwaitTaskInstruction)
        variable.store(block)

        result.withOperand(variable)
    }

    override fun Mutex(): MutexReference = notClosed {
        val handle = block.variables.createLocal("mutex", ValueType.OfMutex, temporary = true)

        block.addInstruction(CreateMutexInstruction)
        handle.store(block)

        MutexReferenceImpl(handle)
    }

    override fun MutexReference.Lock() = notClosed {
        referenceImpl.operand.emit(block)
        block.addInstruction(LockMutexInstruction)
    }

    override fun MutexReference.Unlock() = notClosed {
        referenceImpl.operand.emit(block)
        block.addInstruction(UnlockMutexInstruction)
    }

    override fun <T> MutexReference.WithLock(
        body: BlockScope<R>.() -> T
    ): Expression<T> = notClosed {
        val mutex = this
        mutex.Lock()
        TryImpl(block.child("with_lock")) { it.scoped(body) }.Finally { mutex.Unlock() }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Streams
    ///////////////////////////////////////////////////////////////////////////

    private fun <M, T> produce(
        adapter: ExportAdapter<T, M>,
        createElement: (importer: ReferenceImporterImpl<M, M>) -> T,
        body: BlockScope<R>.(collector: FlowCollectorReference<T>) -> Unit
    ): FlowReference<T> = notClosed {
        val collector = block.variables.createLocal("collector", ValueType.OfFlowCollector)
        val endLabel = block.label("produce_end")
        block.addInstruction { ProduceStreamInstruction(endLabel.index) }

        val taskBlock = block.task("produce")
        collector.store(taskBlock)
        taskBlock.scoped { body(FlowCollectorReferenceImpl(collector, adapter)) }
        taskBlock.addInstruction(EndTaskInstruction)
        endLabel.place()

        val flow = block.variables.createLocal("produce", ValueType.OfFlow, temporary = true)
        flow.store(block)

        FlowReferenceImpl(flow) { iteration ->
            ReferenceImporterImpl<M, M>(ElementImportSource(iteration), FieldGetter.self())
                .use(createElement)
        }
    }

    override fun <M, T> Produce(
        adapter: TransferAdapter<M, T>,
        body: BlockScope<R>.(collector: FlowCollectorReference<T>) -> Unit
    ): FlowReference<T> = produce(adapter, { importer -> adapter.run { importer.create() } }, body)

    override fun <M, T> Produce(
        adapter: ReferenceTransferAdapter<M, T>,
        body: BlockScope<R>.(collector: FlowCollectorReference<T>) -> Unit
    ): FlowReference<T> = produce(adapter, { importer -> adapter.run { importer.create() } }, body)

    override fun <E> FlowCollectorReference<E>.Emit(value: E) = notClosed {
        (this as FlowCollectorReferenceImpl<E>).emit(block, value)
    }

    override fun <E> FlowCollectorReference<E>.EmitAll(flow: FlowReference<E>) {
        val collector = this

        For(flow) { _, value ->
            collector.Emit(value)
        }
    }

    // The counter is a temporary, so delegating the result names it instead of copying it.
    override fun FlowReference<*>.Count(): IntReference = notClosed {
        val variable = block.variables.createLocal("count", ValueType.OfInt, temporary = true)
        val reference = BuiltinType.Int(variable)
        var count by LocalVariable.Property(currentBlock, variable, reference)

        Literal(0).referenceImpl.operand.emit(block)
        variable.store(block)

        For(this) { _, _ ->
            count += Literal(1)
        }

        reference
    }

    ///////////////////////////////////////////////////////////////////////////
    // Streams operators
    ///////////////////////////////////////////////////////////////////////////

    private fun <T, U> FlowReference<T>.map(
        produce: (BlockScope<R>.(collector: FlowCollectorReference<U>) -> Unit) -> FlowReference<U>,
        transform: BlockScope<R>.(value: T) -> U
    ): FlowReference<U> = produce { collector ->
        For(this@map) { _, value ->
            collector.Emit(transform(value))
        }
    }

    override fun <T, M, U> FlowReference<T>.Map(
        adapter: TransferAdapter<M, U>,
        transform: BlockScope<R>.(value: T) -> U
    ): FlowReference<U> = map({ body -> Produce(adapter, body) }, transform)

    override fun <T, M, U> FlowReference<T>.Map(
        adapter: ReferenceTransferAdapter<M, U>,
        transform: BlockScope<R>.(value: T) -> U
    ): FlowReference<U> = map({ body -> Produce(adapter, body) }, transform)

    private fun <T> FlowReference<T>.filter(
        produce: (BlockScope<R>.(collector: FlowCollectorReference<T>) -> Unit) -> FlowReference<T>,
        predicate: BlockScope<R>.(value: T) -> BooleanReference
    ): FlowReference<T> = produce { collector ->
        For(this@filter) { _, value ->
            If(predicate(value)) {
                collector.Emit(value)
            }
        }
    }

    override fun <M, T> FlowReference<T>.Filter(
        adapter: TransferAdapter<M, T>,
        predicate: BlockScope<R>.(value: T) -> BooleanReference
    ): FlowReference<T> = filter({ body -> Produce(adapter, body) }, predicate)

    override fun <M, T> FlowReference<T>.Filter(
        adapter: ReferenceTransferAdapter<M, T>,
        predicate: BlockScope<R>.(value: T) -> BooleanReference
    ): FlowReference<T> = filter({ body -> Produce(adapter, body) }, predicate)

    private fun <T> FlowReference<T>.take(
        produce: (BlockScope<R>.(collector: FlowCollectorReference<T>) -> Unit) -> FlowReference<T>,
        count: IntReference
    ): FlowReference<T> = produce { collector ->
        val limit by count

        If(limit GreaterThan Literal(0)) {
            var taken by Mutable(0)

            For(this@take) { loop, value ->
                collector.Emit(value)
                taken += Literal(1)

                If(taken GreaterThanOrEqual limit) {
                    loop.Break()
                }
            }
        }
    }

    override fun <M, T> FlowReference<T>.Take(
        adapter: TransferAdapter<M, T>,
        count: IntReference
    ): FlowReference<T> = take({ body -> Produce(adapter, body) }, count)

    override fun <M, T> FlowReference<T>.Take(
        adapter: ReferenceTransferAdapter<M, T>,
        count: IntReference
    ): FlowReference<T> = take({ body -> Produce(adapter, body) }, count)
}