package shuttle.plugins.compiler.ir

import org.jetbrains.kotlin.ir.symbols.IrClassifierSymbol
import org.jetbrains.kotlin.ir.symbols.IrTypeParameterSymbol
import org.jetbrains.kotlin.ir.types.IrSimpleType
import org.jetbrains.kotlin.ir.types.IrStarProjection
import org.jetbrains.kotlin.ir.types.IrType
import org.jetbrains.kotlin.ir.types.classOrNull
import org.jetbrains.kotlin.ir.types.isMarkedNullable
import org.jetbrains.kotlin.ir.types.makeNotNull
import org.jetbrains.kotlin.ir.types.typeOrNull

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

    val supertype = actual.supertype(pattern.classifier) ?: return false

    return pattern.arguments.zip(supertype.arguments).all { (expected, argument) ->
        expected is IrStarProjection || unify(expected.typeOrNull!!, argument.typeOrNull ?: return false, substitution)
    }
}

// Supertypes are not substituted. Adapters and primitives only extend non-generic or fully typed supertypes.
private fun IrSimpleType.supertype(classifier: IrClassifierSymbol): IrSimpleType? {
    if (this.classifier == classifier) {
        return this
    }

    return classOrNull?.owner?.superTypes?.firstNotNullOfOrNull { (it as? IrSimpleType)?.supertype(classifier) }
}
