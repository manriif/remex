/**
 * Copyright (C) 2026 Maanrifa Bacar Ali
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
package remex.client.compiler.block

import remex.adapter.Mapper
import remex.adapter.SealedObjectMapper
import remex.client.compiler.Label
import remex.client.compiler.SourceFrame
import remex.client.compiler.SourcePosition
import remex.client.compiler.exit
import remex.client.compiler.flow.DoWhileConditionImpl
import remex.client.compiler.flow.DoWhileScopeImpl
import remex.client.compiler.flow.EnumWhenImpl
import remex.client.compiler.flow.GuardedWhenImpl
import remex.client.compiler.flow.IfImpl
import remex.client.compiler.flow.IterationFlow
import remex.client.compiler.flow.KnownRangeWhenImpl
import remex.client.compiler.flow.KnownWhenImpl
import remex.client.compiler.flow.MappedObjectWhenImpl
import remex.client.compiler.flow.NullableWhenImpl
import remex.client.compiler.flow.RangeWhenImpl
import remex.client.compiler.flow.SealedObjectWhenImpl
import remex.client.compiler.flow.SealedWhenImpl
import remex.client.compiler.flow.SubjectWhenImpl
import remex.client.compiler.flow.TryImpl
import remex.client.compiler.flow.WhenScopeImpl
import remex.client.compiler.line
import remex.client.compiler.literal.Literals
import remex.client.compiler.range.impl
import remex.client.compiler.reference.BuiltinType
import remex.client.compiler.reference.ReferenceInternal.Companion.referenceImpl
import remex.client.compiler.reference.capability.numeric
import remex.client.compiler.reference.impl
import remex.client.compiler.reference.leavesOf
import remex.client.compiler.reference.mutableEntryView
import remex.client.compiler.reference.optional
import remex.client.compiler.reference.optionalOf
import remex.client.compiler.reference.ordinal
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
import remex.client.dsl.flow.ExhaustiveWhen
import remex.client.dsl.flow.If
import remex.client.dsl.flow.LoopControl
import remex.client.dsl.flow.NullableEnumWhenScope
import remex.client.dsl.flow.NullableSealedObjectWhenScope
import remex.client.dsl.flow.NullableSealedWhenScope
import remex.client.dsl.flow.NullableWhenScope
import remex.client.dsl.flow.RangeWhenScope
import remex.client.dsl.flow.SealedObjectWhenScope
import remex.client.dsl.flow.SealedWhenScope
import remex.client.dsl.flow.SubjectWhenScope
import remex.client.dsl.flow.Try
import remex.client.dsl.flow.WhenScope
import remex.client.dsl.literal.NullLiterals
import remex.client.dsl.position
import remex.client.dsl.range.Progression
import remex.client.dsl.reference.Condition
import remex.client.dsl.reference.MutableEntryReference
import remex.client.dsl.reference.MutableMapReference
import remex.client.dsl.reference.ThrowableReference
import remex.client.invocable.Invocable
import remex.client.invocable.InvocableImpl.Companion.impl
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
import remex.reference.ComparableReference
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
import remex.reference.TypedReference
import kotlin.properties.PropertyDelegateProvider
import kotlin.properties.ReadOnlyProperty
import kotlin.reflect.KMutableProperty
import kotlin.reflect.KProperty

/**
 * The scope of a block of a program, which writes its statements on top of its expressions.
 */
