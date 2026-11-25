package remex.client.compiler.reference

import remex.adapter.ExportAdapter
import remex.adapter.ImportAdapter
import remex.adapter.SealedCase
import remex.adapter.SealedCaseType
import remex.adapter.SealedTwin
import remex.adapter.SealedType
import remex.client.adapter.ReferenceImportAdapter
import remex.client.adapter.ReferenceImporterImpl
import remex.client.compiler.Label
import remex.client.compiler.block.Block
import remex.client.compiler.block.InstructionOperand.Companion.toOperand
import remex.client.compiler.block.Operand
import remex.client.compiler.literal.LiteralScopeImpl
import remex.client.compiler.reference.operand.ElementHandle
import remex.client.compiler.reference.operand.ElementImportSource
import remex.client.compiler.reference.operand.RequireNotNullOperand
import remex.client.compiler.reference.operand.SelectOperand
import remex.client.compiler.reference.operand.emitLeaf
import remex.client.dsl.literal.NullLiterals
import remex.client.field.FieldGetter
import remex.client.field.pulledFrom
import remex.client.toShortChecking
import remex.internal.instruction.CaseSealedInstruction
import remex.internal.instruction.CreateSealedInstruction
import remex.internal.instruction.Instruction
import remex.internal.instruction.IsNotNullComparisonOperationInstruction
import remex.internal.instruction.IsNullComparisonOperationInstruction
import remex.internal.instruction.NullLiteralInstruction
import remex.internal.instruction.SwitchSealedInstruction
import remex.internal.value.ValueType
import remex.reference.BooleanReference
import remex.reference.OptionalReference
import remex.reference.Reference
import remex.reference.SealedReference
import remex.reference.StringReference

// A sealed value as one leaf, a handle holding its case and the fields of that case, or null for
// a nullable one. Its type lists the cases it may hold.
internal class SealedReferenceImpl<M>(
    override val operand: Operand,
    val nullable: Boolean,
    val type: SealedType<*>
) : SealedReference<M>,
    ReferenceInternal<SealedReference<M>> {

    override val valueType: ValueType<*>
        get() = if (nullable) ValueType.nullable(ValueType.OfSealed) else ValueType.OfSealed

    override fun withOperand(operand: Operand): SealedReference<M> =
        SealedReferenceImpl(operand, nullable, type)

    // The other value takes the same place, so the value may hold the cases of either.
    fun merged(operand: Operand, other: SealedReferenceImpl<*>?): SealedReferenceImpl<M> {
        val cases = (type.cases + other?.type?.cases.orEmpty()).distinctBy { it.index }
        val nullable = nullable || other?.nullable == true

        return SealedReferenceImpl(operand, nullable, SealedCases(cases.sortedBy { it.index }))
    }

    override fun toString(): String = referenceToString()
}

// The cases a value may hold when it came from several places.
private class SealedCases(override val cases: List<SealedCase>) : SealedType<Nothing>

///////////////////////////////////////////////////////////////////////////
// Operations
///////////////////////////////////////////////////////////////////////////

// The value when its case is one of the type. Otherwise null like Kotlin's as?, or when strict a
// failure like as.
private fun SealedReference<*>.narrowed(type: SealedType<*>, strict: Boolean): Operand {
    val cases = type.cases
    val operand = sealedOperand

    // A type without cases matches no value, like a Kotlin class nothing extends.
    val first: Short = cases.firstOrNull()?.index ?: 1
    val last: Short = cases.lastOrNull()?.index ?: 0

    return Operand { block ->
        operand.emit(block)
        block.addInstruction(CaseSealedInstruction(first, last, strict))
    }
}

internal fun SealedReference<*>.isOf(type: SealedType<*>): BooleanReference {
    val narrowed = narrowed(type, strict = false)
    return BuiltinType.Boolean(narrowed.then(IsNotNullComparisonOperationInstruction))
}

internal fun <S> SealedReference<*>.asType(type: SealedType<S>): SealedReference<S> =
    SealedReferenceImpl(narrowed(type, strict = true), nullable = false, type)

internal fun <S> SealedReference<*>.asTypeOrNull(type: SealedType<S>): SealedReference<S?> =
    SealedReferenceImpl(narrowed(type, strict = false), nullable = true, type)

// The twin of the case, its fields read from the narrowed value, each read checking the case.
@Suppress("UNCHECKED_CAST")
internal fun <T> SealedReference<*>.asCase(case: SealedCaseType<*, T>): T {
    val narrowed = narrowed(case, strict = true)
    return twinOf(case.cases.single().adapter, ElementHandle(narrowed::emit)) as T
}

// Absent for another case, whose fields read null.
internal fun <T> SealedReference<*>.asCaseOrNull(case: SealedCaseType<*, T>): OptionalReference<T> {
    val narrowed = narrowed(case, strict = false)
    val presence = SelectOperand(narrowed, LiteralScopeImpl.Literal(true).impl.operand, Null)

    @Suppress("UNCHECKED_CAST")
    val twin = twinOf(case.cases.single().adapter, ElementHandle(narrowed::emit)) as T

    return OptionalReferenceImpl.presence(presence, twin)
}

internal fun SealedReference<*>.isNull(): BooleanReference =
    BuiltinType.Boolean(sealedOperand.then(IsNullComparisonOperationInstruction))

