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
package remex.compiler.ir

import org.jetbrains.kotlin.descriptors.ClassKind
import org.jetbrains.kotlin.descriptors.Modality
import org.jetbrains.kotlin.ir.IrBuiltIns
import org.jetbrains.kotlin.ir.declarations.IrClass
import org.jetbrains.kotlin.ir.types.IrTypeSystemContextImpl
import org.jetbrains.kotlin.ir.types.classOrNull
import org.jetbrains.kotlin.ir.types.typeWith
import org.jetbrains.kotlin.ir.util.classIdOrFail
import org.jetbrains.kotlin.ir.util.companionObject
import org.jetbrains.kotlin.ir.util.defaultType
import org.jetbrains.kotlin.ir.util.hasAnnotation
import org.jetbrains.kotlin.ir.util.isSubtypeOf
import remex.compiler.Remex

/**
 * A sealed model: a sealed class or interface with the model annotation, which no fault has.
 */
internal val IrClass.isSealedModel: Boolean
    get() = modality == Modality.SEALED && hasAnnotation(ModelAnnotation)

/**
 * An object model adapts itself, since it has no companion. Any other model has a companion.
 */
internal val IrClass.adapterObject: IrClass?
    get() = if (kind == ClassKind.OBJECT) this else companionObject()

/**
 * Whether the class is comparable with itself, like a type argument of Kotlin's sorted.
 */
internal fun IrClass.isComparable(irBuiltIns: IrBuiltIns): Boolean {
    val comparable = irBuiltIns.comparableClass.typeWith(defaultType)
    return defaultType.isSubtypeOf(comparable, IrTypeSystemContextImpl(irBuiltIns))
}

/**
 * A model that programs can order: one comparable with itself, whose twin is a typed reference
 * to it. So it is not generic, and neither a case of a sealed hierarchy nor a fault.
 */
internal fun IrClass.isOrderedModel(irBuiltIns: IrBuiltIns): Boolean {
    val typed = typeParameters.isEmpty() && sealedRoot == this && hasAnnotation(ModelAnnotation)
    return typed && isComparable(irBuiltIns)
}

/**
 * The cases a class of a sealed hierarchy covers, each with its index: every concrete class
 * below a sealed class, a case only itself. Indexes number the cases of the whole hierarchy
 * depth-first with siblings by name, so the cases below a sealed class follow each other.
 */
internal fun IrClass.sealedCases(): List<Pair<Short, IrClass>> {
    val indexes = sealedRoot.flattened().withIndex().associate { [index, case] ->
        case to index.toShort()
    }

    return flattened().map { indexes.getValue(it) to it }
}

/**
 * The topmost sealed model above the class, or itself.
 */
internal val IrClass.sealedRoot: IrClass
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

/**
 * The topmost sealed hierarchy of objects above this one, through any of its sealed supertypes,
 * like the plugin's sealedObjectRoot. Itself when none holds it, or when several unrelated ones
 * do.
 */
internal fun IrClass.sealedObjectRoot(): IrClass {
    val roots = superTypes
        .mapNotNull { it.classOrNull?.owner }
        .filter { it.sealedObjects() != null }
        .map { it.sealedObjectRoot() }
        .distinct()

    return roots.singleOrNull() ?: this
}

/**
 * An object of a sealed hierarchy whose concrete cases are all objects, with how many positions
 * it stands for: one, or every object of its class for the companion of a sealed class.
 */
internal class IrSealedObject(val objectClass: IrClass, val size: Int)

/**
 * The objects of a sealed hierarchy whose concrete cases are all objects, depth-first, the
 * companion of a sealed class first, then its other cases by name, like the client reads them.
 * Null for any other class, or for a model.
 */
internal fun IrClass.sealedObjects(): List<IrSealedObject>? {
    val model = hasAnnotation(ModelAnnotation) || hasAnnotation(FaultAnnotation)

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

private val FaultAnnotation = Remex.Annotation.Fault.classId.asSingleFqName()

private val ModelAnnotation = Remex.Annotation.Model.classId.asSingleFqName()
