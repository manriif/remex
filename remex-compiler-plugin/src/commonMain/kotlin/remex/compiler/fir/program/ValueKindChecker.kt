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

import org.jetbrains.kotlin.diagnostics.DiagnosticReporter
import org.jetbrains.kotlin.diagnostics.reportOn
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.analysis.checkers.context.CheckerContext
import org.jetbrains.kotlin.fir.analysis.checkers.expression.FirFunctionCallChecker
import org.jetbrains.kotlin.fir.expressions.FirFunctionCall
import org.jetbrains.kotlin.fir.expressions.arguments
import org.jetbrains.kotlin.fir.expressions.resolvedArgumentMapping
import org.jetbrains.kotlin.fir.references.toResolvedCallableSymbol
import org.jetbrains.kotlin.fir.resolve.fullyExpandedType
import org.jetbrains.kotlin.fir.symbols.impl.FirPropertySymbol
import org.jetbrains.kotlin.fir.types.ConeIntersectionType
import org.jetbrains.kotlin.fir.types.ConeKotlinType
import org.jetbrains.kotlin.fir.types.ConeStarProjection
import org.jetbrains.kotlin.fir.types.ConeTypeParameterType
import org.jetbrains.kotlin.fir.types.FirTypeProjectionWithVariance
import org.jetbrains.kotlin.fir.types.ProjectionKind
import org.jetbrains.kotlin.fir.types.classId
import org.jetbrains.kotlin.fir.types.coneType
import org.jetbrains.kotlin.fir.types.contains
import org.jetbrains.kotlin.fir.types.lowerBoundIfFlexible
import org.jetbrains.kotlin.fir.types.resolvedType
import org.jetbrains.kotlin.fir.types.type
import org.jetbrains.kotlin.util.OperatorNameConventions.PROVIDE_DELEGATE
import remex.compiler.Remex
import remex.compiler.fir.RemexErrors

/**
 * Kotlin lets the type of a DSL call widen to what its values share, like an Int and a String
 * compared as builtins. Their leaves differ, so a program cannot hold them as one value. Likewise
 * Null alone has no shape, which the type of its place gives it where the adapters of that type
 * build a value of it. A variable holds Null like Kotlin's null, unless it is a var of a wider type
 * that no adapter builds, whose later values need a shape now.
 *
 * Where values that no place can share meet, like the elements of a list, Kotlin infers a type
 * that none of them is, which is reported on the call that joins them. Twins of different cases
 * get the type that every twin of a case implements, while the program holds a value of their
 * sealed class there. Values to come of different types get a projected type, while each task
 * returns its value as its own type lays it out, so each would be read like the first one.
 */
internal object ValueKindChecker : FirFunctionCallChecker(Common) {

    private const val REMEX_PACKAGE = "remex."

    // The types whose adapter builds a value of them, every leaf null. A job and a mutex never
    // cross, so they have no adapter, and a shape of their own builds them.
    private val Adapted = setOf(
        Remex.Reference.sealed,
        Remex.Reference.composite,
        Remex.Reference.resource,
        Remex.Reference.handle,
        Remex.Client.Dsl.Reference.job,
        Remex.Client.Dsl.Reference.mutex
    )

    // The types holding values, built when the adapters of what they hold build those.
    private val Holders = setOf(
        Remex.Reference.optional,
        Remex.Reference.collection,
        Remex.Reference.list,
        Remex.Reference.set,
        Remex.Reference.array,
        Remex.Reference.map,
        Remex.Reference.flow,
        Remex.Reference.pair,
        Remex.Reference.triple,
        Remex.Client.Dsl.Reference.deferred,
        Remex.Client.Dsl.Reference.mutableCollection,
        Remex.Client.Dsl.Reference.mutableList,
        Remex.Client.Dsl.Reference.mutableSet,
        Remex.Client.Dsl.Reference.mutableMap
    )

    // What values of several kinds share, which no value is on its own.
    private val SharedKinds = setOf(
        Remex.Reference.reference,
        Remex.Reference.builtin,
        Remex.Reference.comparable,
        Remex.Reference.typed,
        Remex.Reference.number,
        Remex.Reference.collection
    )

    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(expression: FirFunctionCall) {
        val session = context.session
        val function = expression.calleeReference.toResolvedCallableSymbol() ?: return
        val dsl = function.callableId?.packageName?.asString()?.startsWith(REMEX_PACKAGE)

        if (dsl != true || !function.resolvedStatus.effectiveVisibility.publicApi) {
            return
        }

        if (!context.insideBlock()) {
            return
        }

        val types = expression.typeArguments.mapNotNull { argument ->
            (argument as? FirTypeProjectionWithVariance)?.typeRef?.coneType
        }

        val nulls = (listOfNotNull(expression.explicitReceiver) + expression.arguments)
            .filter { it.resolvedType.isNull(session) }

        val delegate = function.callableId?.callableName == PROVIDE_DELEGATE

        val shapeless = if (delegate) {
            val onNull = expression.explicitReceiver?.resolvedType?.isNull(session) == true
            val shaped = types.any { it.isNull(session) || it.takesNull(session) }

            onNull && !shaped && context.delegatesVar()
        } else {
            types.any { it.isNull(session) } && !expression.shapedByParameter()
        }

        when {
            shapeless -> {
                val source = nulls.firstOrNull()?.source ?: expression.calleeReference.source
                reporter.reportOn(source, RemexErrors.SHAPELESS_NULL)
            }

            types.any { it.sharesKinds(session) } -> {
                val source = expression.calleeReference.source
                reporter.reportOn(source, RemexErrors.INCOMPATIBLE_VALUES)
            }

            else -> checkJoined(expression, types, delegate)
        }
    }

