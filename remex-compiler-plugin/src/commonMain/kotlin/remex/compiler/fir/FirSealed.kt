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
package remex.compiler.fir

import org.jetbrains.kotlin.descriptors.ClassKind.OBJECT
import org.jetbrains.kotlin.descriptors.Modality.SEALED
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.declarations.getSealedClassInheritors
import org.jetbrains.kotlin.fir.declarations.primaryConstructorIfAny
import org.jetbrains.kotlin.fir.extensions.predicateBasedProvider
import org.jetbrains.kotlin.fir.resolve.providers.symbolProvider
import org.jetbrains.kotlin.fir.symbols.SymbolInternals
import org.jetbrains.kotlin.fir.symbols.impl.FirClassSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirRegularClassSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirValueParameterSymbol
import org.jetbrains.kotlin.fir.types.FirResolvedTypeRef
import org.jetbrains.kotlin.fir.types.FirTypeRef
import org.jetbrains.kotlin.fir.types.FirUserTypeRef
import org.jetbrains.kotlin.fir.types.classId
import org.jetbrains.kotlin.name.ClassId
import remex.compiler.fir.adapter.FaultTwin
import remex.compiler.fir.adapter.Twin

/**
 * A sealed model: a sealed class or interface with a model annotation, which is not a fault.
 * Its values travel as one leaf of their case. The status is read raw, like isAbstractModel.
 */
internal fun FirClassSymbol<*>.isSealedModel(session: FirSession): Boolean =
    this is FirRegularClassSymbol && rawStatus.modality == SEALED && isModel(session) &&
            !session.predicateBasedProvider.matches(FaultTwin.predicate, this)

/**
 * A case of a sealed model: a model below a sealed model, which is not sealed itself.
 * Its supertypes are read as declared, resolved through the enclosing classes and the imports
 * of its file, so the declaration phases never resolve another declaration.
 */
@OptIn(SymbolInternals::class)
internal fun FirClassSymbol<*>.isSealedCase(session: FirSession): Boolean {
    if (this !is FirRegularClassSymbol || rawStatus.modality == SEALED || !isModel(session)) {
        return false
    }

    return fir.superTypeRefs.any { typeRef ->
        val supertype = typeRef.declaredClassId(this) ?: return@any false
        val symbol = session.symbolProvider.getClassLikeSymbolByClassId(supertype)

        (symbol as? FirClassSymbol<*>)?.isSealedModel(session) == true
    }
}

/**
 * The classes directly below a sealed class. Empty for any other class.
 * Its inheritors are only known once resolved, so checkers read them, never declarations.
 */
@OptIn(SymbolInternals::class)
internal fun FirClassSymbol<*>.sealedInheritors(session: FirSession): List<ClassId> =
    if (this is FirRegularClassSymbol && rawStatus.modality == SEALED) {
        fir.getSealedClassInheritors(session)
    } else {
        emptyList()
    }

/**
 * The fields a value of the class may hold: those of its primary constructor, or those of every
 * class below it when sealed.
 */
internal fun FirClassSymbol<*>.heldFields(session: FirSession): List<FirValueParameterSymbol> {
    val inheritors = sealedInheritors(session)

    if (inheritors.isEmpty()) {
        return primaryConstructorIfAny(session)?.valueParameterSymbols.orEmpty()
    }

    return inheritors.flatMap { it.heldFields(session) }
}

internal fun ClassId.heldFields(session: FirSession): List<FirValueParameterSymbol> {
    val symbol = session.symbolProvider.getClassLikeSymbolByClassId(this) as? FirClassSymbol<*>
    return symbol?.heldFields(session).orEmpty()
}

/**
 * An object of a sealed hierarchy whose concrete cases are all objects, with how many positions
 * it stands for: one, or every object of its class for the companion of a sealed class.
 */
internal class SealedObject(val classId: ClassId, val size: Int)

/**
 * The objects of a sealed hierarchy whose concrete cases are all objects, depth-first, the
 * companion of a sealed class first, then its other cases by name, so the objects below a class
 * follow each other. Null for any other class, or for a model. Read once inheritors are
 * resolved, like those of a library.
 */
internal fun FirSession.sealedObjects(classId: ClassId): List<SealedObject>? {
    val symbol = symbolProvider.getClassLikeSymbolByClassId(classId) as? FirRegularClassSymbol
        ?: return null

    if (symbol.rawStatus.modality != SEALED || symbol.isModel(this)) {
        return null
    }

    return symbol.objectsBelow(this)?.takeIf { it.isNotEmpty() }
}

private fun FirRegularClassSymbol.objectsBelow(session: FirSession): List<SealedObject>? {
    val inheritors = sealedInheritors(session)
        .map { session.symbolProvider.getClassLikeSymbolByClassId(it) as? FirRegularClassSymbol }
        .map { it ?: return null }
        .sortedWith(compareBy({ !it.rawStatus.isCompanion }, { it.classId.asString() }))

    val objects = inheritors.map { inheritor ->
        when {
            inheritor.classKind == OBJECT -> listOf(SealedObject(inheritor.classId, 1))
            inheritor.rawStatus.modality == SEALED -> inheritor.objectsBelow(session) ?: return null
            else -> return null
        }
    }.flatten()

    // The companion of this class stands for all of them.
    return objects.map { sealedObject ->
        val inheritor = inheritors.firstOrNull { it.classId == sealedObject.classId }

        val companion = inheritor?.rawStatus?.isCompanion == true &&
                sealedObject.classId.outerClassId == classId

        if (companion) SealedObject(sealedObject.classId, objects.size) else sealedObject
    }
}

/**
 * The topmost sealed hierarchy of objects above this one, through any of its sealed supertypes,
 * whose objects its own cross as. Itself when none holds it, or when several unrelated ones do,
 * like an interface two hierarchies share.
 */
internal fun FirSession.sealedObjectRoot(classId: ClassId): ClassId {
    val symbol = symbolProvider.getClassLikeSymbolByClassId(classId) as? FirClassSymbol<*>
        ?: return classId

    val roots = symbol.resolvedSuperTypes
        .mapNotNull { it.classId }
        .filter { sealedObjects(it) != null }
        .map(::sealedObjectRoot)
        .distinct()

    return roots.singleOrNull() ?: classId
}

/**
 * An object model, which adapts itself, since an object has no companion.
 */
internal val FirClassSymbol<*>.isObjectModel: Boolean
    get() = this is FirRegularClassSymbol && classKind == OBJECT

private fun FirClassSymbol<*>.isModel(session: FirSession): Boolean =
    Twin.All.any { session.predicateBasedProvider.matches(it.predicate, this) }

// The class a declared supertype names: a class enclosing the declaration or nested in one,
// or a class its file imports.
private fun FirTypeRef.declaredClassId(declaration: FirRegularClassSymbol): ClassId? {
    if (this is FirResolvedTypeRef) {
        return coneType.classId
    }

    val names = (this as? FirUserTypeRef)?.qualifier?.map { it.name } ?: return null
    val first = names.first()
    val provider = declaration.moduleData.session.symbolProvider

    val enclosing = generateSequence(declaration.classId.outerClassId) { it.outerClassId }
        .flatMap { outer ->
            val itself = outer.takeIf { it.shortClassName == first }
            sequenceOf(itself, outer.createNestedClassId(first))
        }
        .filterNotNull()
        .firstOrNull { provider.getClassLikeSymbolByClassId(it) != null }

    if (enclosing != null) {
        return names.drop(1).fold(enclosing) { classId, name ->
            classId.createNestedClassId(name)
        }
    }

    val file = declaration.declaringFile() ?: return null
    return names.resolveIn(file)
}
