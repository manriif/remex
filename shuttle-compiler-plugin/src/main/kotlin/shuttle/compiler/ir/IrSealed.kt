package shuttle.compiler.ir

import org.jetbrains.kotlin.descriptors.ClassKind
import org.jetbrains.kotlin.descriptors.Modality
import org.jetbrains.kotlin.ir.declarations.IrClass
import org.jetbrains.kotlin.ir.types.classOrNull
import org.jetbrains.kotlin.ir.util.classIdOrFail
import org.jetbrains.kotlin.ir.util.companionObject
import org.jetbrains.kotlin.ir.util.hasAnnotation
import shuttle.compiler.Shuttle

// A sealed model: a sealed class or interface with a model annotation, which is not a fault.
internal val IrClass.isSealedModel: Boolean
    get() = modality == Modality.SEALED && ModelAnnotations.any { hasAnnotation(it) } &&
            !hasAnnotation(Shuttle.Annotation.Fault.classId.asSingleFqName())

// An object model adapts itself, since it has no companion. Any other model has a companion.
internal val IrClass.adapterObject: IrClass?
    get() = if (kind == ClassKind.OBJECT) this else companionObject()

// The cases a class of a sealed hierarchy covers, each with its index: every concrete class
// below a sealed class, a case only itself. Indexes number the cases of the whole hierarchy
// depth-first with siblings by name, so the cases below a sealed class follow each other.
internal fun IrClass.sealedCases(): List<Pair<Short, IrClass>> {
    val indexes = sealedRoot.flattened().withIndex().associate { (index, case) ->
        case to index.toShort()
    }

    return flattened().map { indexes.getValue(it) to it }
}

// The topmost sealed model above the class, or itself.
private val IrClass.sealedRoot: IrClass
    get() {
        val parent = superTypes.firstNotNullOfOrNull { supertype ->
            supertype.classOrNull?.owner?.takeIf { it.isSealedModel }
        }

        return parent?.sealedRoot ?: this
    }

private fun IrClass.flattened(): List<IrClass> {
    if (!isSealedModel) {
        return listOf(this)
    }

    return sealedSubclasses.map { it.owner }
        .sortedBy { it.classIdOrFail.asString() }
        .flatMap { it.flattened() }
}

private val ModelAnnotations = listOf(
    Shuttle.Annotation.FunctionInput.classId,
    Shuttle.Annotation.FunctionOutput.classId,
    Shuttle.Annotation.FunctionTransfer.classId,
    Shuttle.Annotation.ProgramInput.classId,
    Shuttle.Annotation.ProgramOutput.classId,
    Shuttle.Annotation.ProgramTransfer.classId
).map { it.asSingleFqName() }
