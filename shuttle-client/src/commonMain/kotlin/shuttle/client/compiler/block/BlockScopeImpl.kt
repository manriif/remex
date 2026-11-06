package shuttle.client.compiler.block

import kotlin.properties.PropertyDelegateProvider
import kotlin.properties.ReadOnlyProperty
import kotlin.reflect.KMutableProperty
import kotlin.reflect.KProperty
import kotlin.time.Duration
import shuttle.adapter.ExportAdapter
import shuttle.adapter.TransferAdapter
import shuttle.client.adapter.ExporterImpl
import shuttle.client.adapter.ReferenceImporterImpl
import shuttle.client.adapter.ReferenceTransferAdapter
import shuttle.client.compiler.flow.DoWhileScopeImpl
import shuttle.client.compiler.flow.IfImpl
import shuttle.client.compiler.flow.IterationFlow
import shuttle.client.compiler.flow.TryImpl
import shuttle.client.compiler.flow.WhenScopeImpl
import shuttle.client.compiler.literal.LiteralScopeImpl
import shuttle.client.compiler.reference.BuiltinType
import shuttle.client.compiler.reference.CompositeReferenceImpl
import shuttle.client.compiler.reference.DeferredReferenceImpl
import shuttle.client.compiler.reference.FlowCollectorReferenceImpl
import shuttle.client.compiler.reference.FlowReferenceImpl
import shuttle.client.compiler.reference.JobReferenceImpl
import shuttle.client.compiler.reference.MutexReferenceImpl
import shuttle.client.compiler.reference.OptionalModelReferenceImpl
import shuttle.client.compiler.reference.OptionalReferenceImpl
import shuttle.client.compiler.reference.ThrowableReferenceImpl
import shuttle.client.compiler.reference.impl
import shuttle.client.compiler.reference.operand.CreateThrowableOperand
import shuttle.client.compiler.reference.operand.ElementImportSource
import shuttle.client.compiler.variable.LocalVariable
import shuttle.client.dsl.BlockScope
import shuttle.client.dsl.BlockScope.ConstantProvider
import shuttle.client.dsl.BlockScope.MutableProperty
import shuttle.client.dsl.BlockScope.MutableProvider
import shuttle.client.dsl.Expression
import shuttle.client.dsl.ExpressionInternal.Companion.impl
import shuttle.client.dsl.TimedValue
import shuttle.client.dsl.enumerable.Enumerable
import shuttle.client.dsl.enumerable.EnumerableInternal
import shuttle.client.dsl.flow.DoWhileCondition
import shuttle.client.dsl.flow.DoWhileConditionImpl
import shuttle.client.dsl.flow.DoWhileScope
import shuttle.client.dsl.flow.If
import shuttle.client.dsl.flow.LoopControl
import shuttle.client.dsl.flow.Try
import shuttle.client.dsl.flow.WhenScope
import shuttle.client.dsl.literal.LiteralScope
import shuttle.client.dsl.reference.BooleanReference
import shuttle.client.dsl.reference.BuiltinReference
import shuttle.client.dsl.reference.BuiltinReferenceInternal.Companion.impl
import shuttle.client.dsl.reference.ByteArrayReference
import shuttle.client.dsl.reference.ByteReference
import shuttle.client.dsl.reference.CharReference
import shuttle.client.dsl.reference.CompositeReference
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
import shuttle.client.dsl.reference.OptionalModelReference
import shuttle.client.dsl.reference.OptionalReference
import shuttle.client.dsl.reference.Reference
import shuttle.client.dsl.reference.ReferenceInternal
import shuttle.client.dsl.reference.ReferenceInternal.Companion.referenceImpl
import shuttle.client.dsl.reference.ResourceReference
import shuttle.client.dsl.reference.ShortReference
import shuttle.client.dsl.reference.StringReference
import shuttle.client.dsl.reference.ThrowableReference
import shuttle.client.dsl.reference.asReference
import shuttle.client.fault.CatchableImpl.Companion.impl
import shuttle.client.fault.ConcreteCatchable
import shuttle.client.field.ExportField
import shuttle.client.field.ExportFields
import shuttle.client.field.FieldGetter
import shuttle.client.invocable.Invocable
import shuttle.client.invocable.InvocableImpl
import shuttle.client.invocable.InvocableImpl.Companion.impl
import shuttle.instruction.AwaitTaskInstruction
import shuttle.instruction.AwaitTimeoutTaskInstruction
import shuttle.instruction.CancelTaskInstruction
import shuttle.instruction.CloseResourceInstruction
import shuttle.instruction.CreateMutexInstruction
import shuttle.instruction.DelayDurationTimeInstruction
import shuttle.instruction.DelayTimeInstruction
import shuttle.instruction.DropStackInstruction
import shuttle.instruction.EchoRuntimeInstruction
import shuttle.instruction.ElapsedTimeInstruction
import shuttle.instruction.EndTaskInstruction
import shuttle.instruction.IfFalseJumpInstruction
import shuttle.instruction.IfTrueJumpInstruction
import shuttle.instruction.JoinTaskInstruction
import shuttle.instruction.LaunchTaskInstruction
import shuttle.instruction.LockMutexInstruction
import shuttle.instruction.MarkTimeInstruction
import shuttle.instruction.ProduceStreamInstruction
import shuttle.instruction.RequireNotNullRuntimeInstruction
import shuttle.instruction.ReturnTaskInstruction
import shuttle.instruction.ToJumpInstruction
import shuttle.instruction.UnlockMutexInstruction
import shuttle.model.DurationParts
import shuttle.primitive.CompositePrimitive
import shuttle.primitive.IntPrimitive
import shuttle.primitive.LongPrimitive
import shuttle.primitive.OptionalModelPrimitive
import shuttle.service.DurationMapper
import shuttle.utils.closeable.UnsafeCloseableScope
import shuttle.value.ValueType

