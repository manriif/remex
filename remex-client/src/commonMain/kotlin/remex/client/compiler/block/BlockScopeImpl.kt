package remex.client.compiler.block

import remex.adapter.Mapper
import remex.adapter.SealedObjectMapper
import remex.adapter.Twin
import remex.client.adapter.ExporterImpl
import remex.client.compiler.Label
import remex.client.compiler.SourceFrame
import remex.client.compiler.SourcePosition
import remex.client.compiler.exit
import remex.client.compiler.line
import remex.client.compiler.flow.DoWhileConditionImpl
import remex.client.compiler.flow.DoWhileScopeImpl
import remex.client.compiler.flow.EnumWhenImpl
import remex.client.compiler.flow.ExpressionInternal.Companion.impl
import remex.client.compiler.flow.IfImpl
import remex.client.compiler.flow.IterationFlow
import remex.client.compiler.flow.MappedObjectWhenImpl
import remex.client.compiler.flow.RangeWhenImpl
import remex.client.compiler.flow.SealedObjectWhenImpl
import remex.client.compiler.flow.SealedWhenImpl
import remex.client.compiler.flow.SubjectWhenImpl
import remex.client.compiler.flow.TryImpl
import remex.client.compiler.flow.WhenScopeImpl
import remex.client.compiler.literal.LiteralScopeImpl
import remex.client.compiler.range.impl
import remex.client.compiler.reference.BuiltinType
import remex.client.compiler.reference.FaultReferenceImpl
import remex.client.compiler.reference.OptionalReferenceImpl
import remex.client.compiler.reference.ReferenceInternal.Companion.referenceImpl
import remex.client.compiler.reference.capability.numeric
import remex.client.compiler.reference.impl
import remex.client.compiler.reference.leavesOf
import remex.client.compiler.reference.mapLeaves
import remex.client.compiler.reference.operand.CreateThrowableOperand
import remex.client.compiler.reference.optionalOf
import remex.client.compiler.variable.LocalVariable
import remex.client.dsl.BlockScope
import remex.client.dsl.BlockScope.MutableProperty
import remex.client.dsl.Expression
import remex.client.dsl.ServiceLambda
import remex.client.dsl.SourceCall
import remex.client.dsl.flow.Conditional
import remex.client.dsl.flow.DoWhileCondition
import remex.client.dsl.flow.DoWhileScope
import remex.client.dsl.flow.EnumWhenScope
import remex.client.dsl.flow.If
import remex.client.dsl.flow.LoopControl
import remex.client.dsl.flow.RangeWhenScope
import remex.client.dsl.flow.SealedObjectWhenScope
import remex.client.dsl.flow.SealedWhenScope
import remex.client.dsl.flow.SubjectWhenScope
import remex.client.dsl.flow.Try
import remex.client.dsl.flow.WhenScope
import remex.client.dsl.literal.LiteralScope
import remex.client.dsl.range.Progression
import remex.client.dsl.reference.Condition
import remex.client.dsl.reference.FaultReference
import remex.client.dsl.reference.ThrowableReference
import remex.client.fault.CatchableImpl.Companion.impl
import remex.client.fault.ConcreteCatchable
import remex.client.field.ExportField
import remex.client.field.ExportFields
import remex.client.field.FieldGetter
import remex.client.invocable.Invocable
import remex.client.invocable.InvocableFunction
import remex.client.invocable.InvocableImpl
import remex.client.invocable.InvocableImpl.Companion.impl
import remex.client.invocable.InvocableProgram
import remex.internal.instruction.CloseResourceInstruction
import remex.internal.instruction.EchoRuntimeInstruction
import remex.internal.instruction.IfTrueJumpInstruction
import remex.internal.instruction.ToJumpInstruction
import remex.reference.ArrayReference
import remex.reference.BooleanReference
import remex.reference.BuiltinReference
import remex.reference.ByteArrayReference
import remex.reference.ByteReference
import remex.reference.CharReference
import remex.reference.CollectionReference
import remex.reference.CompositeReference
import remex.reference.DoubleReference
import remex.reference.EnumReference
import remex.reference.FloatReference
import remex.reference.FlowReference
import remex.reference.IntReference
import remex.reference.LongReference
import remex.reference.MapReference
import remex.reference.NumberReference
import remex.reference.OptionalReference
import remex.reference.Reference
import remex.reference.ResourceReference
import remex.reference.SealedObjectReference
import remex.reference.SealedReference
import remex.reference.ShortReference
import remex.reference.StringReference
import remex.utils.closeable.UnsafeCloseableScope
import kotlin.properties.PropertyDelegateProvider
import kotlin.properties.ReadOnlyProperty
import kotlin.reflect.KMutableProperty
import kotlin.reflect.KProperty


