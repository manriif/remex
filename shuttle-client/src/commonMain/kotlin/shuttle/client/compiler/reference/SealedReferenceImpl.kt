package shuttle.client.compiler.reference

import shuttle.adapter.ExportAdapter
import shuttle.adapter.ImportAdapter
import shuttle.adapter.SealedCase
import shuttle.adapter.SealedCaseType
import shuttle.adapter.SealedTwin
import shuttle.adapter.SealedType
import shuttle.client.adapter.ReferenceImportAdapter
import shuttle.client.adapter.ReferenceImporterImpl
import shuttle.client.compiler.Label
import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.InstructionOperand.Companion.toOperand
import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.literal.LiteralScopeImpl
import shuttle.client.compiler.reference.operand.ElementHandle
import shuttle.client.compiler.reference.operand.ElementImportSource
import shuttle.client.compiler.reference.operand.RequireNotNullOperand
import shuttle.client.compiler.reference.operand.SelectOperand
import shuttle.client.compiler.reference.operand.emitLeaf
import shuttle.client.dsl.literal.NullLiterals
import shuttle.client.field.FieldGetter
import shuttle.client.field.pulledFrom
import shuttle.internal.instruction.CaseSealedInstruction
import shuttle.internal.instruction.CreateSealedInstruction
import shuttle.internal.instruction.Instruction
import shuttle.internal.instruction.IsNotNullComparisonOperationInstruction
import shuttle.internal.instruction.IsNullComparisonOperationInstruction
import shuttle.internal.instruction.NullLiteralInstruction
import shuttle.internal.instruction.SwitchSealedInstruction
import shuttle.internal.toShortChecking
import shuttle.internal.value.ValueType
import shuttle.reference.BooleanReference
import shuttle.reference.OptionalReference
import shuttle.reference.Reference
import shuttle.reference.SealedReference
import shuttle.reference.StringReference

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
    else -> error("${this::class.simpleName} is not a reference of the Shuttle client")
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