internal fun SealedReference<*>.isNotNull(): BooleanReference =
    BuiltinType.Boolean(sealedOperand.then(IsNotNullComparisonOperationInstruction))

// Like Kotlin's !!, a null value fails the program with a NullPointerException.
internal fun <M> SealedReference<M?>.orThrow(): SealedReference<M> {
    val value = sealed()
    return SealedReferenceImpl(RequireNotNullOperand(value.operand), nullable = false, value.type)
}

// Like the toString of a data class, the text of its case, or null.
internal fun SealedReferenceImpl<*>.text(): StringReference = BuiltinType.String(
    Operand { block ->
        val value = block.variables.createLocal("sealed", valueType, temporary = true)
        val absent = block.label("sealed_text_null")
        val end = block.label("sealed_text_end")

        operand.emit(block)
        value.store(block)

        switch(block, type.cases, ElementHandle(value::emit), absent) { _, twin ->
            textOf(twin).impl.operand.emit(block)
            block.jump(end)
        }

        absent.place()
        LiteralScopeImpl.Literal("null").impl.operand.emit(block)
        end.place()
    }
)

// Jumps by the case of the value the element pushes, then emits each case read as its twin.
// A null value, or a case without branch, jumps to the default.
internal fun switch(
    block: Block<*>,
    cases: List<SealedCase>,
    element: ElementHandle,
    default: Label,
    branch: (case: SealedCase, twin: Any?) -> Unit
) {
    val labels = cases.associate { it.index to block.label("sealed_case_${it.index}") }
    val first = labels.keys.minOrNull() ?: 0
    val last = labels.keys.maxOrNull() ?: -1

    element.emitElement(block)

    block.addInstruction {
        val targets = (first..last).map { (labels[it.toShort()] ?: default).index }
        SwitchSealedInstruction(first, targets, default.index)
    }

    cases.forEach { case ->
        labels.getValue(case.index).place()
        branch(case, twinOf(case.adapter, element))
    }
}

///////////////////////////////////////////////////////////////////////////
// Conversions
///////////////////////////////////////////////////////////////////////////

// A sealed value as one leaf. The twin of a case becomes a value of its case, Null stays null.
internal fun <M> SealedReference<M>.sealed(): SealedReferenceImpl<M> = when (this) {
    is SealedReferenceImpl<*> -> SealedReferenceImpl(operand, nullable, type)
    is NullLiterals -> SealedReferenceImpl(Null, nullable = true, SealedCases(emptyList()))
    is SealedTwin<*, *> -> SealedReferenceImpl(caseOperand(this), nullable = false, caseType())
    else -> error("${this::class.simpleName} is not a reference of the Remex client")
}

// A value of a type parameter of a function, as the one leaf the server holds without its type:
// a sealed value of the generic case holding the leaves of the value, the first one on top.
internal fun genericLeaf(leaves: List<Reference?>): Reference {
    val fields = leaves.size.toShortChecking { "Reached the maximum number of fields" }

    val operand = Operand { block ->
        leaves.asReversed().forEach { it.emitLeaf(block) }
        block.addInstruction(CreateSealedInstruction(GENERIC_CASE, fields))
    }

    return SealedReferenceImpl<Nothing>(operand, nullable = false, SealedCases(emptyList()))
}

// The single case of the sealed value holding a value of a type parameter.
internal const val GENERIC_CASE: Short = 0

// The operand of the one leaf of a sealed value.
internal val SealedReference<*>.sealedOperand: Operand
    get() = sealed().operand

// The fields of the case, the first one on top, then the value made of them.
private fun caseOperand(twin: SealedTwin<*, *>): Operand {
    val leaves = leavesOf(twin)
    val fields = leaves.size.toShortChecking { "Reached the maximum number of fields" }
    val case = twin.caseType().cases.single().index

    return Operand { block ->
        leaves.asReversed().forEach { it.operand.emit(block) }
        block.addInstruction(CreateSealedInstruction(case, fields))
    }
}

// The twin of a case read from a value of it, through the adapter of the case.
@Suppress("UNCHECKED_CAST")
internal fun twinOf(adapter: Any, element: ElementHandle): Any? = when (adapter) {
    is ExportAdapter<*, *> -> (adapter as ExportAdapter<Any?, *>).pulledFrom(element)

    is ReferenceImportAdapter<*, *> -> imported(element) { importer ->
        (adapter as ReferenceImportAdapter<Any?, *>).run { importer.create() }
    }

    is ImportAdapter<*, *> -> imported(element) { importer ->
        (adapter as ImportAdapter<Any?, *>).run { importer.create() }
    }

    else -> error("$adapter is not an adapter")
}

private fun imported(
    element: ElementHandle,
    create: (ReferenceImporterImpl<Any?, Any?>) -> Any?
): Any? = ReferenceImporterImpl(ElementImportSource<Any?>(element), FieldGetter.self<Any?>())
    .use(create)

private val Null: Operand = NullLiteralInstruction.toOperand()

// A null value of the sealed class, which a variable may start from.
internal fun <M : Any> sealedNull(type: SealedType<M>): SealedReference<M?> =
    SealedReferenceImpl(Null, nullable = true, type)

private fun Operand.then(instruction: Instruction): Operand = Operand { block ->
    emit(block)
    block.addInstruction(instruction)
}
