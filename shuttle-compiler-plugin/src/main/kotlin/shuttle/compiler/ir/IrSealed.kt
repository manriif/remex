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

// The topmost sealed hierarchy of objects above this one, through any of its sealed supertypes,
// like the plugin's sealedObjectRoot. Itself when none holds it, or when several unrelated ones
// do.
internal fun IrClass.sealedObjectRoot(): IrClass {
    val roots = superTypes
        .mapNotNull { it.classOrNull?.owner }
        .filter { it.sealedObjects() != null }
        .map { it.sealedObjectRoot() }
        .distinct()

    return roots.singleOrNull() ?: this
}

// An object of a sealed hierarchy whose concrete cases are all objects, with how many positions
// it stands for: one, or every object of its class for the companion of a sealed class.
internal class IrSealedObject(val objectClass: IrClass, val size: Int)

// The objects of a sealed hierarchy whose concrete cases are all objects, depth-first, the
// companion of a sealed class first, then its other cases by name, like the client reads them.
// Null for any other class, or for a model.
internal fun IrClass.sealedObjects(): List<IrSealedObject>? {
    val model = (ModelAnnotations + FaultAnnotation).any { hasAnnotation(it) }

    if (modality != Modality.SEALED || model) {
        return null
    }

    return objectsBelow()?.takeIf { it.isNotEmpty() }
}

private fun IrClass.objectsBelow(): List<IrSealedObject>? {
    val inheritors = sealedSubclasses.map { it.owner }
        .sortedWith(compareBy({ !it.isCompanion }, { it.classIdOrFail.asString() }))

    val objects = inheritors.map { inheritor ->
        when {
            inheritor.kind == ClassKind.OBJECT -> listOf(IrSealedObject(inheritor, 1))
            inheritor.modality == Modality.SEALED -> inheritor.objectsBelow() ?: return null
            else -> return null
        }
    }.flatten()

    // The companion of this class stands for all of them.
    return objects.map { sealedObject ->
        val owner = sealedObject.objectClass
        val companion = owner.isCompanion && owner.parent == this

        if (companion) IrSealedObject(owner, objects.size) else sealedObject
    }
}

private val FaultAnnotation = Shuttle.Annotation.Fault.classId.asSingleFqName()

private val ModelAnnotations = listOf(
    Shuttle.Annotation.FunctionInput.classId,
    Shuttle.Annotation.FunctionOutput.classId,
    Shuttle.Annotation.FunctionTransfer.classId,
    Shuttle.Annotation.ProgramInput.classId,
    Shuttle.Annotation.ProgramOutput.classId,
    Shuttle.Annotation.ProgramTransfer.classId
).map { it.asSingleFqName() }
