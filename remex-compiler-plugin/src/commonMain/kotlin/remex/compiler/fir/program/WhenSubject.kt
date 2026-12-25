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
package remex.compiler.fir.program

import org.jetbrains.kotlin.descriptors.ClassKind
import org.jetbrains.kotlin.descriptors.Modality.SEALED
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.declarations.DirectDeclarationsAccess
import org.jetbrains.kotlin.fir.expressions.FirAnonymousFunctionExpression
import org.jetbrains.kotlin.fir.expressions.FirExpression
import org.jetbrains.kotlin.fir.expressions.FirFunctionCall
import org.jetbrains.kotlin.fir.expressions.FirLiteralExpression
import org.jetbrains.kotlin.fir.expressions.FirQualifiedAccessExpression
import org.jetbrains.kotlin.fir.expressions.FirVarargArgumentsExpression
import org.jetbrains.kotlin.fir.expressions.arguments
import org.jetbrains.kotlin.fir.expressions.unwrapArgument
import org.jetbrains.kotlin.fir.references.toResolvedCallableSymbol
import org.jetbrains.kotlin.fir.resolve.fullyExpandedType
import org.jetbrains.kotlin.fir.resolve.providers.symbolProvider
import org.jetbrains.kotlin.fir.symbols.impl.FirEnumEntrySymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirFunctionSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirRegularClassSymbol
import org.jetbrains.kotlin.fir.types.ConeKotlinType
import org.jetbrains.kotlin.fir.types.FirTypeProjectionWithVariance
import org.jetbrains.kotlin.fir.types.classId
import org.jetbrains.kotlin.fir.types.coneType
import org.jetbrains.kotlin.fir.types.resolvedType
import org.jetbrains.kotlin.fir.types.type
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.SpecialNames
import org.jetbrains.kotlin.name.StandardClassIds
import remex.compiler.Remex
import remex.compiler.fir.SealedObject
import remex.compiler.fir.sealedInheritors
import remex.compiler.fir.sealedObjects

/**
 * The values of the subject of a When, each by its name, when they are all known: the entries of
 * an enum, the cases of a sealed model, the objects of a sealed hierarchy or the two of a Boolean.
 */
internal sealed class WhenSubject(val nullable: Boolean) {

    /**
     * The names of the values, each at its position.
     */
    abstract val names: List<String>

    /**
     * The positions of the values that a branch on values takes, or null when its source does not
     * tell them, like for an entry kept in a Kotlin variable.
     */
    abstract fun taken(branch: FirFunctionCall, function: FirFunctionSymbol<*>): List<Int>?

    ///////////////////////////////////////////////////////////////////////////
    // Kinds
    ///////////////////////////////////////////////////////////////////////////

    private class Entries(override val names: List<String>, nullable: Boolean) :
        WhenSubject(nullable) {

        // A reference may hold any entry, so only the entries written as Kotlin values count.
        override fun taken(branch: FirFunctionCall, function: FirFunctionSymbol<*>): List<Int>? {
            if (function.callableId.classId == Flow.referenceWhenScope) {
                return emptyList()
            }

            return branch.values().map { value ->
                val access = value as? FirQualifiedAccessExpression
                val entry = access?.calleeReference?.toResolvedCallableSymbol()

                names.indexOf((entry as? FirEnumEntrySymbol)?.name?.asString())
                    .takeIf { it >= 0 }
                    ?: return null
            }
        }
    }

    private class Cases(
        private val cases: List<ClassId>,
        nullable: Boolean,
        private val session: FirSession
    ) : WhenSubject(nullable) {

        override val names: List<String>
            get() = cases.map { it.shortClassName.asString() }

        // Is names its case and In its sealed class as their first type argument.
        override fun taken(branch: FirFunctionCall, function: FirFunctionSymbol<*>): List<Int>? {
            val argument = branch.typeArguments.firstOrNull() as? FirTypeProjectionWithVariance
            val type = argument?.typeRef?.coneType?.fullyExpandedType(session)?.classId

            return type?.cases(session)?.map { case ->
                cases.indexOf(case).takeIf { it >= 0 } ?: return null
            }
        }
    }

