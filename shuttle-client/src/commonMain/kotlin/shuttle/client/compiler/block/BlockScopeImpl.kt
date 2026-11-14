package shuttle.client.compiler.block

import shuttle.client.compiler.flow.EnumWhenImpl
import shuttle.client.compiler.flow.MappedObjectWhenImpl
import shuttle.client.compiler.flow.RangeWhenImpl
import shuttle.client.compiler.flow.SealedObjectWhenImpl
import shuttle.client.compiler.flow.SubjectWhenImpl
import shuttle.client.dsl.flow.RangeWhenScope
import shuttle.client.dsl.flow.SubjectWhenScope
import shuttle.client.dsl.flow.SealedObjectWhenScope
import shuttle.adapter.SealedObjectMapper
import shuttle.reference.SealedObjectReference
import shuttle.client.compiler.reference.twinOf
import shuttle.client.compiler.reference.sealed
import shuttle.client.compiler.reference.SealedReferenceImpl
import shuttle.adapter.SealedTwin
import shuttle.client.dsl.ServiceLambda
import shuttle.client.dsl.flow.Conditional
import shuttle.client.dsl.flow.EnumWhenScope
import shuttle.client.invocable.InvocableFunction
import shuttle.client.invocable.InvocableProgram
import shuttle.reference.EnumReference
import shuttle.reference.SealedReference
import shuttle.client.compiler.flow.SealedWhenImpl
import shuttle.client.dsl.flow.SealedWhenScope
import shuttle.client.compiler.reference.chars
import shuttle.reference.ListReference
import kotlin.jvm.JvmName
import shuttle.value.ValueType.OfString
import shuttle.reference.SetReference
import shuttle.client.dsl.reference.StringBuilderReference
import shuttle.client.compiler.reference.lookup
import shuttle.client.compiler.reference.zip
import shuttle.client.compiler.reference.shuffle
import shuttle.client.compiler.reference.insertAll
import shuttle.client.compiler.reference.StringBuilderImpl
import shuttle.client.compiler.reference.PairReferenceImpl
import shuttle.client.compiler.reference.optional
import shuttle.client.dsl.reference.MutableEntryReference
import shuttle.client.compiler.reference.CollectionReferenceImpl
import shuttle.client.compiler.reference.reversed
import shuttle.client.compiler.reference.sorted
import shuttle.client.compiler.reference.replaceAll
import shuttle.client.compiler.reference.fill
import shuttle.client.compiler.reference.view
import shuttle.client.compiler.reference.concat
import shuttle.client.compiler.reference.append
import shuttle.client.compiler.reference.copy
import shuttle.client.compiler.reference.createdArray
import shuttle.client.compiler.reference.entryView
import shuttle.adapter.ExportAdapter
import shuttle.adapter.Mapper
import shuttle.adapter.Twin
import shuttle.client.adapter.ExporterImpl
import shuttle.client.adapter.ReferenceImportAdapter
import shuttle.client.compiler.Label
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
import shuttle.client.compiler.reference.OptionalReferenceImpl
import shuttle.client.compiler.reference.ThrowableReferenceImpl
import shuttle.client.compiler.reference.add
import shuttle.client.compiler.reference.capability.numeric
import shuttle.client.compiler.reference.clear
import shuttle.client.compiler.reference.created
import shuttle.client.compiler.reference.addAll
import shuttle.client.compiler.reference.createdMap
import shuttle.client.compiler.reference.emptyList
import shuttle.client.compiler.reference.emptyMap
import shuttle.client.compiler.reference.impl
import shuttle.client.compiler.reference.leavesOf
import shuttle.client.compiler.reference.listOfElements
import shuttle.client.compiler.reference.mapLeaves
import shuttle.client.compiler.reference.mapOfEntries
import shuttle.client.compiler.reference.mutable
import shuttle.client.compiler.reference.operand.CreateThrowableOperand
import shuttle.client.compiler.reference.operand.ElementHandle
import shuttle.client.compiler.reference.presentOf
import shuttle.client.compiler.reference.put
import shuttle.client.compiler.reference.putAll
import shuttle.client.compiler.reference.remove
import shuttle.client.compiler.reference.removeAll
import shuttle.client.compiler.reference.removeAt
import shuttle.client.compiler.reference.replace
import shuttle.client.compiler.reference.retainAll
import shuttle.client.compiler.reference.toMutableList
import shuttle.client.compiler.reference.toMutableMap
import shuttle.client.compiler.reference.toMutableSet
import shuttle.client.compiler.reference.write
import shuttle.client.compiler.variable.LocalVariable
import shuttle.client.dsl.BlockDsl
import shuttle.client.dsl.BlockScope
import shuttle.client.dsl.BlockScope.MutableProperty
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
import shuttle.client.dsl.reference.Condition
import shuttle.client.dsl.reference.DeferredReference
import shuttle.client.dsl.reference.JobReference
import shuttle.client.dsl.reference.MutableCollectionReference
import shuttle.client.dsl.reference.MutableListReference
import shuttle.client.dsl.reference.MutableMapReference
import shuttle.client.dsl.reference.MutableSetReference
import shuttle.client.dsl.reference.MutexReference
import shuttle.client.dsl.reference.ReferenceInternal.Companion.referenceImpl
import shuttle.client.dsl.reference.ThrowableReference
import shuttle.client.fault.CatchableImpl.Companion.impl
import shuttle.client.fault.ConcreteCatchable
import shuttle.client.field.ExportField
import shuttle.client.field.pulledFrom
import shuttle.client.field.ExportFields
import shuttle.client.field.FieldGetter
import shuttle.client.invocable.Invocable
import shuttle.client.invocable.InvocableImpl
import shuttle.client.invocable.InvocableImpl.Companion.impl
import shuttle.instruction.AwaitTaskInstruction
import shuttle.instruction.RequireRuntimeInstruction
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
import shuttle.instruction.NullLiteralInstruction
import shuttle.instruction.ProduceStreamInstruction
import shuttle.instruction.ReturnTaskInstruction
import shuttle.instruction.ToJumpInstruction
import shuttle.instruction.UnlockMutexInstruction
import shuttle.model.DurationParts
import shuttle.reference.PairReference
import shuttle.reference.ArrayReference
import shuttle.reference.BooleanReference
import shuttle.reference.BuiltinReference
import shuttle.reference.ByteArrayReference
import shuttle.reference.ByteReference
import shuttle.reference.CharReference
import shuttle.reference.CollectionReference
import shuttle.reference.CompositeReference
import shuttle.reference.DoubleReference
import shuttle.reference.FloatReference
import shuttle.reference.FlowCollectorReference
import shuttle.reference.FlowReference
import shuttle.reference.IntReference
import shuttle.reference.LongReference
import shuttle.reference.MapReference
import shuttle.reference.NumberReference
import shuttle.reference.OptionalReference
import shuttle.reference.Reference
import shuttle.reference.ResourceReference
import shuttle.reference.ShortReference
import shuttle.reference.StringReference
import shuttle.service.DurationMapper
import shuttle.utils.closeable.UnsafeCloseableScope
import shuttle.value.ValueType
import kotlin.properties.PropertyDelegateProvider
import kotlin.reflect.KMutableProperty
import kotlin.reflect.KProperty
import kotlin.time.Duration