internal class BlockScopeImpl<R : Any>(
    override val scopeBlock: Block<R>,
    private val scopeInterceptor: ReturnInterceptor<R>,
    private val scopeReturnLabel: Label,
    override val currentBlock: CurrentBlock
) : CollectionScopeImpl<R>,
    ConcurrentScopeImpl<R>,
    StreamScopeImpl<R>,
    TimeScopeImpl<R>,
    LiteralScope by LiteralScopeImpl,
    UnsafeCloseableScope() {

    override fun checkOpen() = ensureNotClosed()

    ///////////////////////////////////////////////////////////////////////////
    // Runtime
    ///////////////////////////////////////////////////////////////////////////

    override fun Abort(exitCode: IntReference): Nothing = notClosed {
        throw AbortBlockInterruption(exitCode.referenceImpl.operand, scopeBlock.frame)
    }

    override fun Throw(throwable: ThrowableReference): Nothing = notClosed {
        throw ThrowBlockInterruption(throwable.referenceImpl.operand, scopeBlock.frame)
    }

    override fun Return(value: R): Nothing = notClosed {
        throw ReturnBlockInterruption(scopeReturnLabel, scopeInterceptor, value, scopeBlock.frame)
    }

    override fun Echo(message: StringReference) = notClosed {
        message.referenceImpl.operand.emit(scopeBlock)
        scopeBlock.addInstruction(EchoRuntimeInstruction)
    }

    override fun Echo(message: String) = Echo(Literal(message))

    ///////////////////////////////////////////////////////////////////////////
    // Source
    ///////////////////////////////////////////////////////////////////////////

    override fun SourceEnter(function: String?, enclosing: SourceCall?): SourceCall {
        val call = when (function) {
            null -> SourceCall((enclosing ?: SourceCurrent()).function, task = true)
            else -> SourceCall(function, task = false)
        }

        scopeBlock.frame = SourceFrame(call, null, scopeBlock.frame)
        return call
    }

    // A program enters its frame before its body runs.
    override fun SourceCurrent(): SourceCall = checkNotNull(scopeBlock.frame) {
        "A program body writes in the frame of its program"
    }.call

    override fun SourceLine(call: SourceCall, file: String, line: Int) {
        scopeBlock.frame = scopeBlock.frame.line(call, SourcePosition(file, line))
    }

    override fun SourceExit(call: SourceCall) {
        scopeBlock.frame = scopeBlock.frame.exit(call)
    }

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
        cause: ThrowableReference?
    ): FaultReference<T> = notClosed {
        val operand = CreateThrowableOperand(impl, data, cause?.referenceImpl?.operand)
        FaultReferenceImpl(operand, impl, data)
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

    // A var of any program value, for the loops written with this scope.
    override fun <T> Variable(value: T): PropertyDelegateProvider<Any?, MutableProperty<T>> =
        PropertyDelegateProvider { _, property -> value.held(property) }

    override fun <B : Function<*>> Lambda(
        body: B
    ): PropertyDelegateProvider<Any?, ReadOnlyProperty<Any?, B>> =
        PropertyDelegateProvider { _, property ->
            notClosed { scopeBlock.define(body, property.name) }
            ReadOnlyProperty { _, _ -> body }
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
        val values = BranchValues()
        var variables: List<LocalVariable<*>>? = null

        impl.handleBranches { contextBlock, given ->
            val leaves = leavesOf(values.stored(given))

            val locals = variables ?: leaves
                .map { scopeBlock.variables.createLocal(property.name, it.valueType) }
                .also { variables = it }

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

        @Suppress("UNCHECKED_CAST")
        LocalVariable.Property(currentBlock, locals, values.read(locals) as T)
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
        // The subject is read before the when block opens.
        val subject = value.once()

        EnumWhenImpl<R, E, T>(scopeBlock.child("when"), subject).apply(body)
    }

    // An absent enum has a null position, which the switch sends to Else.
    override fun <E : Enum<E>, T> When(
        value: OptionalReference<EnumReference<E>>,
        body: EnumWhenScope<R, E, T>.() -> Unit
    ): Conditional<R, T> = notClosed {
        val subject = optionalOf(value).value.once()
        EnumWhenImpl<R, E, T>(scopeBlock.child("when"), subject).apply(body)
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
    ): Conditional<R, T> = rangeWhen(value, LiteralScopeImpl::Literal, ::numericWithin, body)

    override fun <T> When(
        value: ShortReference,
        body: RangeWhenScope<R, ShortReference, Short, T>.() -> Unit
    ): Conditional<R, T> = rangeWhen(value, LiteralScopeImpl::Literal, ::numericWithin, body)

    override fun <T> When(
        value: IntReference,
        body: RangeWhenScope<R, IntReference, Int, T>.() -> Unit
    ): Conditional<R, T> = rangeWhen(value, LiteralScopeImpl::Literal, ::numericWithin, body)

    override fun <T> When(
        value: LongReference,
        body: RangeWhenScope<R, LongReference, Long, T>.() -> Unit
    ): Conditional<R, T> = rangeWhen(value, LiteralScopeImpl::Literal, ::numericWithin, body)

    override fun <T> When(
        value: FloatReference,
        body: RangeWhenScope<R, FloatReference, Float, T>.() -> Unit
    ): Conditional<R, T> = rangeWhen(value, LiteralScopeImpl::Literal, ::numericWithin, body)

    override fun <T> When(
        value: DoubleReference,
        body: RangeWhenScope<R, DoubleReference, Double, T>.() -> Unit
    ): Conditional<R, T> = rangeWhen(value, LiteralScopeImpl::Literal, ::numericWithin, body)

    override fun <T> When(
        value: CharReference,
        body: RangeWhenScope<R, CharReference, Char, T>.() -> Unit
    ): Conditional<R, T> = rangeWhen(value, LiteralScopeImpl::Literal, ::charWithin, body)

    override fun <T> When(
        value: StringReference,
        body: RangeWhenScope<R, StringReference, String, T>.() -> Unit
    ): Conditional<R, T> = rangeWhen(value, LiteralScopeImpl::Literal, ::stringWithin, body)

    override fun <V : Reference, K, T> When(
        value: V,
        literal: (K) -> V,
        body: SubjectWhenScope<R, V, K, T>.() -> Unit
    ): Conditional<R, T> = notClosed {
        // The subject is read before the when block opens.
        val subject = value.once()

        SubjectWhenImpl<R, V, K, T>(scopeBlock.child("when"), subject, literal).apply(body)
    }

    override fun <K : Comparable<K>, M : Mapper<*, *>, T> When(
        value: CompositeReference<K, M>,
        literal: (K) -> CompositeReference<K, M>,
        body: RangeWhenScope<R, CompositeReference<K, M>, K, T>.() -> Unit
    ): Conditional<R, T> = rangeWhen(value, literal, ::compositeWithin, body)

    // The subject is read before the when block opens.
    private fun <V : Reference, K : Comparable<K>, T> rangeWhen(
        value: V,
        literal: (K) -> V,
        within: (value: V, first: V, last: V) -> BooleanReference,
        body: RangeWhenScope<R, V, K, T>.() -> Unit
    ): Conditional<R, T> = notClosed {
        val subject = value.once()

        RangeWhenImpl<R, V, K, T>(scopeBlock.child("when"), subject, literal, within).apply(body)
    }

    // A value read once into locals, like the subject of a when, so each use sees the same value.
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

    private fun <K, M : Mapper<*, *>> compositeWithin(
        value: CompositeReference<K, M>,
        first: CompositeReference<K, M>,
        last: CompositeReference<K, M>
    ): BooleanReference {
        val zero = LiteralScopeImpl.Literal(0)
        val afterFirst = value.impl.CompareTo(first).impl.GreaterThanOrEqual(zero)

        return afterFirst.impl.And(value.impl.CompareTo(last).impl.LessThanOrEqual(zero))
    }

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
        body: SealedObjectWhenScope<R, M, CompositeReference<M, P>, T>.() -> Unit
    ): Conditional<R, T> = notClosed {
        // The subject is read before the when block opens.
        val subject = value.once()

        MappedObjectWhenImpl<R, M, P, T>(scopeBlock.child("when"), subject, objects, literal)
            .apply(body)
    }

    override fun <M : Any, T> When(
        value: SealedObjectReference<M>,
        objects: SealedObjectMapper<M>,
        body: SealedObjectWhenScope<R, M, SealedObjectReference<M>, T>.() -> Unit
    ): Conditional<R, T> = notClosed {
        // The subject is read before the when block opens.
        val subject = value.once()

        SealedObjectWhenImpl<R, M, T>(scopeBlock.child("when"), subject, objects).apply(body)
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
            null -> null
            else -> error("${condition::class.simpleName} is not a condition of the Remex client")
        }

        // A body that always leaves before While runs once, like do { break } while (c) in Kotlin.
        // Only a Continue would reach the condition, which such a body never gives.
        check(condition != null || !flow.continued) {
            "Continue jumps to the While condition, which the Do body never reaches"
        }

        flow.applyCondition {
            if (condition != null) {
                condition.impl.operand.emit(block)
                block.addInstruction { IfTrueJumpInstruction(flow.bodyLabel.index) }
            }
        }
    }

    override fun While(
        condition: Condition,
        body: BlockScope<R>.(LoopControl) -> Unit
    ) = notClosed {
        val block = scopeBlock.child("while")
        val flow = IterationFlow(block)

        // The condition comes after the body, so an iteration takes a single jump.
        block.addInstruction { ToJumpInstruction(flow.conditionLabel.index) }
        flow.applyBody(body)

        flow.applyCondition {
            condition.impl.operand.emit(block)
            block.addInstruction { IfTrueJumpInstruction(flow.bodyLabel.index) }
        }
    }

    override fun <T : BuiltinReference<T>> For(
        progression: Progression<T, *>,
        body: BlockScope<R>.(control: LoopControl, value: T) -> Unit
    ) = notClosed {
        progression.impl.loop(scopeBlock.child("for"), body)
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
        collection.impl.asFlow().loop(scopeBlock.child("for"), body, closes = false)
    }

    override fun <K, V> For(
        map: MapReference<K, V>,
        body: BlockScope<R>.(control: LoopControl, entry: Map.Entry<K, V>) -> Unit
    ) = notClosed {
        map.impl.asFlow().loop(scopeBlock.child("for"), body, closes = false)
    }

    override fun <T> For(
        array: ArrayReference<T>,
        body: BlockScope<R>.(control: LoopControl, value: T) -> Unit
    ) = notClosed {
        array.impl.asFlow().loop(scopeBlock.child("for"), body, closes = false)
    }
    ///////////////////////////////////////////////////////////////////////////
    // Resources
    ///////////////////////////////////////////////////////////////////////////

    override fun ResourceReference<*>.Close() = notClosed {
        referenceImpl.operand.emit(scopeBlock)
        scopeBlock.addInstruction(CloseResourceInstruction)
    }

    // The resource is read once, like the receiver of Kotlin's use.
    override fun <S : ResourceReference<*>, T> S.Use(
        body: BlockScope<R>.(resource: S) -> T
    ): Expression<T> = notClosed {
        val resource = once()

        Try { body(resource) }.Finally { resource.Close() }
    }
}