internal class BlockScopeImpl<R : Any>(
    private val scopeBlock: Block<R>,
    private val scopeInterceptor: ReturnInterceptor<R>,
    private val scopeReturnLabel: Label,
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
        throw ReturnBlockInterruption(scopeReturnLabel, scopeInterceptor, value)
    }

    override fun Echo(message: StringReference) = notClosed {
        message.referenceImpl.operand.emit(scopeBlock)
        scopeBlock.addInstruction(EchoRuntimeInstruction)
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
        val interceptor = ExportInterceptor(exports)

        val export = ExporterImpl(
            getter = FieldGetter.self(),
            fields = ExportFields.locals(scopeBlock.variables, exports)
        ).use { scope ->
            invocable.exportAdapter.run { scope.describe() }
        }

        val returnLabel = scopeBlock.label("${invocable.name}_return")
        val block = scopeBlock.child(invocable.name, interceptor, returnLabel)

        invocable.expandInPlace(block, import, exports)
        returnLabel.place()

        return export
    }

    override fun <I, E : Any> Invocable<*, I, E, *>.invoke(import: I): E = invoke(impl, import)

    override fun <E : Any> Invocable<Unit, Unit, E, *>.invoke(): E = invoke(impl, Unit)

    override fun <I> Invocable<*, I, Unit, Unit>.invoke(import: I) = invoke(impl, import)

    override fun Invocable<Unit, Unit, Unit, Unit>.invoke() = invoke(impl, Unit)

    ///////////////////////////////////////////////////////////////////////////
    // Throwable references
    ///////////////////////////////////////////////////////////////////////////

    override fun <T> ConcreteCatchable<*, T>.invoke(
        data: T,
        cause: ThrowableReference<*>?
    ): ThrowableReference<T> = notClosed {
        val operand = CreateThrowableOperand(impl, data, cause?.referenceImpl?.operand)
        ThrowableReferenceImpl(operand, impl, data)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Model references
    ///////////////////////////////////////////////////////////////////////////

    // The presence is true or null, so the null check of the runtime is the check.
    @Suppress("UNCHECKED_CAST")
    override fun <M> OptionalModelPrimitive<M>.OrThrow(): M = notClosed {
        val reference = impl
        reference.presence.referenceImpl.operand.emit(scopeBlock)
        scopeBlock.addInstruction(RequireNotNullRuntimeInstruction)
        scopeBlock.addInstruction(DropStackInstruction)
        reference.model as M
    }

    override fun <M> Optional(model: M): OptionalModelReference<M> = notClosed {
        OptionalModelReferenceImpl(Literal(true), model)
    }

    override fun <M> NullModel(): OptionalModelReference<M> = notClosed {
        OptionalModelReferenceImpl(Null.Boolean, null)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Constant references
    ///////////////////////////////////////////////////////////////////////////

    private fun <T : Any, R : BuiltinReference<R>> createConstant(
        type: BuiltinType<T, R>,
        name: String,
        value: T
    ): R = type(scopeBlock.variables.createConstant(name, type.valueType.toValue(value)))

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
        createMutableProperty { Literal(initialValue) }

    override fun Mutable(initialValue: ByteArray): MutableProvider<ByteArrayReference> =
        createMutableProperty { createConstant(BuiltinType.ByteArray, it, initialValue) }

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
            temporary.scope = scopeBlock.name
            temporary.temporary = false

            return LocalVariable.Property(currentBlock, temporary, this)
        }

        val variable = scopeBlock.variables.createLocal(property.name, reference.valueType)

        reference.operand.emit(scopeBlock)
        variable.initialize(scopeBlock, property)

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
                variable = scopeBlock.variables.createLocal(property.name, branch.valueType)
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
    // Control flow
    ///////////////////////////////////////////////////////////////////////////

    override fun <T> Try(body: BlockScope<R>.() -> T): Try<R, T> = notClosed {
        TryImpl(scopeBlock.child("try")) { it.scoped(body) }
    }

    override fun <T> If(
        condition: Condition,
        body: BlockScope<R>.() -> T
    ): If<R, T> = notClosed {
        IfImpl(scopeBlock.child("if"), condition, body)
    }

    override fun <T> When(body: WhenScope<R, T>.() -> Unit) = notClosed {
        WhenScopeImpl<R, T>(scopeBlock.child("when")).apply(body)
    }

    override fun Do(body: DoWhileScope<R>.(LoopControl) -> DoWhileCondition) = notClosed {
        val block = scopeBlock.child("do_while")
        val flow = IterationFlow(block)
        var doWhileCondition: DoWhileCondition? = null

        flow.applyBody { control ->
            doWhileCondition = DoWhileScopeImpl(this).use { scope ->
                body(scope, control)
            }
        }

        val condition = when (val condition = doWhileCondition) {
            is DoWhileConditionImpl -> condition.condition
            null -> error("DoWhile body never reaches its While condition")
        }

        flow.applyCondition {
            condition.operand.emit(block)
            block.addInstruction { IfTrueJumpInstruction(flow.bodyLabel.index) }
        }
    }

    override fun While(
        condition: Condition,
        body: BlockScope<R>.(LoopControl) -> Unit
    ) = notClosed {
        val block = scopeBlock.child("while")
        val flow = IterationFlow(block)

        flow.applyCondition {
            condition.operand.emit(block)
            block.addInstruction { IfFalseJumpInstruction(flow.endLabel.index) }
        }

        flow.applyBody { loop ->
            body(loop)
            block.addInstruction { ToJumpInstruction(flow.conditionLabel.index) }
        }
    }

    override fun <T> For(
        enumerable: Enumerable<T>,
        body: BlockScope<R>.(control: LoopControl, value: T) -> Unit
    ) = notClosed {
        when (enumerable) {
            is EnumerableInternal -> enumerable.loop(scopeBlock.child("for"), body)
        }
    }

    // Kotlin's repeat, as a For over 0 until times.
    override fun Repeat(times: IntPrimitive, action: BlockScope<R>.(index: IntReference) -> Unit) =
        For(Literal(0).RangeUntil(times.asReference())) { _, index -> action(index) }

    ///////////////////////////////////////////////////////////////////////////
    // Concurrency
    ///////////////////////////////////////////////////////////////////////////

    private inline fun launchTask(
        name: String,
        type: ValueType.JobHandle,
        supervised: Boolean,
        body: (taskBlock: Block<Nothing>) -> Unit
    ): LocalVariable<Int> {
        val endLabel = scopeBlock.label("${name}_end")
        scopeBlock.addInstruction { LaunchTaskInstruction(endLabel.index, supervised) }

        body(scopeBlock.task(name))
        endLabel.place()

        val handle = scopeBlock.variables.createLocal(name, type, temporary = true)
        handle.store(scopeBlock)

        return handle
    }

    override fun Launch(
        supervised: Boolean,
        body: BlockScope<Nothing>.() -> Unit
    ): JobReference = notClosed {
        val handle = launchTask("launch", OfJob, supervised) { block ->
            block.scoped(body)
            block.addInstruction(EndTaskInstruction)
        }

        JobReferenceImpl(handle)
    }

    override fun <T : OptionalReference<*>> Async(
        supervised: Boolean,
        body: BlockScope<T>.() -> Nothing
    ): DeferredReference<T> = notClosed {
        val interceptor = ResultInterceptor<T>()
        val handle = asyncTask(interceptor, supervised, body)

        DeferredReferenceImpl(handle, checkNotNull(interceptor.result))
    }

    // A task ending with the value its body returns.
    private fun <T : OptionalReference<*>> asyncTask(
        interceptor: ResultInterceptor<T>,
        supervised: Boolean,
        body: BlockScope<T>.() -> Nothing
    ): LocalVariable<Int> = launchTask("async", OfDeferred, supervised) { block ->
        val returnLabel = block.label("async_return")
        block.child("body", interceptor, returnLabel).scoped(body)
        returnLabel.place()

        val variable = checkNotNull(interceptor.variable) {
            "Async body never returns. It always aborts or throws."
        }

        variable.emit(block)
        block.addInstruction(ReturnTaskInstruction)
    }

    override fun JobReference.Join() = notClosed {
        referenceImpl.operand.emit(scopeBlock)
        scopeBlock.addInstruction(JoinTaskInstruction)
    }

    override fun JobReference.Cancel() = notClosed {
        referenceImpl.operand.emit(scopeBlock)
        scopeBlock.addInstruction(CancelTaskInstruction)
    }

    override fun JobReference.CancelAndJoin() = notClosed {
        Cancel()
        Join()
    }

    override fun <T : OptionalReference<*>> DeferredReference<T>.Await(): T = notClosed {
        val variable = scopeBlock.variables.createLocal("await", result.valueType, temporary = true)

        operand.emit(scopeBlock)
        scopeBlock.addInstruction(AwaitTaskInstruction)
        variable.store(scopeBlock)

        result.withOperand(variable)
    }

    override fun Mutex(): MutexReference = notClosed {
        val handle = scopeBlock.variables.createLocal("mutex", ValueType.OfMutex, temporary = true)

        scopeBlock.addInstruction(CreateMutexInstruction)
        handle.store(scopeBlock)

        MutexReferenceImpl(handle)
    }

    override fun MutexReference.Lock() = notClosed {
        referenceImpl.operand.emit(scopeBlock)
        scopeBlock.addInstruction(LockMutexInstruction)
    }

    override fun MutexReference.Unlock() = notClosed {
        referenceImpl.operand.emit(scopeBlock)
        scopeBlock.addInstruction(UnlockMutexInstruction)
    }

    override fun <T> MutexReference.WithLock(
        body: BlockScope<R>.() -> T
    ): Expression<T> = notClosed {
        val mutex = this
        mutex.Lock()
        TryImpl(scopeBlock.child("with_lock")) { it.scoped(body) }.Finally { mutex.Unlock() }
    }

    // A supervised task, so its failure reaches the awaiting task like in withTimeoutOrNull.
    override fun <R : BuiltinReference<R>> WithTimeoutOrNull(
        timeout: CompositePrimitive<Duration, DurationMapper>,
        body: BlockScope<R>.() -> Nothing
    ): OptionalReference<R> = notClosed {
        val interceptor = ResultInterceptor<R>()
        val handle = asyncTask(interceptor, supervised = true, body)
        val type = checkNotNull(interceptor.first).impl.type
        val variable = scopeBlock.variables.createLocal("timeout", type.valueType, temporary = true)

        handle.emit(scopeBlock)
        timeout.emitDuration()
        scopeBlock.addInstruction(AwaitTimeoutTaskInstruction)
        variable.store(scopeBlock)

        OptionalReferenceImpl(type, variable)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Time
    ///////////////////////////////////////////////////////////////////////////

    // The body runs in place, like an inline lambda.
    override fun MeasureTime(
        body: BlockScope<R>.() -> Unit
    ): CompositeReference<Duration, DurationMapper> = notClosed {
        val mark = markTime()
        body()
        elapsed(mark)
    }

    // The value is kept as it is when the body ends.
    override fun <T : OptionalReference<*>> MeasureTimedValue(
        body: BlockScope<R>.() -> T
    ): TimedValue<T> = notClosed {
        val mark = markTime()
        val value = body().referenceImpl
        val variable = scopeBlock.variables.createLocal("value", value.valueType, temporary = true)

        value.operand.emit(scopeBlock)
        variable.store(scopeBlock)

        TimedValue(value.withOperand(variable), elapsed(mark))
    }

    override fun Delay(timeMillis: LongPrimitive) = notClosed {
        timeMillis.asReference().referenceImpl.operand.emit(scopeBlock)
        scopeBlock.addInstruction(DelayTimeInstruction)
    }

    override fun Delay(duration: CompositePrimitive<Duration, DurationMapper>) = notClosed {
        duration.emitDuration()
        scopeBlock.addInstruction(DelayDurationTimeInstruction)
    }

    private fun markTime(): LocalVariable<*> {
        val mark = scopeBlock.variables.createLocal("mark", ValueType.OfTimeMark, temporary = true)

        scopeBlock.addInstruction(MarkTimeInstruction)
        mark.store(scopeBlock)

        return mark
    }

    // The elapsed time comes as the leaves of its transfer: the seconds, then the nanoseconds.
    private fun elapsed(mark: LocalVariable<*>): CompositeReference<Duration, DurationMapper> {
        val variables = scopeBlock.variables
        val seconds = variables.createLocal("seconds", ValueType.OfLong, temporary = true)
        val nanoseconds = variables.createLocal("nanoseconds", ValueType.OfInt, temporary = true)

        mark.emit(scopeBlock)
        scopeBlock.addInstruction(ElapsedTimeInstruction)
        nanoseconds.store(scopeBlock)
        seconds.store(scopeBlock)

        val transfer = DurationParts.Transfer(
            seconds = BuiltinType.Long(seconds),
            nanoseconds = BuiltinType.Int(nanoseconds)
        )

        return CompositeReferenceImpl(transfer, DurationParts)
    }

    private fun CompositePrimitive<Duration, DurationMapper>.emitDuration() =
        impl.leaves().forEach { it.operand.emit(scopeBlock) }

    ///////////////////////////////////////////////////////////////////////////
    // Resources
    ///////////////////////////////////////////////////////////////////////////

    override fun ResourceReference<*>.Close() = notClosed {
        referenceImpl.operand.emit(scopeBlock)
        scopeBlock.addInstruction(CloseResourceInstruction)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Streams
    ///////////////////////////////////////////////////////////////////////////

    private fun <M, T> produce(
        adapter: ExportAdapter<T, M>,
        createElement: (importer: ReferenceImporterImpl<M, M>) -> T,
        body: BlockScope<Nothing>.(collector: FlowCollectorReference<T>) -> Unit
    ): FlowReference<T> = notClosed {
        val collector = scopeBlock.variables.createLocal("collector", ValueType.OfFlowCollector)
        val endLabel = scopeBlock.label("produce_end")
        scopeBlock.addInstruction { ProduceStreamInstruction(endLabel.index) }

        val block = scopeBlock.task("produce")
        collector.store(block)
        block.scoped { body(FlowCollectorReferenceImpl(collector, adapter)) }
        block.addInstruction(EndTaskInstruction)
        endLabel.place()

        val flow = scopeBlock.variables.createLocal("produce", ValueType.OfFlow, temporary = true)
        flow.store(scopeBlock)

        FlowReferenceImpl(flow) { iteration ->
            ReferenceImporterImpl<M, M>(ElementImportSource(iteration), FieldGetter.self())
                .use(createElement)
        }
    }

    override fun <M, T> Produce(
        adapter: TransferAdapter<M, T>,
        body: BlockScope<Nothing>.(collector: FlowCollectorReference<T>) -> Unit
    ): FlowReference<T> = produce(adapter, { importer -> adapter.run { importer.create() } }, body)

    override fun <M, T> Produce(
        adapter: ReferenceTransferAdapter<M, T>,
        body: BlockScope<Nothing>.(collector: FlowCollectorReference<T>) -> Unit
    ): FlowReference<T> = produce(adapter, { importer -> adapter.run { importer.create() } }, body)

    override fun <E> FlowCollectorReference<E>.Emit(value: E) = notClosed {
        (this as FlowCollectorReferenceImpl<E>).emit(scopeBlock, value)
    }

    override fun <E> FlowCollectorReference<E>.EmitAll(flow: FlowReference<E>) {
        val collector = this

        For(flow) { _, value ->
            collector.Emit(value)
        }
    }

    // The counter is a temporary, so delegating the result names it instead of copying it.
    override fun FlowReference<*>.Count(): IntReference = notClosed {
        val variable = scopeBlock.variables.createLocal("count", ValueType.OfInt, temporary = true)
        val reference = BuiltinType.Int(variable)
        var count by LocalVariable.Property(currentBlock, variable, reference)

        Literal(0).referenceImpl.operand.emit(scopeBlock)
        variable.store(scopeBlock)

        For(this) { _, _ ->
            count += Literal(1)
        }

        reference
    }

    ///////////////////////////////////////////////////////////////////////////
    // Streams operators
    ///////////////////////////////////////////////////////////////////////////

    private fun <T, U> FlowReference<T>.map(
        transform: BlockScope<Nothing>.(value: T) -> U,
        produce: (
            BlockScope<Nothing>.(collector: FlowCollectorReference<U>) -> Unit
        ) -> FlowReference<U>
    ): FlowReference<U> = produce { collector ->
        For(this@map) { _, value ->
            collector.Emit(transform(value))
        }
    }

    override fun <T, M, U> FlowReference<T>.Map(
        adapter: TransferAdapter<M, U>,
        transform: BlockScope<Nothing>.(value: T) -> U
    ): FlowReference<U> = map(transform) { Produce(adapter, it) }

    override fun <T, M, U> FlowReference<T>.Map(
        adapter: ReferenceTransferAdapter<M, U>,
        transform: BlockScope<Nothing>.(value: T) -> U
    ): FlowReference<U> = map(transform) { Produce(adapter, it) }

    private fun <T> FlowReference<T>.filter(
        produce: (
            BlockScope<Nothing>.(collector: FlowCollectorReference<T>) -> Unit
        ) -> FlowReference<T>,
        predicate: BlockScope<Nothing>.(value: T) -> BooleanReference
    ): FlowReference<T> = produce { collector ->
        For(this@filter) { _, value ->
            If(predicate(value)) {
                collector.Emit(value)
            }
        }
    }

    override fun <M, T> FlowReference<T>.Filter(
        adapter: TransferAdapter<M, T>,
        predicate: BlockScope<Nothing>.(value: T) -> BooleanReference
    ): FlowReference<T> = filter({ Produce(adapter, it) }, predicate)

    override fun <M, T> FlowReference<T>.Filter(
        adapter: ReferenceTransferAdapter<M, T>,
        predicate: BlockScope<Nothing>.(value: T) -> BooleanReference
    ): FlowReference<T> = filter({ Produce(adapter, it) }, predicate)

    private fun <T> FlowReference<T>.take(
        count: IntReference,
        produce: (
            BlockScope<Nothing>.(collector: FlowCollectorReference<T>) -> Unit
        ) -> FlowReference<T>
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
    ): FlowReference<T> = take(count) { Produce(adapter, it) }

    override fun <M, T> FlowReference<T>.Take(
        adapter: ReferenceTransferAdapter<M, T>,
        count: IntReference
    ): FlowReference<T> = take(count) { Produce(adapter, it) }
}