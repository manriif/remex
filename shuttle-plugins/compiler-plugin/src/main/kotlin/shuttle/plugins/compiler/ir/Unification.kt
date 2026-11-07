package shuttle.plugins.compiler.ir

import org.jetbrains.kotlin.name.StandardClassIds
import org.jetbrains.kotlin.ir.util.classId
import org.jetbrains.kotlin.ir.symbols.IrClassifierSymbol
import org.jetbrains.kotlin.ir.symbols.IrTypeParameterSymbol
import org.jetbrains.kotlin.ir.types.IrSimpleType
import org.jetbrains.kotlin.ir.types.IrStarProjection
import org.jetbrains.kotlin.ir.types.IrType
import org.jetbrains.kotlin.ir.types.classOrNull
import org.jetbrains.kotlin.ir.types.isMarkedNullable
import org.jetbrains.kotlin.ir.types.makeNotNull
import org.jetbrains.kotlin.ir.types.typeOrNull
import org.jetbrains.kotlin.ir.util.substitute

// Matches an actual type against a declared type, binding the type parameters of the declared type.
// The actual type may be a subtype of the declared one.
internal fun unify(
    pattern: IrType,
    actual: IrType,
    substitution: MutableMap<IrTypeParameterSymbol, IrType>
): Boolean {
    if (pattern !is IrSimpleType || actual !is IrSimpleType) {
        return false
    }

    val parameter = pattern.classifier as? IrTypeParameterSymbol

    if (parameter != null) {
        if (pattern.isMarkedNullable() && !actual.isMarkedNullable()) {
            return false
        }

        val type = if (pattern.isMarkedNullable()) actual.makeNotNull() else actual

        return substitution.getOrPut(parameter) { type } == type
    }

    if (pattern.isMarkedNullable() != actual.isMarkedNullable()) {
        return false
    }

    // Every non-null type is an Any.
    if (pattern.classOrNull?.owner?.classId == StandardClassIds.Any) {
        return true
    }

    val supertype = actual.supertype(pattern.classifier) ?: return false

    return pattern.arguments.zip(supertype.arguments).all { (expected, argument) ->
        val type = argument.typeOrNull ?: return false
        expected is IrStarProjection || unify(expected.typeOrNull!!, type, substitution)
    }
}

// Supertypes are substituted with the arguments of this type.
// For example TransferAdapter<M, T> gives ImportAdapter<M, T>.
private fun IrSimpleType.supertype(classifier: IrClassifierSymbol): IrSimpleType? {
    if (this.classifier == classifier) {
        return this
    }

    val owner = classOrNull?.owner ?: return null

    val substitution = owner.typeParameters.zip(arguments).mapNotNull { (parameter, argument) ->
        argument.typeOrNull?.let { parameter.symbol to it }
    }.toMap()

    return owner.superTypes.firstNotNullOfOrNull { supertype ->
        (supertype.substitute(substitution) as? IrSimpleType)?.supertype(classifier)
    }
}