    // The call that joins the values is reported. The delegate of a variable that holds its
    // result is not, unless the type that the variable declares joins them itself.
    context(context: CheckerContext, reporter: DiagnosticReporter)
    private fun checkJoined(
        expression: FirFunctionCall,
        types: List<ConeKotlinType>,
        delegate: Boolean
    ) {
        val session = context.session
        val held = expression.explicitReceiver?.resolvedType?.takeIf { delegate }
        val source = expression.calleeReference.source
        val sealed = types.firstNotNullOfOrNull { it.joinedCases(session) }

        when {
            sealed != null && held?.joinedCases(session) == null -> {
                reporter.reportOn(source, RemexErrors.INCOMPATIBLE_CASES, sealed)
            }

            types.any { it.joinsDeferreds(session) } && held?.joinsDeferreds(session) != true -> {
                reporter.reportOn(source, RemexErrors.INCOMPATIBLE_DEFERREDS)
            }
        }
    }

    // The property whose delegate is checked is a var.
    private fun CheckerContext.delegatesVar(): Boolean =
        (containingDeclarations.lastOrNull() as? FirPropertySymbol)?.isVar == true

    // A call passed to a parameter of a known type, like a field of a model, takes its shape.
    context(context: CheckerContext)
    private fun FirFunctionCall.shapedByParameter(): Boolean {
        val call = this
        val parents = context.containingElements.filterIsInstance<FirFunctionCall>()

        val parameter = parents.firstNotNullOfOrNull { parent ->
            parent.resolvedArgumentMapping?.entries?.firstOrNull { it.key == call }?.value
        } ?: return false

        return !parameter.returnTypeRef.coneType.contains { it is ConeTypeParameterType }
    }

    // The type of Null itself, which only gives a nullable field no shape of its own.
    private fun ConeKotlinType.isNull(session: FirSession): Boolean =
        isA(Remex.Client.NullLiterals.classId, session)

    // Whether Null in a place of the type takes the null leaves of what the optional holds, like
    // the compiler lays it out: an optional of a value that the adapters of its types build. The
    // optional of an optional is a defaulted field, which Null leaves out.
    private fun ConeKotlinType.takesNull(session: FirSession): Boolean {
        val type = fullyExpandedType(session).lowerBoundIfFlexible()
        val held = type.typeArguments.singleOrNull()?.type ?: return false

        return type.classId == Remex.Reference.optional &&
                held.classId != Remex.Reference.optional && held.builds(session)
    }

    // Whether the adapters of the types build a value of the type: a builtin, a model, a sealed
    // value, a composite, a resource, a handle, a job or a mutex, and what holds them. A case
    // reads its fields from its sealed value, and a value of a type parameter has no adapter.
    private fun ConeKotlinType.builds(session: FirSession): Boolean {
        val type = fullyExpandedType(session).lowerBoundIfFlexible()
        val classId = type.classId ?: return false
        val arguments = type.typeArguments.map { it.type ?: return false }

        return when {
            classId in Remex.Reference.builtins || classId in Adapted -> true
            classId in Holders -> arguments.all { it.builds(session) }
            isA(Remex.Adapter.Sealed.twin, session) -> false

            // A twin of a generic model has the Kotlin type of each argument, then its twin. No
            // adapter is built for an array among them, as the compiler lays them out.
            isA(Remex.Adapter.Twin.classId, session) -> arguments.filterIndexed { index, _ ->
                index % 2 == 1
            }.all { argument ->
                val array = argument.contains { it.classId == Remex.Reference.array }
                argument.builds(session) && !array
            }

            else -> false
        }
    }

    // An optional shares kinds when what it holds does.
    private fun ConeKotlinType.sharesKinds(session: FirSession): Boolean {
        val type = fullyExpandedType(session).lowerBoundIfFlexible()

        if (type is ConeIntersectionType) {
            return type.intersectedTypes.any { it.isReference(session) }
        }

        if (type.classId == Remex.Reference.optional) {
            val held = type.typeArguments.singleOrNull()
            return held is ConeStarProjection || held?.type?.sharesKinds(session) == true
        }

        return type.classId in SharedKinds
    }

    // The sealed class whose cases the type joins, at any depth: the type is then the interface
    // of the twins of cases itself, which Kotlin infers for twins of different cases.
    private fun ConeKotlinType.joinedCases(session: FirSession): String? {
        val type = fullyExpandedType(session).lowerBoundIfFlexible()
        val arguments = type.typeArguments

        if (type.classId == Remex.Adapter.Sealed.twin) {
            return arguments.lastOrNull()?.type?.classId?.relativeClassName?.asString()
        }

        return arguments.firstNotNullOfOrNull { it.type?.joinedCases(session) }
    }

    // Whether the type holds a value to come of a projected type, at any depth.
    private fun ConeKotlinType.joinsDeferreds(session: FirSession): Boolean {
        val type = fullyExpandedType(session).lowerBoundIfFlexible()
        val arguments = type.typeArguments
        val deferred = type.classId == Remex.Client.Dsl.Reference.deferred

        if (deferred && arguments.any { it.kind != ProjectionKind.INVARIANT }) {
            return true
        }

        return arguments.any { it.type?.joinsDeferreds(session) == true }
    }
}
