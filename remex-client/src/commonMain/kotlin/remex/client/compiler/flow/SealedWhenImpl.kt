package remex.client.compiler.flow

import remex.adapter.SealedCaseType
import remex.adapter.SealedType
import remex.client.compiler.block.Block
import remex.client.compiler.reference.SealedReferenceImpl
import remex.client.compiler.reference.sealed
import remex.client.compiler.reference.twinOf
import remex.client.compiler.reference.operand.ElementHandle
import remex.client.dsl.BlockDsl
import remex.client.dsl.BlockScope
import remex.client.dsl.flow.SealedWhenScope
import remex.internal.instruction.SwitchSealedInstruction
import remex.internal.value.ValueType
import remex.reference.CollectionReference
import remex.reference.SealedReference

// Like Kotlin's when on a sealed value: a when on its case, read once into a local. Null, and a
// case no branch takes, go to Else.
internal class SealedWhenImpl<R, M : Any, T>(
    block: Block<R>,
    value: SealedReference<M?>
) : SealedWhenScope<R, M, T>,
    SwitchWhenImpl<R, SealedReference<M>, T>(block) {

    private val local = block.variables.createLocal("when", sealedType, temporary = true)
    private val element = ElementHandle(local::emit)
    private val read = value.sealed()

    override val subject: SealedReference<M> =
        SealedReferenceImpl(local::emit, nullable = false, read.type)

    init {
        read.operand.emit(block)
        local.store(block)
    }

    override fun emitSwitched() = local.emit(block)

    override fun switch(first: Int, targets: List<Short>, default: Short) =
        SwitchSealedInstruction(first.toShort(), targets, default)

    @Suppress("UNCHECKED_CAST")
    override fun <C : M, V> Is(
        case: SealedCaseType<C, V>,
        body: @BlockDsl BlockScope<R>.(value: V) -> T
    ) = notClosed {
        val twin = twinOf(case.cases.single().adapter, element) as V
        branch(case.positions) { body(twin) }
    }

    override fun <S : M> In(
        type: SealedType<S>,
        body: @BlockDsl BlockScope<R>.(value: SealedReference<S>) -> T
    ) = notClosed {
        val value = SealedReferenceImpl<S>(local::emit, nullable = false, type)
        branch(type.positions) { body(value) }
    }

    override fun In(
        first: CollectionReference<SealedReference<M>>,
        vararg rest: CollectionReference<SealedReference<M>>,
        body: @BlockDsl BlockScope<R>.() -> T
    ) = notClosed { branchIn(listOf(first, *rest), body) }

    private val SealedType<*>.positions: List<Int>
        get() = cases.map { it.index.toInt() }

    private companion object {

        val sealedType = ValueType.nullable(ValueType.OfSealed)
    }
}
