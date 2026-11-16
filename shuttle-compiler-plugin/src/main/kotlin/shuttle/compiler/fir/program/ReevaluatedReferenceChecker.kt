package shuttle.compiler.fir.program

import org.jetbrains.kotlin.KtFakeSourceElementKind
import org.jetbrains.kotlin.diagnostics.DiagnosticReporter
import org.jetbrains.kotlin.diagnostics.reportOn
import org.jetbrains.kotlin.fir.FirElement
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.analysis.checkers.context.CheckerContext
import org.jetbrains.kotlin.fir.analysis.checkers.declaration.FirPropertyChecker
import org.jetbrains.kotlin.fir.declarations.FirProperty
import org.jetbrains.kotlin.fir.expressions.FirAnonymousFunctionExpression
import org.jetbrains.kotlin.fir.expressions.FirExpression
import org.jetbrains.kotlin.fir.expressions.FirFunctionCall
import org.jetbrains.kotlin.fir.expressions.FirPropertyAccessExpression
import org.jetbrains.kotlin.fir.references.toResolvedFunctionSymbol
import org.jetbrains.kotlin.fir.references.toResolvedPropertySymbol
import org.jetbrains.kotlin.fir.types.coneType
import org.jetbrains.kotlin.fir.types.resolvedType
import org.jetbrains.kotlin.fir.visitors.FirVisitorVoid
import shuttle.compiler.Shuttle
import shuttle.compiler.fir.ShuttleErrors

// A val set to a value with = reads it again at each use, while by reads it once. When what it
// reads changes, a program variable or a mutable collection, the val changes with it. A collection,
// a flow or a handle is created once and only read, so it never warns.
internal object ReevaluatedReferenceChecker : FirPropertyChecker(Common) {

    private val HeldTypes = listOf(
        Shuttle.Reference.collection,
        Shuttle.Reference.map,
        Shuttle.Reference.array,
        Shuttle.Reference.flow,
        Shuttle.Reference.flowCollector,
        Shuttle.Reference.resource,
        Shuttle.Reference.handle,
        Shuttle.Client.Dsl.Reference.job,
        Shuttle.Client.Dsl.Reference.mutex,
        Shuttle.Client.Dsl.Reference.throwable,
        Shuttle.Client.Dsl.Reference.stringBuilder
    )

    private val ChangingTypes = listOf(
        Shuttle.Client.Dsl.Reference.mutableCollection,
        Shuttle.Client.Dsl.Reference.mutableMap,
        Shuttle.Client.Dsl.Reference.mutableEntry,
        Shuttle.Client.Dsl.Reference.stringBuilder,
        Shuttle.Reference.array
    )

    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(declaration: FirProperty) {
        val session = context.session
        val initializer = declaration.initializer ?: return

        // Kotlin's own locals, like the one of index++, are none of the code, and val _ is never
        // read.
        if (declaration.source?.kind is KtFakeSourceElementKind || declaration.name.isSpecial) {
            return
        }

        if (!declaration.isLocal || declaration.delegate != null) {
            return
        }

        val type = declaration.returnTypeRef.coneType

        if (!type.isReference(session) || HeldTypes.any { type.isA(it, session) }) {
            return
        }

        if (!context.insideBlock()) {
            return
        }

        if (initializer.readsChangingValue(session)) {
            val name = declaration.name
            reporter.reportOn(declaration.source, ShuttleErrors.REEVALUATED_REFERENCE, name)
        }
    }

    // A value is computed again through properties, operators and infix functions. Any other
    // call, like a mutation or a service function, runs once where it is written and keeps its
    // result. A lambda in the value runs where it is passed, not where the val is read.
    private fun FirExpression.readsChangingValue(session: FirSession): Boolean {
        var changing = false

        accept(object : FirVisitorVoid() {

            override fun visitElement(element: FirElement) {
                if (changing || element is FirAnonymousFunctionExpression) {
                    return
                }

                if (element is FirExpression && element.changes(session)) {
                    changing = true
                    return
                }

                if (element is FirFunctionCall && !element.recomputed()) {
                    return
                }

                element.acceptChildren(this)
            }
        })

        return changing
    }

    private fun FirFunctionCall.recomputed(): Boolean {
        val status = calleeReference.toResolvedFunctionSymbol()?.resolvedStatus ?: return false
        return status.isOperator || status.isInfix
    }

    // A program variable, declared with var and by, or a mutable collection already held.
    private fun FirExpression.changes(session: FirSession): Boolean {
        val access = this as? FirPropertyAccessExpression ?: return false

        if (ChangingTypes.any { resolvedType.isA(it, session) }) {
            return true
        }

        val symbol = access.calleeReference.toResolvedPropertySymbol() ?: return false
        return symbol.isLocal && symbol.isVar && symbol.hasDelegate
    }
}