internal open class BlockScopeImpl<R : Any>(
    scopeBlock: Block<R>,
    scopeInterceptor: ReturnInterceptor<R>,
    scopeReturnLabel: Label,
    currentBlock: CurrentBlock
) : ExpressionScopeImpl<R>(scopeBlock, scopeInterceptor, scopeReturnLabel, currentBlock),
    CollectionScopeImpl<R>,
    ConcurrentScopeImpl<R>,
    StreamScopeImpl<R>,
    TimeScopeImpl<R> {

    /**
     * A scope writing in [block], a child of the block of [around], whose returns it keeps.
     */
    constructor(block: Block<R>, around: ExpressionScopeImpl<R>) : this(
        scopeBlock = block,
        scopeInterceptor = around.scopeInterceptor,
        scopeReturnLabel = around.scopeReturnLabel,
        currentBlock = around.currentBlock
    )

    // A block holds statements, so it writes a block of statements directly.
    override fun <T> InBlock(body: BlockScope<R>.() -> T): T = notClosed { body() }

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

    override fun <I> Invocable<*, I, Unit, Unit>.invoke(import: I) = invoke(impl, import)

    override fun Invocable<Unit, Unit, Unit, Unit>.invoke() = invoke(impl, Unit)

    override fun <I> Invocable<*, I, Unit, Unit>.invoke(
        import: I,
        lambdas: List<ServiceLambda?>
    ) = invoke(impl, import, lambdas)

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

    ///////////////////////////////////////////////////////////////////////////
    // Variables and lambdas
    ///////////////////////////////////////////////////////////////////////////

    // A var of any program value, for the loops written with this scope.
    override fun <T> Variable(value: T): PropertyDelegateProvider<Any?, MutableProperty<T>> =
        PropertyDelegateProvider { _, property ->
            value.held(property)
        }

    override fun <B : Function<*>> Lambda(
        body: B
    ): PropertyDelegateProvider<Any?, ReadOnlyProperty<Any?, B>> =
        PropertyDelegateProvider { _, property ->
            notClosed { scopeBlock.define(body, property.name) }

            ReadOnlyProperty { _, _ ->
                body
            }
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

    override fun <T, M : Mapper<*, *>> CompositeReference<T, M>.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<CompositeReference<T, M>> = notClosed { held(property) }

    // One local per leaf. A val names a temporary result in place instead of copying it.
    // A var still needs its own cell.
    private fun <T> T.held(property: KProperty<*>): MutableProperty<T> {
        // A Null that nothing shapes, like the value of a Let whose transform always returns, is
        // always null, so it needs no local.
        if (this is NullLiterals) {
            return LocalVariable.Property(currentBlock, emptyList(), this)
        }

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

    override fun <T> Expression<T>.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<T> = notClosed {
        val [locals, value] = store(
            local = { scopeBlock.variables.createLocal(property.name, it.valueType) },
            initialize = { variable, block ->
                variable.initialize(block, property)
            }
        )

        LocalVariable.Property(currentBlock, locals, value)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Control flows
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
        val block = scopeBlock.child("when")
        val scope = WhenScopeImpl<R, T>(block, this)

        block.scoped { scope.use(body) }
        scope
    }

    override fun <M : Any, T> When(
        value: SealedReference<M>,
        body: SealedWhenScope<R, M, T>.() -> Unit
    ): ExhaustiveWhen<R, T> = sealedWhen(value, body)

    // The extension receiver of When is a scope too, whose DSL marker hides the members of this.
    override fun <M : Any, T> BlockScope<R>.When(
        value: SealedReference<M?>,
        body: NullableSealedWhenScope<R, M, T>.() -> Unit
    ): ExhaustiveWhen<R, T> = this@BlockScopeImpl.sealedWhen(value, body)

    private fun <M : Any, T> sealedWhen(
        value: SealedReference<M?>,
        body: NullableSealedWhenScope<R, M, T>.() -> Unit
    ): ExhaustiveWhen<R, T> = notClosed {
        branches({ SealedWhenImpl(it, this, value) }, body)
    }

    override fun <E : Enum<E>, T> When(
        value: EnumReference<E>,
        body: EnumWhenScope<R, E, T>.() -> Unit
    ): ExhaustiveWhen<R, T> = notClosed {
        // The subject is read before the when block opens.
        val subject = value.once()

        branches({ EnumWhenImpl(it, this, subject, absent = null) }, body)
    }

    // An absent enum has a null position, which the switch sends past its branches.
    override fun <E : Enum<E>, T> When(
        value: OptionalReference<EnumReference<E>>,
        body: NullableEnumWhenScope<R, E, T>.() -> Unit
    ): ExhaustiveWhen<R, T> = notClosed {
        val subject = optionalOf(value).value.once()
        val absent = subject.ordinal.optional.IsNull()

        branches({ EnumWhenImpl(it, this, subject, absent) }, body)
    }

    override fun <T> When(
        value: BooleanReference,
        body: SubjectWhenScope<R, BooleanReference, Boolean, T>.() -> Unit
    ): ExhaustiveWhen<R, T> = notClosed {
        val subject = value.once()
        val literal: (Boolean) -> BooleanReference = Literals::Literal

        branches({ KnownWhenImpl(it, this, subject, literal, listOf(true, false)) }, body)
    }

    override fun <T> When(
        value: ByteReference,
        body: RangeWhenScope<R, ByteReference, Byte, T>.() -> Unit
    ): Conditional<R, T> = rangeWhen(value, Literals::Literal, ::numericWithin, body)

    override fun <T> When(
        value: ShortReference,
        body: RangeWhenScope<R, ShortReference, Short, T>.() -> Unit
    ): Conditional<R, T> = rangeWhen(value, Literals::Literal, ::numericWithin, body)

    override fun <T> When(
        value: IntReference,
        body: RangeWhenScope<R, IntReference, Int, T>.() -> Unit
    ): Conditional<R, T> = rangeWhen(value, Literals::Literal, ::numericWithin, body)

    override fun <T> When(
        value: LongReference,
        body: RangeWhenScope<R, LongReference, Long, T>.() -> Unit
    ): Conditional<R, T> = rangeWhen(value, Literals::Literal, ::numericWithin, body)

    override fun <T> When(
        value: FloatReference,
        body: RangeWhenScope<R, FloatReference, Float, T>.() -> Unit
    ): Conditional<R, T> = rangeWhen(value, Literals::Literal, ::numericWithin, body)

    override fun <T> When(
        value: DoubleReference,
        body: RangeWhenScope<R, DoubleReference, Double, T>.() -> Unit
    ): Conditional<R, T> = rangeWhen(value, Literals::Literal, ::numericWithin, body)

    override fun <T> When(
        value: CharReference,
        body: RangeWhenScope<R, CharReference, Char, T>.() -> Unit
    ): Conditional<R, T> = rangeWhen(value, Literals::Literal, ::charWithin, body)

    override fun <T> When(
        value: StringReference,
        body: RangeWhenScope<R, StringReference, String, T>.() -> Unit
    ): Conditional<R, T> = rangeWhen(value, Literals::Literal, ::stringWithin, body)

    override fun <V, K : Comparable<K>, T> BlockScope<R>.When(
        value: OptionalReference<V>,
        body: NullableWhenScope<R, V, K, T>.() -> Unit
    ): Conditional<R, T> where V : ComparableReference<V>, V : TypedReference<K> =
        this@BlockScopeImpl.nullableWhen(value, body)

    override fun <V : Reference, K, T> When(
        value: V,
        literal: (K) -> V,
        body: SubjectWhenScope<R, V, K, T>.() -> Unit
    ): Conditional<R, T> = notClosed {
        // The subject is read before the when block opens.
        val subject = value.once()

        branches({ SubjectWhenImpl(it, this, subject, literal) }, body)
    }

    override fun <K : Comparable<K>, M : Mapper<*, *>, T> When(
        value: CompositeReference<K, M>,
        literal: (K) -> CompositeReference<K, M>,
        body: RangeWhenScope<R, CompositeReference<K, M>, K, T>.() -> Unit
    ): Conditional<R, T> = rangeWhen(value, literal, ::compositeWithin, body)

    override fun <K : Comparable<K>, M : Mapper<*, *>, T> When(
        value: CompositeReference<K, M>,
        literal: (K) -> CompositeReference<K, M>,
        entries: List<K>,
        body: RangeWhenScope<R, CompositeReference<K, M>, K, T>.() -> Unit
    ): ExhaustiveWhen<R, T> = notClosed {
        // The subject is read before the when block opens.
        val subject = value.once()

        branches(
            create = { block ->
                KnownRangeWhenImpl(block, this, subject, literal, ::compositeWithin, entries)
            },
            body = body
        )
    }

    // The subject is read before the when block opens.
    private fun <V : Reference, K : Comparable<K>, T> rangeWhen(
        value: V,
        literal: (K) -> V,
        within: (value: V, first: V, last: V) -> BooleanReference,
        body: RangeWhenScope<R, V, K, T>.() -> Unit
    ): Conditional<R, T> = notClosed {
        val subject = value.once()

        branches({ RangeWhenImpl(it, this, subject, literal, within) }, body)
    }

    // A builtin that may be null checks itself, so its value is the subject, null in its leaf.
    // The extension receiver of When is a scope too, whose DSL marker hides the members of this.
    private fun <V : ComparableReference<V>, K : Comparable<K>, T> nullableWhen(
        value: OptionalReference<V>,
        body: NullableWhenScope<R, V, K, T>.() -> Unit
    ): Conditional<R, T> = notClosed {
        val subject = optionalOf(value).value.once()
        branches({ NullableWhenImpl(it, this, subject) }, body)
    }

    // The branches of a when are written in its block by its scope, which also writes the calls of
    // their conditions. An interruption in the scope, like a Return of an inline function, is
    // written in that block too, and tells the when that its branches are never left.
    private fun <S : GuardedWhenImpl<R, *>> branches(
        create: (Block<R>) -> S,
        body: S.() -> Unit
    ): S {
        val block = scopeBlock.child("when")
        val scope = create(block)

        scope.written(block.scoped<Unit> { scope.use(body) })
        return scope
    }

    private fun <N : NumberReference<N>> numericWithin(value: N, first: N, last: N) =
        value.numeric.GreaterThanOrEqual(first).impl.And(value.numeric.LessThanOrEqual(last))

    private fun <K, M : Mapper<*, *>> compositeWithin(
        value: CompositeReference<K, M>,
        first: CompositeReference<K, M>,
        last: CompositeReference<K, M>
    ): BooleanReference {
        val zero = Literals.Literal(0)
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
    ): ExhaustiveWhen<R, T> = notClosed {
        // The subject is read before the when block opens.
        val subject = value.once()

        branches({ MappedObjectWhenImpl(it, this, subject, objects, literal, null) }, body)
    }

    // The whole optional is read once, so the check of a transfer with several leaves is too.
    override fun <M : Any, P : Mapper<M, *>, T> When(
        value: OptionalReference<CompositeReference<M, P>>,
        objects: SealedObjectMapper<M>,
        literal: (M) -> CompositeReference<M, P>,
        body: NullableSealedObjectWhenScope<R, M, CompositeReference<M, P>, T>.() -> Unit
    ): ExhaustiveWhen<R, T> = notClosed {
        val held = optionalOf(optionalOf(value).once())
        val absent = held.IsNull()

        branches({ MappedObjectWhenImpl(it, this, held.value, objects, literal, absent) }, body)
    }

    override fun <M : Any, T> When(
        value: SealedObjectReference<M>,
        objects: SealedObjectMapper<M>,
        body: SealedObjectWhenScope<R, M, SealedObjectReference<M>, T>.() -> Unit
    ): ExhaustiveWhen<R, T> = notClosed {
        // The subject is read before the when block opens.
        val subject = value.once()

        branches({ SealedObjectWhenImpl(it, this, subject, objects, absent = null) }, body)
    }

    // An absent object has a null position, which the switch sends past its branches.
    override fun <M : Any, T> When(
        value: OptionalReference<SealedObjectReference<M>>,
        objects: SealedObjectMapper<M>,
        body: NullableSealedObjectWhenScope<R, M, SealedObjectReference<M>, T>.() -> Unit
    ): ExhaustiveWhen<R, T> = notClosed {
        val subject = optionalOf(value).value.once()
        val absent = subject.position.optional.IsNull()

        branches({ SealedObjectWhenImpl(it, this, subject, objects, absent) }, body)
    }

    override fun Do(body: DoWhileScope<R>.(LoopControl) -> DoWhileCondition) = notClosed {
        val block = scopeBlock.child("do_while")
        val flow = IterationFlow(block)
        var doWhileCondition: DoWhileCondition? = null

        flow.applyBody { control ->
            doWhileCondition = DoWhileScopeImpl(block, this@BlockScopeImpl).use { scope ->
                body(scope, control)
            }
        }

        @Suppress("UNCHECKED_CAST")
        val condition = when (val condition = doWhileCondition) {
            is DoWhileConditionImpl<*> -> (condition as DoWhileConditionImpl<R>).condition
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
                loopWhile(block, flow, condition)
            }
        }
    }

    override fun While(
        condition: Condition,
        body: BlockScope<R>.(LoopControl) -> Unit
    ) = While({ condition }, body)

    override fun While(
        condition: BlockScope<R>.() -> Condition,
        body: BlockScope<R>.(LoopControl) -> Unit
    ) = notClosed {
        val block = scopeBlock.child("while")
        val flow = IterationFlow(block)

        // The condition comes after the body, so an iteration takes a single jump.
        block.addInstruction { ToJumpInstruction(flow.conditionLabel.index) }
        flow.applyBody(body)
        flow.applyCondition { loopWhile(block, flow, condition) }
    }

    // The condition runs where the loop tests it, so the functions it calls run at each test. One
    // that never gives a value, like a Throw, leaves the loop.
    private fun loopWhile(
        block: Block<R>,
        flow: IterationFlow<R>,
        condition: BlockScope<R>.() -> Condition
    ) {
        block.scoped(condition).onSuccess { tested ->
            tested.impl.operand.emit(block)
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

    override fun <K, V> BlockScope<R>.For(
        map: MapReference<K, V>,
        body: BlockScope<R>.(control: LoopControl, entry: Map.Entry<K, V>) -> Unit
    ) = this@BlockScopeImpl.forEntries(map, body)

    // The extension receiver of For is a scope too, whose DSL marker hides the members of this one.
    private fun <K, V> forEntries(
        map: MapReference<K, V>,
        body: BlockScope<R>.(control: LoopControl, entry: Map.Entry<K, V>) -> Unit
    ) = notClosed {
        map.impl.asFlow().loop(scopeBlock.child("for"), body, closes = false)
    }

    override fun <K, V> For(
        map: MutableMapReference<K, V>,
        body: BlockScope<R>.(control: LoopControl, entry: MutableEntryReference<K, V>) -> Unit
    ) = notClosed {
        map.impl.mutableEntryView.asFlow().loop(scopeBlock.child("for"), body, closes = false)
    }

    override fun <T> For(
        array: ArrayReference<T>,
        body: BlockScope<R>.(control: LoopControl, value: T) -> Unit
    ) = notClosed {
        array.impl.asFlow().loop(scopeBlock.child("for"), body, closes = false)
    }
}
