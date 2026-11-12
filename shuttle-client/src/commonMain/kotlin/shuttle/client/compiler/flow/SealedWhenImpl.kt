package shuttle.client.compiler.flow

import shuttle.adapter.SealedCaseType
import shuttle.adapter.SealedType
import shuttle.client.compiler.Label
import shuttle.client.compiler.block.Block
import shuttle.client.compiler.reference.SealedReferenceImpl
import shuttle.client.compiler.reference.sealed
import shuttle.client.compiler.reference.twinOf
import shuttle.client.compiler.reference.operand.ElementHandle
import shuttle.client.dsl.BlockDsl
import shuttle.client.dsl.BlockScope
import shuttle.client.dsl.flow.SealedWhenScope
import shuttle.instruction.SwitchSealedInstruction
import shuttle.reference.SealedReference
import shuttle.value.ValueType

// Like Kotlin's when on a sealed value: one jump by its case, whatever the number of branches,
// to the first branch taking it. Null, and a case no branch takes, go to Else.
internal class SealedWhenImpl<R, M : Any, T>(
    block: Block<R>,
    value: SealedReference<M?>
) : SealedWhenScope<R, M, T>,
    ConditionalFlow<R, T>(block) {

    private val local = block.variables.createLocal("when", sealedType, temporary = true)
    private val element = ElementHandle(local::emit)
    private val targets = mutableMapOf<Short, Label>()

    init {
        val default = block.label("when_else")
        currentBranchLabel = default

        value.sealed().operand.emit(block)
        local.store(block)
        local.emit(block)

        // The branches are known once the scope ran, when the instruction is resolved.
        block.addInstruction {
            val first = targets.keys.minOrNull() ?: 0
            val last = targets.keys.maxOrNull() ?: -1
            val labels = (first..last).map { (targets[it.toShort()] ?: default).index }

            SwitchSealedInstruction(first, labels, default.index)
        }
    }

    @Suppress("UNCHECKED_CAST")
    override fun <C : M, V> Is(
        case: SealedCaseType<C, V>,
        body: @BlockDsl BlockScope<R>.(value: V) -> T
    ) = notClosed {
        val twin = twinOf(case.cases.single().adapter, element) as V
        branch(case) { body(twin) }
    }

    override fun <S : M> In(
        type: SealedType<S>,
        body: @BlockDsl BlockScope<R>.(value: SealedReference<S>) -> T
    ) = notClosed {
        val value = SealedReferenceImpl<S>(local::emit, nullable = false, type)
        branch(type) { body(value) }
    }

    // A case an earlier branch takes stays with it.
    private fun branch(type: SealedType<*>, body: BlockScope<R>.() -> T) {
        check(!isElseSet) { "A branch cannot follow the else branch" }

        val label = block.label("when_is")

        type.cases.filter { it.index !in targets }.forEach { targets[it.index] = label }
        label.place()
        applyBranchBody(body)
    }

    private companion object {

        val sealedType = ValueType.nullable(ValueType.OfSealed)
    }
}