    private class Objects(private val objects: List<SealedObject>, nullable: Boolean) :
        WhenSubject(nullable) {

        // A companion is named like its class, which it stands for.
        override val names: List<String>
            get() = objects.map { value ->
                val companion = value.classId.shortClassName ==
                        SpecialNames.DEFAULT_NAME_FOR_COMPANION_OBJECT

                val named = if (companion) value.classId.outerClassId else value.classId
                (named ?: value.classId).shortClassName.asString()
            }

        // Is takes every object that a companion stands for, and Equals the object alone.
        override fun taken(branch: FirFunctionCall, function: FirFunctionSymbol<*>): List<Int>? =
            branch.values().flatMap { value ->
                val type = value.resolvedType.classId

                val position = objects.indexOfFirst { it.classId == type }
                    .takeIf { it >= 0 }
                    ?: return null

                val stands = function.name == Remex.Client.Dsl.Flow.isBranch
                position until position + if (stands) objects[position].size else 1
            }
    }

    private object Booleans : WhenSubject(nullable = false) {

        override val names = listOf("true", "false")

        // A reference may hold either value, so only the Kotlin values count.
        override fun taken(branch: FirFunctionCall, function: FirFunctionSymbol<*>): List<Int>? {
            if (function.callableId.classId == Flow.referenceWhenScope) {
                return emptyList()
            }

            return branch.values().map { value ->
                when ((value as? FirLiteralExpression)?.value) {
                    true -> 0
                    false -> 1
                    else -> return null
                }
            }
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    companion object {

        private val Flow = Remex.Client.Dsl.Flow

        /**
         * The subject of the When whose branches the scope writes, or null when its values are not
         * all known, like those of an Int.
         */
        fun of(scope: ConeKotlinType, session: FirSession): WhenSubject? {
            val type = scope.fullyExpandedType(session)
            val arguments = type.typeArguments.map { it.type?.fullyExpandedType(session) }

            // The type of the subject follows the one that Return gives back.
            val subject = arguments.getOrNull(1)?.classId

            return when (val classId = type.classId) {
                Flow.enumWhenScope, Flow.nullableEnumWhenScope -> {
                    val nullable = classId == Flow.nullableEnumWhenScope
                    subject?.entries(session)?.let { Entries(it, nullable) }
                }

                Flow.sealedWhenScope, Flow.nullableSealedWhenScope -> {
                    val cases = subject?.cases(session) ?: return null
                    Cases(cases, classId == Flow.nullableSealedWhenScope, session)
                }

                Flow.sealedObjectWhenScope, Flow.nullableSealedObjectWhenScope -> {
                    val objects = subject?.let(session::sealedObjects) ?: return null
                    Objects(objects, classId == Flow.nullableSealedObjectWhenScope)
                }

                // The Kotlin type of the subject follows the type of its reference: a Boolean,
                // or an enum that a composite maps.
                Flow.subjectWhenScope, Flow.rangeWhenScope -> {
                    val kotlin = arguments.getOrNull(2)?.classId

                    if (kotlin == StandardClassIds.Boolean) {
                        Booleans
                    } else {
                        kotlin?.entries(session)?.let { Entries(it, nullable = false) }
                    }
                }

                else -> null
            }
        }

        // The names of the entries of an enum, in order, null for any other class.
        @OptIn(DirectDeclarationsAccess::class)
        private fun ClassId.entries(session: FirSession): List<String>? {
            val symbol = session.symbolProvider.getClassLikeSymbolByClassId(this)
                as? FirRegularClassSymbol

            if (symbol?.classKind != ClassKind.ENUM_CLASS) {
                return null
            }

            return symbol.declarationSymbols
                .filterIsInstance<FirEnumEntrySymbol>()
                .map { it.name.asString() }
        }
    }
}

///////////////////////////////////////////////////////////////////////////
// Utilities
///////////////////////////////////////////////////////////////////////////

// The values that a branch takes, those of a vararg among them, without its body.
private fun FirFunctionCall.values(): List<FirExpression> = arguments
    .map { it.unwrapArgument() }
    .flatMap { (it as? FirVarargArgumentsExpression)?.arguments ?: listOf(it) }
    .map { it.unwrapArgument() }
    .filter { it !is FirAnonymousFunctionExpression }

// The cases below the class, or itself when it is one, by name at each level like their indexes.
private fun ClassId.cases(session: FirSession): List<ClassId> {
    val symbol = session.symbolProvider.getClassLikeSymbolByClassId(this) as? FirRegularClassSymbol
        ?: return emptyList()

    if (symbol.rawStatus.modality != SEALED) {
        return listOf(this)
    }

    return symbol.sealedInheritors(session)
        .sortedBy { it.asString() }
        .flatMap { it.cases(session) }
}
