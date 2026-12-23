package remex.compiler.fir

import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.declarations.hasAnnotation
import org.jetbrains.kotlin.fir.declarations.primaryConstructorIfAny
import org.jetbrains.kotlin.fir.resolve.fullyExpandedType
import org.jetbrains.kotlin.fir.resolve.providers.symbolProvider
import org.jetbrains.kotlin.fir.resolve.substitution.substitutorByMap
import org.jetbrains.kotlin.fir.symbols.impl.FirClassSymbol
import org.jetbrains.kotlin.fir.types.ConeClassLikeType
import org.jetbrains.kotlin.fir.types.ConeKotlinType
import org.jetbrains.kotlin.fir.types.ConeTypeParameterType
import org.jetbrains.kotlin.fir.types.constructClassLikeType
import org.jetbrains.kotlin.fir.types.contains
import org.jetbrains.kotlin.fir.types.isMarkedNullable
import org.jetbrains.kotlin.fir.types.type
import org.jetbrains.kotlin.name.ClassId
import remex.compiler.KotlinTuples
import remex.compiler.fir.adapter.Twin

/**
 * A type a value holds, with the types holding it, outermost first: those it is a type argument
 * of, like List for the element of a list, and the models it is a field or a case of.
 */
internal class HeldType(
    val type: ConeClassLikeType,
    val holders: List<ClassId>,
    // Whether it is the type of a model field.
    val field: Boolean
) {

    val classId: ClassId
        get() = type.lookupTag.classId
}

/**
 * The type, then its type arguments, the fields of the models it reaches and the cases of the
 * sealed ones, at any depth. A model is entered once, so a recursive model ends. Anything else,
 * like a builtin, a composite or a marker, holds only its type arguments.
 */
internal fun ConeKotlinType.heldTypes(session: FirSession): List<HeldType> {
    val held = mutableListOf<HeldType>()
    val entered = mutableSetOf<ClassId>()

    fun visit(type: ConeKotlinType, holders: List<ClassId>, field: Boolean) {
        val classType = type.fullyExpandedType(session) as? ConeClassLikeType ?: return
        val classId = classType.lookupTag.classId
        val inner = holders + classId

        held += HeldType(classType, holders, field)

        classType.typeArguments.forEach { argument ->
            argument.type?.let { visit(it, inner, field = false) }
        }

        val symbol = session.symbolProvider.getClassLikeSymbolByClassId(classId)
            as? FirClassSymbol<*>

        if (symbol == null || !symbol.isAnnotatedModel(session) || !entered.add(classId)) {
            return
        }

        val cases = symbol.sealedInheritors(session)
        cases.forEach { visit(it.constructClassLikeType(), inner, field = false) }

        if (cases.isEmpty()) {
            symbol.primaryConstructorIfAny(session)?.valueParameterSymbols.orEmpty().forEach {
                visit(it.resolvedReturnType, inner, field = true)
            }
        }
    }

    visit(this, holders = emptyList(), field = false)
    return held
}

/**
 * Whether a value of the type holds a value of the model among its own leaves: through the
 * fields of nested models and the parts of pairs and triples, nullable or not, the type arguments
 * of a generic model filling its fields. A collection, a map, a flow or a sealed value is one
 * leaf, so a recursion through it ends.
 */
internal fun ConeKotlinType.flattens(model: ClassId, session: FirSession): Boolean {
    fun visit(type: ConeKotlinType, path: Set<ClassId>): Boolean {
        val classType = type.fullyExpandedType(session) as? ConeClassLikeType ?: return false
        val classId = classType.lookupTag.classId

        if (classId == model) {
            return true
        }

        if (classId in KotlinTuples) {
            return classType.typeArguments.mapNotNull { it.type }.any { visit(it, path) }
        }

        val symbol = session.symbolProvider.getClassLikeSymbolByClassId(classId)
            as? FirClassSymbol<*>

        // A model met again on its path recurses without the model, reported on its own.
        if (
            symbol == null ||
            !symbol.isAnnotatedModel(session) ||
            symbol.isSealedModel(session) ||
            classId in path
        ) {
            return false
        }

        val parameters = symbol.typeParameterSymbols
        val arguments = classType.typeArguments.map { it.type }

        val substitution = parameters.zip(arguments).mapNotNull { [parameter, argument] ->
            argument?.let { parameter to it }
        }.toMap()

        val substitutor = substitutorByMap(substitution, session)

        return symbol.primaryConstructorIfAny(session)?.valueParameterSymbols.orEmpty().any {
            visit(substitutor.substituteOrSelf(it.resolvedReturnType), path + classId)
        }
    }

    return visit(this, emptySet())
}

/**
 * Whether a value of the type holds the generic model with other type arguments than its own
 * type parameters as declared, like `Nest<List<T>>` or `Swapped<B, A>` in a field of the model,
 * through collections and other models too. Each level is then another model, which the adapter
 * of the model does not follow. The model held with its type parameters as they are, like
 * `Tree<T>`, is the same one, and one held with types that name none of them, like `Tree<Int>`,
 * is a model of its own.
 */
internal fun ConeKotlinType.reinstantiates(
    model: FirClassSymbol<*>,
    session: FirSession
): Boolean {
    val own = model.typeParameterSymbols

    fun same(arguments: List<ConeKotlinType>): Boolean =
        arguments.size == own.size && arguments.zip(own).all { [argument, parameter] ->
            argument is ConeTypeParameterType && !argument.isMarkedNullable &&
                    argument.lookupTag.name == parameter.name
        }

    fun visit(type: ConeKotlinType, path: Set<ClassId>): Boolean {
        val classType = type.fullyExpandedType(session) as? ConeClassLikeType ?: return false
        val classId = classType.lookupTag.classId
        val arguments = classType.typeArguments.mapNotNull { it.type }

        if (classId == model.classId) {
            val named = arguments.any { argument ->
                argument.contains { it is ConeTypeParameterType }
            }

            return named && !same(arguments)
        }

        if (arguments.any { visit(it, path) }) {
            return true
        }

        val symbol = session.symbolProvider.getClassLikeSymbolByClassId(classId)
            as? FirClassSymbol<*>

        // A model met again on its path is reported on its own.
        if (symbol == null || !symbol.isAnnotatedModel(session) || classId in path) {
            return false
        }

        val substitution = symbol.typeParameterSymbols.zip(classType.typeArguments)
            .mapNotNull { [parameter, argument] -> argument.type?.let { parameter to it } }
            .toMap()

        val substitutor = substitutorByMap(substitution, session)

        return symbol.primaryConstructorIfAny(session)?.valueParameterSymbols.orEmpty().any {
            visit(substitutor.substituteOrSelf(it.resolvedReturnType), path + classId)
        }
    }

    return visit(this, emptySet())
}

// Checkers read annotations resolved, those of a library model included.
private fun FirClassSymbol<*>.isAnnotatedModel(session: FirSession): Boolean =
    Twin.All.any { hasAnnotation(it.annotation, session) }