private const val NO_MATCH = "Collection contains no element matching the predicate."
private const val EMPTY = "Collection is empty."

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
        import: Im,
        lambdas: List<ServiceLambda?> = emptyList()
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

        when (invocable) {
            is InvocableFunction -> invocable.expandInPlace(block, import, exports, lambdas)

            is InvocableProgram<*, *, *, *, *> -> {
                check(lambdas.isEmpty()) { "A program takes no lambda" }
                invocable.expandInPlace(block, import, exports)
            }
        }

        returnLabel.place()

        return export
    }

    override fun <I, E : Any> Invocable<*, I, E, *>.invoke(import: I): E = invoke(impl, import)

    override fun <E : Any> Invocable<Unit, Unit, E, *>.invoke(): E = invoke(impl, Unit)

    override fun <I> Invocable<*, I, Unit, Unit>.invoke(import: I) = invoke(impl, import)

    override fun Invocable<Unit, Unit, Unit, Unit>.invoke() = invoke(impl, Unit)

    override fun <I, E : Any> Invocable<*, I, E, *>.invoke(
        import: I,
        lambdas: List<ServiceLambda?>
    ): E = invoke(impl, import, lambdas)

    ///////////////////////////////////////////////////////////////////////////
    // Throwable
    ///////////////////////////////////////////////////////////////////////////

    override fun <T> ConcreteCatchable<*, T>.invoke(
        data: T,
        cause: ThrowableReference<*>?
    ): ThrowableReference<T> = notClosed {
        val operand = CreateThrowableOperand(impl, data, cause?.referenceImpl?.operand)
        ThrowableReferenceImpl(operand, impl, data)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Optional references
    ///////////////////////////////////////////////////////////////////////////

    override fun <T> Optional(value: T): OptionalReference<T> = notClosed {
        OptionalReferenceImpl.present(value)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Kotlin values
    ///////////////////////////////////////////////////////////////////////////

    // The value goes to the constants of the program. A var copies it into its own cell.
    // A val is never set, Kotlin only calls getValue on it.
    private fun <T : Any, R : BuiltinReference<R>> held(
        type: BuiltinType<T, R>,
        value: T,
        property: KProperty<*>
    ): MutableProperty<R> {
        val constant = type(
            scopeBlock.variables.createConstant(property.name, type.valueType.toValue(value))
        )

        if (property is KMutableProperty<*>) {
            return constant.held(property)
        }

        return object : MutableProperty<R> {

            override fun getValue(thisRef: Any?, property: KProperty<*>): R = constant

            override fun setValue(thisRef: Any?, property: KProperty<*>, value: R) =
                error("A val is never set")
        }
    }

    override fun Boolean.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<BooleanReference> = notClosed { held(BuiltinType.Boolean, this, property) }

    override fun Byte.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<ByteReference> = notClosed { held(BuiltinType.Byte, this, property) }

    override fun Short.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<ShortReference> = notClosed { held(BuiltinType.Short, this, property) }

    override fun Int.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<IntReference> = notClosed { held(BuiltinType.Int, this, property) }

    override fun Long.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<LongReference> = notClosed { held(BuiltinType.Long, this, property) }

    override fun Float.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<FloatReference> = notClosed { held(BuiltinType.Float, this, property) }

    override fun Double.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<DoubleReference> = notClosed { held(BuiltinType.Double, this, property) }

    override fun Char.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<CharReference> = notClosed { held(BuiltinType.Char, this, property) }

    override fun String.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<StringReference> = notClosed { held(BuiltinType.String, this, property) }

    override fun ByteArray.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<ByteArrayReference> = notClosed {
        held(BuiltinType.ByteArray, this, property)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Snapshots
    ///////////////////////////////////////////////////////////////////////////

    override fun <R : Reference> R.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<R> = notClosed { held(property) }

    override fun <T : Twin<T>> T.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<T> = notClosed { held(property) }

    override fun <T, M : Mapper<*, *>> CompositeReference<T, M>.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<CompositeReference<T, M>> = notClosed { held(property) }

    // One local per leaf. A val names a temporary result in place instead of copying it.
    // A var still needs its own cell.
    private fun <T> T.held(property: KProperty<*>): MutableProperty<T> {
        val variables = leavesOf(this).map { leaf ->
            val temporary = leaf.operand as? LocalVariable<*>

            if (temporary != null && temporary.temporary && property !is KMutableProperty<*>) {
                temporary.name = property.name
                temporary.scope = scopeBlock.name
                temporary.temporary = false

                return@map temporary
            }

            val variable = scopeBlock.variables.createLocal(property.name, leaf.valueType)

            leaf.operand.emit(scopeBlock)
            variable.initialize(scopeBlock, property)

            variable
        }

        return LocalVariable.Property(currentBlock, variables, readFrom(variables))
    }

    // Every branch stores its leaves into the locals the first branch creates.
    // A value of a sealed hierarchy is stored as one leaf, read back as a twin when every branch
    // gives the same case.
    override fun <T> Expression<T>.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<T> = notClosed {
        var variables: List<LocalVariable<*>>? = null
        var shape: Any? = null
        val cases = mutableSetOf<Any?>()

        impl.handleBranches { contextBlock, given ->
            cases += (given as? SealedTwin<*, *>)?.let { it::class }
            val value = if (given is SealedTwin<*, *>) given.sealed() else given
            val leaves = leavesOf(value)

            val locals = variables ?: leaves
                .map { scopeBlock.variables.createLocal(property.name, it.valueType) }
                .also {
                    variables = it
                    shape = value
                }

            check(leaves.size == locals.size) {
                "Every branch must yield a value of the same shape"
            }

            leaves.zip(locals).forEach { (leaf, variable) ->
                leaf.operand.emit(contextBlock)
                variable.initialize(contextBlock, property)
            }
        }

        val locals = checkNotNull(variables) {
            "Expression never yields a value: every branch returns, aborts or throws"
        }

        val read = shape.readFrom(locals)
        val case = cases.singleOrNull()?.let { (read as SealedReferenceImpl<*>).type }

        @Suppress("UNCHECKED_CAST")
        val value = case?.let { twinOf(it.cases.single().adapter, ElementHandle(locals[0]::emit)) }

        @Suppress("UNCHECKED_CAST")
        LocalVariable.Property(currentBlock, locals, (value ?: read) as T)
    }

    // The same value, its leaves read from the variables in order.
    private fun <T> T.readFrom(variables: List<LocalVariable<*>>): T {
        val remaining = variables.iterator()
        return mapLeaves { remaining.next() }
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

    override fun <M : Any, T> When(
        value: SealedReference<M?>,
        body: SealedWhenScope<R, M, T>.() -> Unit
    ): Conditional<R, T> = notClosed {
        SealedWhenImpl<R, M, T>(scopeBlock.child("when"), value).apply(body)
    }

    override fun <E : Enum<E>, T> When(
        value: EnumReference<E>,
        body: EnumWhenScope<R, E, T>.() -> Unit
    ): Conditional<R, T> = notClosed {
        EnumWhenImpl<R, E, T>(scopeBlock.child("when"), value).apply(body)
    }

    override fun <T> When(
        value: BooleanReference,
        body: SubjectWhenScope<R, BooleanReference, Boolean, T>.() -> Unit
    ): Conditional<R, T> = notClosed {
        val subject = value.once()
        val literal: (Boolean) -> BooleanReference = LiteralScopeImpl::Literal

        SubjectWhenImpl<R, BooleanReference, Boolean, T>(scopeBlock.child("when"), subject, literal)
            .apply(body)
    }

    override fun <T> When(
        value: ByteReference,
        body: RangeWhenScope<R, ByteReference, Byte, T>.() -> Unit
    ): Conditional<R, T> = notClosed {
        // The subject is read before the when block opens.
        val subject = value.once()

        RangeWhenImpl<R, ByteReference, Byte, T>(
            block = scopeBlock.child("when"),
            subject = subject,
            literal = LiteralScopeImpl::Literal,
            within = ::numericWithin
        ).apply(body)
    }

    override fun <T> When(
        value: ShortReference,
        body: RangeWhenScope<R, ShortReference, Short, T>.() -> Unit
    ): Conditional<R, T> = notClosed {
        // The subject is read before the when block opens.
        val subject = value.once()

        RangeWhenImpl<R, ShortReference, Short, T>(
            block = scopeBlock.child("when"),
            subject = subject,
            literal = LiteralScopeImpl::Literal,
            within = ::numericWithin
        ).apply(body)
    }

    override fun <T> When(
        value: IntReference,
        body: RangeWhenScope<R, IntReference, Int, T>.() -> Unit
    ): Conditional<R, T> = notClosed {
        // The subject is read before the when block opens.
        val subject = value.once()

        RangeWhenImpl<R, IntReference, Int, T>(
            block = scopeBlock.child("when"),
            subject = subject,
            literal = LiteralScopeImpl::Literal,
            within = ::numericWithin
        ).apply(body)
    }

    override fun <T> When(
        value: LongReference,
        body: RangeWhenScope<R, LongReference, Long, T>.() -> Unit
    ): Conditional<R, T> = notClosed {
        // The subject is read before the when block opens.
        val subject = value.once()

        RangeWhenImpl<R, LongReference, Long, T>(
            block = scopeBlock.child("when"),
            subject = subject,
            literal = LiteralScopeImpl::Literal,
            within = ::numericWithin
        ).apply(body)
    }

    override fun <T> When(
        value: FloatReference,
        body: RangeWhenScope<R, FloatReference, Float, T>.() -> Unit
    ): Conditional<R, T> = notClosed {
        // The subject is read before the when block opens.
        val subject = value.once()

        RangeWhenImpl<R, FloatReference, Float, T>(
            block = scopeBlock.child("when"),
            subject = subject,
            literal = LiteralScopeImpl::Literal,
            within = ::numericWithin
        ).apply(body)
    }

    override fun <T> When(
        value: DoubleReference,
        body: RangeWhenScope<R, DoubleReference, Double, T>.() -> Unit
    ): Conditional<R, T> = notClosed {
        // The subject is read before the when block opens.
        val subject = value.once()

        RangeWhenImpl<R, DoubleReference, Double, T>(
            block = scopeBlock.child("when"),
            subject = subject,
            literal = LiteralScopeImpl::Literal,
            within = ::numericWithin
        ).apply(body)
    }

    override fun <T> When(
        value: CharReference,
        body: RangeWhenScope<R, CharReference, Char, T>.() -> Unit
    ): Conditional<R, T> = notClosed {
        // The subject is read before the when block opens.
        val subject = value.once()

        RangeWhenImpl<R, CharReference, Char, T>(
            block = scopeBlock.child("when"),
            subject = subject,
            literal = LiteralScopeImpl::Literal,
            within = ::charWithin
        ).apply(body)
    }

    override fun <T> When(
        value: StringReference,
        body: RangeWhenScope<R, StringReference, String, T>.() -> Unit
    ): Conditional<R, T> = notClosed {
        // The subject is read before the when block opens.
        val subject = value.once()

        RangeWhenImpl<R, StringReference, String, T>(
            block = scopeBlock.child("when"),
            subject = subject,
            literal = LiteralScopeImpl::Literal,
            within = ::stringWithin
        ).apply(body)
    }

    override fun <V : Reference, K, T> When(
        value: V,
        literal: (K) -> V,
        body: SubjectWhenScope<R, V, K, T>.() -> Unit
    ): Conditional<R, T> = notClosed {
        // The subject is read before the when block opens.
        val subject = value.once()

        SubjectWhenImpl<R, V, K, T>(scopeBlock.child("when"), subject, literal).apply(body)
    }

    // The subject of a when, read once into locals, so each branch compares the same value.
    private fun <V> V.once(): V {
        val variables = leavesOf(this).map { leaf ->
            val variable = scopeBlock.variables.createLocal("when_subject", leaf.valueType)

            leaf.operand.emit(scopeBlock)
            variable.store(scopeBlock)

            variable
        }

        return readFrom(variables)
    }

    private fun <N : NumberReference<N>> numericWithin(value: N, first: N, last: N) =
        value.numeric.GreaterThanOrEqual(first).impl.And(value.numeric.LessThanOrEqual(last))

    private fun charWithin(value: CharReference, first: CharReference, last: CharReference) =
        value.impl.GreaterThanOrEqual(first).impl.And(value.impl.LessThanOrEqual(last))

    private fun stringWithin(
        value: StringReference,
        first: StringReference,
        last: StringReference
    ) = value.impl.GreaterThanOrEqual(first).impl.And(value.impl.LessThanOrEqual(last))

    override fun <M : Any, P : Mapper<M, *>, T> When(
        value: CompositeReference<M, P>,
        objects: SealedObjectMapper<M>,
        literal: (M) -> CompositeReference<M, P>,
        body: SealedObjectWhenScope<R, M, T>.() -> Unit
    ): Conditional<R, T> = notClosed {
        // The subject is read before the when block opens.
        val subject = value.once()

        MappedObjectWhenImpl<R, M, P, T>(scopeBlock.child("when"), subject, objects, literal)
            .apply(body)
    }

    override fun <M : Any, T> When(
        value: SealedObjectReference<M>,
        objects: SealedObjectMapper<M>,
        body: SealedObjectWhenScope<R, M, T>.() -> Unit
    ): Conditional<R, T> = notClosed {
        SealedObjectWhenImpl<R, M, T>(scopeBlock.child("when"), value, objects).apply(body)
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
            condition.impl.operand.emit(block)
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
            condition.impl.operand.emit(block)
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

    override fun <T> For(
        flow: FlowReference<T>,
        body: BlockScope<R>.(control: LoopControl, value: T) -> Unit
    ) = notClosed {
        flow.impl.loop(scopeBlock.child("for"), body)
    }

    override fun <T> For(
        collection: CollectionReference<T>,
        body: BlockScope<R>.(control: LoopControl, value: T) -> Unit
    ) = notClosed {
        collection.impl.asFlow().loop(scopeBlock.child("for"), body)
    }

    override fun <K, V> For(
        map: MapReference<K, V>,
        body: BlockScope<R>.(control: LoopControl, entry: Map.Entry<K, V>) -> Unit
    ) = notClosed {
        map.impl.asFlow().loop(scopeBlock.child("for"), body)
    }

    override fun <T> For(
        array: ArrayReference<T>,
        body: BlockScope<R>.(control: LoopControl, value: T) -> Unit
    ) = notClosed {
        array.impl.asFlow().loop(scopeBlock.child("for"), body)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Mutable collections
    ///////////////////////////////////////////////////////////////////////////

    override fun <E> ArrayOf(first: E, vararg rest: E): ArrayReference<E> = notClosed {
        listOfElements(first, rest.toList()).impl.createdArray(scopeBlock)
    }

    override fun <E> Array(
        size: IntReference,
        init: BlockScope<R>.(index: IntReference) -> E
    ): ArrayReference<E> = notClosed { arrayLoop(size, init) }

    override fun <T, E> ArrayOf(adapter: ReferenceImportAdapter<T, E>): ArrayReference<E> =
        notClosed { emptyList(adapter).createdArray(scopeBlock) }

    override fun <E> CollectionReference<E>.ToTypedArray(): ArrayReference<E> = notClosed {
        impl.copy().impl.createdArray(scopeBlock)
    }

    override fun StringReference.ToCharArray(): ArrayReference<CharReference> = notClosed {
        chars().impl.createdArray(scopeBlock)
    }

    override fun <E> ArrayReference<E>.CopyOf(): ArrayReference<E> = notClosed {
        impl.copy().impl.createdArray(scopeBlock)
    }

    override fun <E> ArrayReference<E>.Plus(element: E): ArrayReference<E> = notClosed {
        impl.append(element).impl.createdArray(scopeBlock)
    }

    override fun <E> ArrayReference<E>.Plus(
        elements: CollectionReference<E>
    ): ArrayReference<E> = notClosed { impl.concat(elements).impl.createdArray(scopeBlock) }

    override fun <E> ArrayReference<E>.Plus(elements: ArrayReference<E>): ArrayReference<E> =
        notClosed { impl.concat(elements.impl.view()).impl.createdArray(scopeBlock) }

    override fun <E> MutableListOf(first: E, vararg rest: E): MutableListReference<E> = notClosed {
        listOfElements(first, rest.toList()).impl.created(scopeBlock)
    }

    override fun <T, E> MutableListOf(
        adapter: ReferenceImportAdapter<T, E>
    ): MutableListReference<E> = notClosed { emptyList(adapter).created(scopeBlock) }

    override fun <E> MutableSetOf(first: E, vararg rest: E): MutableSetReference<E> = notClosed {
        listOfElements(first, rest.toList()).impl.toMutableSet(scopeBlock)
    }

    override fun <T, E> MutableSetOf(
        adapter: ReferenceImportAdapter<T, E>
    ): MutableSetReference<E> = notClosed { emptyList(adapter).toMutableSet(scopeBlock) }

    override fun <E> CollectionReference<E>.ToMutableList(): MutableListReference<E> = notClosed {
        impl.toMutableList(scopeBlock)
    }

    override fun <E> ArrayReference<E>.ToMutableList(): MutableListReference<E> = notClosed {
        impl.toMutableList(scopeBlock)
    }

    override fun <E> CollectionReference<E>.ToMutableSet(): MutableSetReference<E> = notClosed {
        impl.toMutableSet(scopeBlock)
    }

    override fun <E> ArrayReference<E>.ToMutableSet(): MutableSetReference<E> = notClosed {
        impl.toMutableSet(scopeBlock)
    }

    override fun <E> ArrayReference<E>.Set(index: IntReference, value: E) = notClosed {
        impl.write(scopeBlock, index, value)
    }

    override fun <E> ArrayReference<E>.set(index: IntReference, value: E) = Set(index, value)

    override fun <E> ArrayReference<E>.set(index: Int, value: E) = Set(Literal(index), value)

    override fun <E> MutableCollectionReference<E>.Add(element: E): BooleanReference = notClosed {
        mutable.add(scopeBlock, element)
    }

    override fun <E> MutableCollectionReference<E>.AddAll(
        elements: CollectionReference<E>
    ): BooleanReference = notClosed { impl.addAll(scopeBlock, elements.impl) }

    override fun <E> MutableCollectionReference<E>.Remove(element: E): BooleanReference =
        notClosed { impl.remove(scopeBlock, element) }

    override fun <E> MutableCollectionReference<E>.RemoveAll(
        elements: CollectionReference<E>
    ): BooleanReference = notClosed { impl.removeAll(scopeBlock, elements.impl) }

    override fun <E> MutableCollectionReference<E>.RetainAll(
        elements: CollectionReference<E>
    ): BooleanReference = notClosed { impl.retainAll(scopeBlock, elements.impl) }

    override fun <E> MutableCollectionReference<E>.Clear() = notClosed { impl.clear(scopeBlock) }

    override fun <E> MutableCollectionReference<E>.plusAssign(element: E) {
        val _ = Add(element)
    }

    override fun <E> MutableCollectionReference<E>.plusAssign(elements: CollectionReference<E>) {
        val _ = AddAll(elements)
    }

    override fun <E> MutableCollectionReference<E>.minusAssign(element: E) {
        val _ = Remove(element)
    }

    override fun <E> MutableCollectionReference<E>.minusAssign(elements: CollectionReference<E>) {
        val _ = RemoveAll(elements)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Mutable lists
    ///////////////////////////////////////////////////////////////////////////

    override fun <E> MutableListReference<E>.Add(index: IntReference, element: E) = notClosed {
        impl.add(scopeBlock, index, element)
    }

    override fun <E> MutableListReference<E>.RemoveAt(index: IntReference): E = notClosed {
        impl.removeAt(scopeBlock, index)
    }

    override fun <E> MutableListReference<E>.Set(index: IntReference, element: E): E = notClosed {
        impl.replace(scopeBlock, index, element)
    }

    override fun <E> MutableListReference<E>.set(index: IntReference, element: E) {
        val _ = Set(index, element)
    }

    override fun <E> MutableListReference<E>.set(index: Int, element: E) {
        val _ = Set(Literal(index), element)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Mutable maps
    ///////////////////////////////////////////////////////////////////////////

    override fun <K, V> MutableMapOf(
        first: PairReference<K, V>,
        vararg rest: PairReference<K, V>
    ): MutableMapReference<K, V> = notClosed {
        mapOfEntries(listOf(first) + rest).impl.createdMap(scopeBlock)
    }

    override fun <KT, K, VT, V> MutableMapOf(
        key: ReferenceImportAdapter<KT, K>,
        value: ReferenceImportAdapter<VT, V>
    ): MutableMapReference<K, V> = notClosed { emptyMap(key, value).createdMap(scopeBlock) }

    override fun <K, V> MapReference<K, V>.ToMutableMap(): MutableMapReference<K, V> =
        notClosed { impl.toMutableMap(scopeBlock) }

    override fun <K, V> MutableMapReference<K, V>.Put(key: K, value: V): OptionalReference<V> =
        notClosed { impl.put(scopeBlock, key, value) }

    override fun <K, V> MutableMapReference<K, V>.set(key: K, value: V) {
        val _ = Put(key, value)
    }

    override fun <K, V> MutableMapReference<K, V>.Remove(key: K): OptionalReference<V> =
        notClosed { impl.remove(scopeBlock, key) }

    override fun <K, V> MutableEntryReference<K, V>.SetValue(value: V): V = notClosed {
        val entry = impl
        entry.map.put(scopeBlock, entry.key, value).optional.OrThrow()
    }

    override fun <K, V> MutableMapReference<K, V>.PutAll(from: MapReference<K, V>) = notClosed {
        impl.putAll(scopeBlock, from.impl)
    }

    override fun <K, V> MutableMapReference<K, V>.Clear() = notClosed { impl.clear(scopeBlock) }

    override fun <K, V> MutableMapReference<K, V>.plusAssign(pair: PairReference<K, V>) {
        val _ = Put(pair.First, pair.Second)
    }

    override fun <K, V> MutableMapReference<K, V>.plusAssign(map: MapReference<K, V>) = PutAll(map)

    override fun <K, V> MutableMapReference<K, V>.minusAssign(key: K) {
        val _ = Remove(key)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Collection functions
    ///////////////////////////////////////////////////////////////////////////

    override fun <T, U> CollectionReference<T>.Map(transform: BlockScope<R>.(value: T) -> U) =
        notClosed { mapLoop(this, transform) }

    override fun <T> CollectionReference<T>.Filter(
        predicate: BlockScope<R>.(value: T) -> BooleanReference
    ) = notClosed { filterLoop(this, predicate) }

    override fun <T> CollectionReference<T>.ForEach(action: BlockScope<R>.(value: T) -> Unit) =
        notClosed { For(this) { _, value -> action(value) } }

    override fun <T, A> CollectionReference<T>.Fold(
        initial: A,
        operation: BlockScope<R>.(accumulator: A, value: T) -> A
    ) = notClosed { foldLoop(this, initial, operation) }

    override fun <T> CollectionReference<T>.JoinToString(
        separator: StringReference,
        prefix: StringReference,
        postfix: StringReference,
        transform: @BlockDsl (BlockScope<R>.(value: T) -> StringReference)?
    ) = notClosed { joinLoop(this, separator, prefix, postfix, transform) }

    override fun <T> CollectionReference<T>.Any(
        predicate: BlockScope<R>.(value: T) -> BooleanReference
    ) = notClosed { anyLoop(this, predicate) }

    override fun <T> CollectionReference<T>.All(
        predicate: BlockScope<R>.(value: T) -> BooleanReference
    ) = notClosed { anyLoop(this) { value -> predicate(value).Not() }.Not() }

    override fun <T> CollectionReference<T>.None(
        predicate: BlockScope<R>.(value: T) -> BooleanReference
    ) = notClosed { anyLoop(this, predicate).Not() }

    override fun <T> CollectionReference<T>.Count(
        predicate: BlockScope<R>.(value: T) -> BooleanReference
    ) = notClosed { countLoop(this, predicate) }

    override fun <T> CollectionReference<T>.Find(
        predicate: BlockScope<R>.(value: T) -> BooleanReference
    ) = notClosed { findLoop(this, predicate) }

    override fun <N : NumberReference<N>> CollectionReference<N>.Sum() = notClosed {
        sumLoop(this)
    }

    override fun <N : NumberReference<N>> CollectionReference<N>.Max() = notClosed {
        bestLoop(this) { value, best -> value.numeric.GreaterThan(best) }
    }

    override fun <N : NumberReference<N>> CollectionReference<N>.Min() = notClosed {
        bestLoop(this) { value, best -> value.numeric.LessThan(best) }
    }

    override fun <T, K : BuiltinReference<K>> CollectionReference<T>.SortedBy(
        selector: BlockScope<R>.(value: T) -> K
    ) = notClosed { sortedByLoop(this, selector, descending = false) }

    override fun <T, K : BuiltinReference<K>> CollectionReference<T>.SortedByDescending(
        selector: BlockScope<R>.(value: T) -> K
    ) = notClosed { sortedByLoop(this, selector, descending = true) }

    ///////////////////////////////////////////////////////////////////////////
    // In place
    ///////////////////////////////////////////////////////////////////////////

    override fun <E> ArrayReference<E>.Fill(element: E) = notClosed {
        impl.fill(scopeBlock, element)
    }

    override fun <B : BuiltinReference<B>> ArrayReference<B>.Sort() = notClosed {
        impl.replaceAll(scopeBlock, impl.sorted(descending = false).impl)
    }

    override fun <B : BuiltinReference<B>> ArrayReference<B>.SortDescending() = notClosed {
        impl.replaceAll(scopeBlock, impl.sorted(descending = true).impl)
    }

    override fun <T, K : BuiltinReference<K>> ArrayReference<T>.SortBy(
        selector: BlockScope<R>.(value: T) -> K
    ) = notClosed { sortInPlace(impl, selector, descending = false) }

    override fun <T, K : BuiltinReference<K>> ArrayReference<T>.SortByDescending(
        selector: BlockScope<R>.(value: T) -> K
    ) = notClosed { sortInPlace(impl, selector, descending = true) }

    override fun <E> ArrayReference<E>.Reverse() = notClosed {
        impl.replaceAll(scopeBlock, impl.reversed().impl)
    }

    override fun <E> MutableListReference<E>.Fill(element: E) = notClosed {
        impl.fill(scopeBlock, element)
    }

    override fun <B : BuiltinReference<B>> MutableListReference<B>.Sort() = notClosed {
        impl.replaceAll(scopeBlock, impl.sorted(descending = false).impl)
    }

    override fun <B : BuiltinReference<B>> MutableListReference<B>.SortDescending() = notClosed {
        impl.replaceAll(scopeBlock, impl.sorted(descending = true).impl)
    }

    override fun <T, K : BuiltinReference<K>> MutableListReference<T>.SortBy(
        selector: BlockScope<R>.(value: T) -> K
    ) = notClosed { sortInPlace(impl, selector, descending = false) }

    override fun <T, K : BuiltinReference<K>> MutableListReference<T>.SortByDescending(
        selector: BlockScope<R>.(value: T) -> K
    ) = notClosed { sortInPlace(impl, selector, descending = true) }

    override fun <E> MutableListReference<E>.Reverse() = notClosed {
        impl.replaceAll(scopeBlock, impl.reversed().impl)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Maps
    ///////////////////////////////////////////////////////////////////////////

    override fun <K, V> MapReference<K, V>.GetOrElse(
        key: K,
        defaultValue: BlockScope<R>.() -> V
    ) = notClosed { getOrElseLoop(this, key, put = null, defaultValue) }

    override fun <K, V> MutableMapReference<K, V>.GetOrPut(
        key: K,
        defaultValue: BlockScope<R>.() -> V
    ) = notClosed { getOrElseLoop(this, key, put = this, defaultValue) }

    override fun <K, V> MapReference<K, V>.ForEach(
        action: BlockScope<R>.(entry: Map.Entry<K, V>) -> Unit
    ) = notClosed { For(this) { _, entry -> action(entry) } }

    override fun <K, V, U> MapReference<K, V>.Map(
        transform: BlockScope<R>.(entry: Map.Entry<K, V>) -> U
    ) = notClosed { mapLoop(impl.entryView, transform) }

    override fun <K, V, U> MapReference<K, V>.MapValues(
        transform: BlockScope<R>.(entry: Map.Entry<K, V>) -> U
    ) = notClosed { mapValuesLoop(this, transform) }

    override fun <K, V, U> MapReference<K, V>.MapKeys(
        transform: BlockScope<R>.(entry: Map.Entry<K, V>) -> U
    ) = notClosed { mapKeysLoop(this, transform) }

    override fun <K, V> MapReference<K, V>.Filter(
        predicate: BlockScope<R>.(entry: Map.Entry<K, V>) -> BooleanReference
    ) = notClosed { filterMapLoop(this, predicate) }

    override fun <K, V> MapReference<K, V>.FilterNot(
        predicate: BlockScope<R>.(entry: Map.Entry<K, V>) -> BooleanReference
    ) = notClosed { filterMapLoop(this) { entry -> predicate(entry).Not() } }

    override fun <K, V> MapReference<K, V>.FilterKeys(
        predicate: BlockScope<R>.(key: K) -> BooleanReference
    ) = notClosed { filterMapLoop(this) { entry -> predicate(entry.key) } }

    override fun <K, V> MapReference<K, V>.FilterValues(
        predicate: BlockScope<R>.(value: V) -> BooleanReference
    ) = notClosed { filterMapLoop(this) { entry -> predicate(entry.value) } }

    override fun <K, V> MapReference<K, V>.Any(
        predicate: BlockScope<R>.(entry: Map.Entry<K, V>) -> BooleanReference
    ) = notClosed { anyLoop(impl.entryView, predicate) }

    override fun <K, V> MapReference<K, V>.All(
        predicate: BlockScope<R>.(entry: Map.Entry<K, V>) -> BooleanReference
    ) = notClosed { anyLoop(impl.entryView) { entry -> predicate(entry).Not() }.Not() }

    override fun <K, V> MapReference<K, V>.None(
        predicate: BlockScope<R>.(entry: Map.Entry<K, V>) -> BooleanReference
    ) = notClosed { anyLoop(impl.entryView, predicate).Not() }

    override fun <K, V> MapReference<K, V>.Count(
        predicate: BlockScope<R>.(entry: Map.Entry<K, V>) -> BooleanReference
    ) = notClosed { countLoop(impl.entryView, predicate) }

    ///////////////////////////////////////////////////////////////////////////
    // Searching
    ///////////////////////////////////////////////////////////////////////////

    override fun <T> CollectionReference<T>.First(
        predicate: BlockScope<R>.(value: T) -> BooleanReference
    ): T = notClosed { required(findLoop(this, predicate), NO_MATCH) }

    override fun <T> CollectionReference<T>.FirstOrNull(
        predicate: BlockScope<R>.(value: T) -> BooleanReference
    ) = notClosed { findLoop(this, predicate) }

    override fun <T> CollectionReference<T>.Last(
        predicate: BlockScope<R>.(value: T) -> BooleanReference
    ): T = notClosed { required(findLastLoop(this, predicate), NO_MATCH) }

    override fun <T> CollectionReference<T>.LastOrNull(
        predicate: BlockScope<R>.(value: T) -> BooleanReference
    ) = notClosed { findLastLoop(this, predicate) }

    override fun <T> CollectionReference<T>.IndexOfFirst(
        predicate: BlockScope<R>.(value: T) -> BooleanReference
    ) = notClosed { indexOfLoop(this, predicate, last = false) }

    override fun <T> CollectionReference<T>.IndexOfLast(
        predicate: BlockScope<R>.(value: T) -> BooleanReference
    ) = notClosed { indexOfLoop(this, predicate, last = true) }

    override fun <T, K : BuiltinReference<K>> CollectionReference<T>.MaxBy(
        selector: BlockScope<R>.(value: T) -> K
    ): T = notClosed { required(bestByLoop(this, selector, max = true), EMPTY) }

    override fun <T, K : BuiltinReference<K>> CollectionReference<T>.MaxByOrNull(
        selector: BlockScope<R>.(value: T) -> K
    ) = notClosed { bestByLoop(this, selector, max = true) }

    override fun <T, K : BuiltinReference<K>> CollectionReference<T>.MinBy(
        selector: BlockScope<R>.(value: T) -> K
    ): T = notClosed { required(bestByLoop(this, selector, max = false), EMPTY) }

    override fun <T, K : BuiltinReference<K>> CollectionReference<T>.MinByOrNull(
        selector: BlockScope<R>.(value: T) -> K
    ) = notClosed { bestByLoop(this, selector, max = false) }

    override fun <T, K : BuiltinReference<K>> CollectionReference<T>.MaxOf(
        selector: BlockScope<R>.(value: T) -> K
    ) = notClosed { bestOfLoop(this, selector, max = true) }

    override fun <T, K : BuiltinReference<K>> CollectionReference<T>.MinOf(
        selector: BlockScope<R>.(value: T) -> K
    ) = notClosed { bestOfLoop(this, selector, max = false) }

    ///////////////////////////////////////////////////////////////////////////
    // Aggregates
    ///////////////////////////////////////////////////////////////////////////

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("SumBytes")
    override fun CollectionReference<ByteReference>.Sum(): IntReference = notClosed {
        sumLoop(mapLoop(this) { it.ToInt() })
    }

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("SumShorts")
    override fun CollectionReference<ShortReference>.Sum(): IntReference = notClosed {
        sumLoop(mapLoop(this) { it.ToInt() })
    }

    override fun <T, N : NumberReference<N>> CollectionReference<T>.SumOf(
        selector: BlockScope<R>.(value: T) -> N
    ) = notClosed { sumLoop(mapLoop(this, selector)) }

    override fun <N : NumberReference<N>> CollectionReference<N>.Average() = notClosed {
        averageLoop(this)
    }

    override fun <T> CollectionReference<T>.Reduce(
        operation: BlockScope<R>.(accumulator: T, value: T) -> T
    ) = notClosed { reduceLoop(this, operation) }

    ///////////////////////////////////////////////////////////////////////////
    // Transformations
    ///////////////////////////////////////////////////////////////////////////

    override fun <T, U> CollectionReference<T>.FlatMap(
        transform: BlockScope<R>.(value: T) -> CollectionReference<U>
    ) = notClosed { flatMapLoop(this, transform) }

    override fun <T, U> CollectionReference<T>.MapNotNull(
        transform: BlockScope<R>.(value: T) -> OptionalReference<U>
    ) = notClosed { mapNotNullLoop(this, transform) }

    override fun <T, U> CollectionReference<T>.MapIndexed(
        transform: BlockScope<R>.(index: IntReference, value: T) -> U
    ) = notClosed { mapIndexedLoop(this, transform) }

    override fun <T> CollectionReference<T>.FilterIndexed(
        predicate: BlockScope<R>.(index: IntReference, value: T) -> BooleanReference
    ) = notClosed { filterIndexedLoop(this, predicate) }

    override fun <T> CollectionReference<T>.ForEachIndexed(
        action: BlockScope<R>.(index: IntReference, value: T) -> Unit
    ) = notClosed { forEachIndexedLoop(this, action) }

    override fun <T, K> CollectionReference<T>.DistinctBy(
        selector: BlockScope<R>.(value: T) -> K
    ) = notClosed { distinctByLoop(this, selector) }

    override fun <T> CollectionReference<T>.TakeWhile(
        predicate: BlockScope<R>.(value: T) -> BooleanReference
    ) = notClosed { takeWhileLoop(this, predicate) }

    override fun <T> CollectionReference<T>.DropWhile(
        predicate: BlockScope<R>.(value: T) -> BooleanReference
    ) = notClosed { dropWhileLoop(this, predicate) }

    override fun <T> CollectionReference<T>.Partition(
        predicate: BlockScope<R>.(value: T) -> BooleanReference
    ) = notClosed { partitionLoop(this, predicate) }

    override fun <T, U, V> CollectionReference<T>.Zip(
        other: CollectionReference<U>,
        transform: BlockScope<R>.(a: T, b: U) -> V
    ) = notClosed {
        mapLoop(impl.zip(other.impl)) { pair -> transform(pair.impl.first, pair.impl.second) }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Grouping
    ///////////////////////////////////////////////////////////////////////////

    override fun <T, K> CollectionReference<T>.GroupBy(
        keySelector: BlockScope<R>.(value: T) -> K
    ) = notClosed { groupByLoop(this, keySelector) }

    override fun <T, K, V> CollectionReference<T>.Associate(
        transform: BlockScope<R>.(value: T) -> PairReference<K, V>
    ) = notClosed { associateLoop(this, transform) }

    override fun <T, K> CollectionReference<T>.AssociateBy(
        keySelector: BlockScope<R>.(value: T) -> K
    ) = notClosed { associateLoop(this) { value -> PairReferenceImpl(keySelector(value), value) } }

    override fun <T, V> CollectionReference<T>.AssociateWith(
        valueSelector: BlockScope<R>.(value: T) -> V
    ) = notClosed {
        associateLoop(this) { value -> PairReferenceImpl(value, valueSelector(value)) }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Mutable collections by predicate
    ///////////////////////////////////////////////////////////////////////////

    override fun <E> MutableCollectionReference<E>.RemoveAll(
        predicate: BlockScope<R>.(value: E) -> BooleanReference
    ) = notClosed { RemoveAll(filterLoop(this, predicate)) }

    override fun <E> MutableCollectionReference<E>.RetainAll(
        predicate: BlockScope<R>.(value: E) -> BooleanReference
    ) = notClosed { RetainAll(filterLoop(this, predicate)) }

    override fun <E> MutableCollectionReference<E>.AddAll(
        elements: ArrayReference<E>
    ): BooleanReference = notClosed { AddAll(elements.impl.view()) }

    override fun <E> MutableListReference<E>.AddAll(
        index: IntReference,
        elements: CollectionReference<E>
    ) = notClosed { impl.insertAll(scopeBlock, index, elements.impl) }

    override fun <E> MutableListReference<E>.Shuffle() = notClosed { impl.shuffle(scopeBlock) }

    override fun <E> ArrayReference<E>.Shuffle() = notClosed { impl.shuffle(scopeBlock) }

    ///////////////////////////////////////////////////////////////////////////
    // Builders
    ///////////////////////////////////////////////////////////////////////////

    override fun <T, E> BuildList(
        adapter: ReferenceImportAdapter<T, E>,
        builder: BlockScope<R>.(list: MutableListReference<E>) -> Unit
    ): ListReference<E> = notClosed { MutableListOf(adapter).also { builder(it) } }

    override fun <T, E> BuildSet(
        adapter: ReferenceImportAdapter<T, E>,
        builder: BlockScope<R>.(set: MutableSetReference<E>) -> Unit
    ): SetReference<E> = notClosed { MutableSetOf(adapter).also { builder(it) } }

    override fun <KT, K, VT, V> BuildMap(
        key: ReferenceImportAdapter<KT, K>,
        value: ReferenceImportAdapter<VT, V>,
        builder: BlockScope<R>.(map: MutableMapReference<K, V>) -> Unit
    ): MapReference<K, V> = notClosed { MutableMapOf(key, value).also { builder(it) } }

    override fun BuildString(
        builder: BlockScope<R>.(text: StringBuilderReference) -> Unit
    ): StringReference = notClosed {
        val text = scopeBlock.variables.createLocal("text", OfString, temporary = true)

        Literal("").impl.operand.emit(scopeBlock)
        text.store(scopeBlock)
        builder(StringBuilderImpl(text))

        BuiltinType.String(text)
    }

    override fun StringBuilderReference.Append(value: OptionalReference<*>) = notClosed {
        val text = impl.text

        BuiltinType.String(text).impl.Plus(value).impl.operand.emit(scopeBlock)
        text.store(scopeBlock)
    }

    override fun StringBuilderReference.Append(value: String) = Append(Literal(value))

    ///////////////////////////////////////////////////////////////////////////
    // More map functions
    ///////////////////////////////////////////////////////////////////////////

    override fun <K, V> MapReference<K, V>.GetValue(key: K): V = notClosed {
        required(impl.lookup(key), "Key is missing in the map.")
    }

    override fun <K, V, U> MapReference<K, V>.MapNotNull(
        transform: BlockScope<R>.(entry: Map.Entry<K, V>) -> OptionalReference<U>
    ) = notClosed { mapNotNullLoop(impl.entryView, transform) }

    override fun <K, V, U : BuiltinReference<U>> MapReference<K, V>.MaxBy(
        selector: BlockScope<R>.(entry: Map.Entry<K, V>) -> U
    ) = notClosed { required(bestByLoop(impl.entryView, selector, max = true), EMPTY) }

    override fun <K, V, U : BuiltinReference<U>> MapReference<K, V>.MaxByOrNull(
        selector: BlockScope<R>.(entry: Map.Entry<K, V>) -> U
    ) = notClosed { bestByLoop(impl.entryView, selector, max = true) }

    override fun <K, V, U : BuiltinReference<U>> MapReference<K, V>.MinBy(
        selector: BlockScope<R>.(entry: Map.Entry<K, V>) -> U
    ) = notClosed { required(bestByLoop(impl.entryView, selector, max = false), EMPTY) }

    override fun <K, V, U : BuiltinReference<U>> MapReference<K, V>.MinByOrNull(
        selector: BlockScope<R>.(entry: Map.Entry<K, V>) -> U
    ) = notClosed { bestByLoop(impl.entryView, selector, max = false) }

    // Sorts the elements by the keys the selector gives, then writes them back in that order.
    private fun <T, K : BuiltinReference<K>> sortInPlace(
        target: CollectionReferenceImpl<T>,
        selector: BlockScope<R>.(value: T) -> K,
        descending: Boolean
    ) {
        val sorted = sortedByLoop(target.list(target.operand), selector, descending)
        target.replaceAll(scopeBlock, sorted.impl)
    }

    // A var of any program value, for the loops written with this scope.
    internal fun <T> variableOf(value: T): PropertyDelegateProvider<Any?, MutableProperty<T>> =
        PropertyDelegateProvider { _, property -> value.held(property) }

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

    override fun <T : Any> Async(
        supervised: Boolean,
        body: BlockScope<T>.() -> T
    ): DeferredReference<T> = notClosed {
        val (handle, result) = asyncTask(supervised, body)
        DeferredReferenceImpl(handle, result)
    }

    // A task whose body gives a value, or returns it early. The leaves of the value go through
    // cells the task shares with this scope. Their number is only known once the body is built,
    // so the cells are declared after it, then the code jumps back to launch the task.
    private fun <T : Any> asyncTask(
        supervised: Boolean,
        body: BlockScope<T>.() -> T
    ): Pair<LocalVariable<Int>, T> {
        val cellsLabel = scopeBlock.label("async_cells")
        val launchLabel = scopeBlock.label("async_launch")
        val launchedLabel = scopeBlock.label("async_launched")
        val interceptor = ResultInterceptor<T>(scopeBlock.variables)

        scopeBlock.jump(cellsLabel)
        launchLabel.place()

        val handle = launchTask("async", OfDeferred, supervised) { block ->
            val returnLabel = block.label("async_return")
            val bodyBlock = block.child("body", interceptor, returnLabel)

            bodyBlock.scoped(body).onSuccess { value -> interceptor.intercept(bodyBlock, value) }
            returnLabel.place()

            Literal(true).referenceImpl.operand.emit(block)
            block.addInstruction(ReturnTaskInstruction)
        }

        scopeBlock.jump(launchedLabel)
        cellsLabel.place()

        val result = checkNotNull(interceptor.result) {
            "Async body never gives a value. It always aborts or throws."
        }

        interceptor.cells.forEach { cell ->
            scopeBlock.addInstruction(NullLiteralInstruction)
            cell.declare(scopeBlock)
        }

        scopeBlock.jump(launchLabel)
        launchedLabel.place()

        return handle to result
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

    // The task returns true, its value is in the cells.
    override fun <T> DeferredReference<T>.Await(): T = notClosed {
        operand.emit(scopeBlock)
        scopeBlock.addInstruction(AwaitTaskInstruction)
        scopeBlock.addInstruction(DropStackInstruction)

        result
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
    // The task returns true, or the await gives null when the timeout runs out first.
    override fun <T : Any> WithTimeoutOrNull(
        timeout: CompositeReference<Duration, DurationMapper>,
        body: BlockScope<T>.() -> T
    ): OptionalReference<T> = notClosed {
        val (handle, result) = asyncTask(supervised = true, body)
        val type = ValueType.nullable(BuiltinType.Boolean.valueType)
        val completed = scopeBlock.variables.createLocal("timeout", type, temporary = true)

        handle.emit(scopeBlock)
        timeout.emitDuration()
        scopeBlock.addInstruction(AwaitTimeoutTaskInstruction)
        completed.store(scopeBlock)

        presentOf(completed, result)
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
    override fun <T> MeasureTimedValue(
        body: BlockScope<R>.() -> T
    ): TimedValue<T> = notClosed {
        val mark = markTime()

        val value = body().mapLeaves { leaf ->
            val variables = scopeBlock.variables
            val variable = variables.createLocal("value", leaf.valueType, temporary = true)

            leaf.operand.emit(scopeBlock)
            variable.store(scopeBlock)

            variable
        }

        TimedValue(value, elapsed(mark))
    }

    override fun Delay(timeMillis: LongReference) = notClosed {
        timeMillis.referenceImpl.operand.emit(scopeBlock)
        scopeBlock.addInstruction(DelayTimeInstruction)
    }

    override fun Delay(duration: CompositeReference<Duration, DurationMapper>) = notClosed {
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

        return CompositeReferenceImpl(transfer)
    }

    private fun CompositeReference<Duration, DurationMapper>.emitDuration() =
        leavesOf(this).forEach { it.operand.emit(scopeBlock) }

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

    // A flow emitted by a task through the collector, its elements built from each iteration.
    private fun <E, T> produce(
        collector: (operand: Operand) -> FlowCollectorReferenceImpl<E>,
        element: (element: ElementHandle) -> T,
        body: BlockScope<Nothing>.(collector: FlowCollectorReference<E>) -> Unit
    ): FlowReference<T> = notClosed {
        val handle = scopeBlock.variables.createLocal("collector", ValueType.OfFlowCollector)
        val endLabel = scopeBlock.label("produce_end")
        scopeBlock.addInstruction { ProduceStreamInstruction(endLabel.index) }

        val block = scopeBlock.task("produce")
        handle.store(block)
        block.scoped { body(collector(handle)) }
        block.addInstruction(EndTaskInstruction)
        endLabel.place()

        val flow = scopeBlock.variables.createLocal("produce", ValueType.OfFlow, temporary = true)
        flow.store(scopeBlock)

        FlowReferenceImpl(flow, element)
    }

    // A flow of the same elements, emitted by their leaves and built like the source ones.
    private fun <T> FlowReference<T>.derived(
        body: BlockScope<Nothing>.(collector: FlowCollectorReference<T>) -> Unit
    ): FlowReference<T> = produce(
        collector = FlowCollectorReferenceImpl.Companion::derived,
        element = impl::element,
        body = body
    )

    // The collector takes what the adapter exports, the elements are read like an output.
    override fun <T, M> Produce(
        adapter: ExportAdapter<T, M>,
        body: BlockScope<Nothing>.(collector: FlowCollectorReference<T>) -> Unit
    ): FlowReference<T> = produce(
        collector = { FlowCollectorReferenceImpl.of(it, adapter) },
        element = { element -> adapter.pulledFrom(element) },
        body = body
    )

    override fun <E> FlowCollectorReference<E>.Emit(value: E) = notClosed {
        impl.emit(scopeBlock, value)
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
        var count by LocalVariable.Property(currentBlock, listOf(variable), reference)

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

    override fun <T, U, M> FlowReference<T>.Map(
        adapter: ExportAdapter<U, M>,
        transform: BlockScope<Nothing>.(value: T) -> U
    ): FlowReference<U> = Produce(adapter) { collector ->
        For(this@Map) { _, value ->
            collector.Emit(transform(value))
        }
    }

    override fun <T> FlowReference<T>.Filter(
        predicate: BlockScope<Nothing>.(value: T) -> BooleanReference
    ): FlowReference<T> = derived { collector ->
        For(this@Filter) { _, value ->
            If(predicate(value)) {
                collector.Emit(value)
            }
        }
    }

    // Like Kotlin, a count that is not positive throws IllegalArgumentException right away.
    override fun <T> FlowReference<T>.Take(count: IntReference): FlowReference<T> {
        val limit by count
        val message = Literal("Requested element count ") + limit + " should be positive"

        require(limit GreaterThan Literal(0), message)

        return derived { collector ->
            var taken by Literal(0)

            For(this@Take) { loop, value ->
                collector.Emit(value)
                taken += Literal(1)

                If(taken GreaterThanOrEqual limit) {
                    loop.Break()
                }
            }
        }
    }

    override fun <T> FlowReference<T>.FilterNot(
        predicate: BlockScope<Nothing>.(value: T) -> BooleanReference
    ): FlowReference<T> = Filter { predicate(it).Not() }

    override fun <T> FlowReference<T>.TakeWhile(
        predicate: BlockScope<Nothing>.(value: T) -> BooleanReference
    ): FlowReference<T> = derived { collector ->
        For(this@TakeWhile) { loop, value ->
            If(predicate(value).Not()) {
                loop.Break()
            }

            collector.Emit(value)
        }
    }

    // Like Kotlin, a negative count throws IllegalArgumentException right away.
    override fun <T> FlowReference<T>.Drop(count: IntReference): FlowReference<T> {
        val limit by count
        val message = Literal("Drop count should be non-negative, but had ") + limit

        require(limit GreaterThanOrEqual Literal(0), message)

        return derived { collector ->
            var dropped by Literal(0)

            For(this@Drop) { _, value ->
                If(dropped GreaterThanOrEqual limit) {
                    collector.Emit(value)
                }.Else {
                    dropped += Literal(1)
                }
            }
        }
    }

    // Like Kotlin's require, throws IllegalArgumentException with the message when false.
    private fun require(value: BooleanReference, message: StringReference) = notClosed {
        value.referenceImpl.operand.emit(scopeBlock)
        message.referenceImpl.operand.emit(scopeBlock)
        scopeBlock.addInstruction(RequireRuntimeInstruction)
    }

    override fun <T> FlowReference<T>.DropWhile(
        predicate: BlockScope<Nothing>.(value: T) -> BooleanReference
    ): FlowReference<T> = derived { collector ->
        var dropping by Literal(true)

        For(this@DropWhile) { _, value ->
            If(dropping) {
                dropping = predicate(value)
            }

            If(dropping.Not()) {
                collector.Emit(value)
            }
        }
    }

    override fun <T> FlowReference<T>.OnEach(
        action: BlockScope<Nothing>.(value: T) -> Unit
    ): FlowReference<T> = derived { collector ->
        For(this@OnEach) { _, value ->
            action(value)
            collector.Emit(value)
        }
    }

    override fun <T> FlowReference<T>.First(): T = Take(Literal(1)).ToList().First()

    override fun <T> FlowReference<T>.FirstOrNull(): OptionalReference<T> =
        Take(Literal(1)).ToList().FirstOrNull()
}