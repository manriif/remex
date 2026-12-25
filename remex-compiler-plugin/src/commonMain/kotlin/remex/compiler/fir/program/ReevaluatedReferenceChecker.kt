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
import org.jetbrains.kotlin.fir.types.constructClassLikeType
import org.jetbrains.kotlin.fir.types.resolvedType
import org.jetbrains.kotlin.fir.unwrapFakeOverrides
import org.jetbrains.kotlin.fir.visitors.FirVisitorVoid
import remex.compiler.Remex
import remex.compiler.fir.RemexErrors

/**
 * A val set to a value with = reads it again at each use, while by reads it once. When what it
 * reads changes, a program variable or a mutable collection, the val changes with it. A collection,
 * a flow or a handle is created once and only read, so it never warns.
 */
internal object ReevaluatedReferenceChecker : FirPropertyChecker(Common) {

    private val HeldTypes = listOf(
        Remex.Reference.collection,
        Remex.Reference.map,
        Remex.Reference.array,
        Remex.Reference.flow,
        Remex.Reference.flowCollector,
        Remex.Reference.resource,
        Remex.Reference.handle,
        Remex.Client.Dsl.Reference.job,
        Remex.Client.Dsl.Reference.mutex,
        Remex.Client.Dsl.Reference.throwable,
        Remex.Client.Dsl.Reference.stringBuilder
    )

    private val Reevaluated = Remex.Annotation.Reevaluated.classId
    private val BlockScopeType = Remex.Client.BlockScope.classId.constructClassLikeType()
    private val LiteralScopeType = Remex.Client.LiteralScope.classId.constructClassLikeType()

    private val ChangingTypes = listOf(
        Remex.Client.Dsl.Reference.mutableCollection,
        Remex.Client.Dsl.Reference.mutableMap,
        Remex.Client.Dsl.Reference.mutableEntry,
        Remex.Client.Dsl.Reference.stringBuilder,
        Remex.Reference.array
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
            reporter.reportOn(declaration.source, RemexErrors.REEVALUATED_REFERENCE, name)
        }
    }

    // A value is computed again through whatever only builds an expression: a property, an
    // operator or another operation of a reference, like ToString. A call that writes the program,
    // like a mutation or a service function, runs once where it is written and keeps its result.
    // A lambda in the value runs where it is passed, not where the val is read.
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

                if (element is FirFunctionCall) {
                    if (!element.recomputed(session) || element.runsOnce(session)) {
                        return
                    }
                }

                element.acceptChildren(this)
            }
        })

        return changing
    }

    // A function written with the DSL writes its statements where it is called, but what it gives
    // may still be an expression of what it was given, like First. The client API marks it then.
    // Optional and Let only build an expression too, though the expression scope declares them.
    private fun FirFunctionCall.recomputed(session: FirSession): Boolean {
        val symbol = declaration() ?: return false

        if (Reevaluated in symbol.resolvedAnnotationClassIds) {
            return true
        }

        val name = symbol.callableId.callableName
        val scoped = symbol.callableId.classId == Remex.Client.ExpressionScope.classId

        if (scoped && (name == Remex.Client.Lazy.optional || name == Remex.Client.Lazy.let)) {
            return true
        }

        return !writes(session)
    }

    // An And, an Or, an OrElse or a Let whose lazy side writes, like a call of a service
    // function, runs once where it is written, behind its test, and keeps its result like the
    // call.
    private fun FirFunctionCall.runsOnce(session: FirSession): Boolean {
        val symbol = declaration() ?: return false
        val name = symbol.callableId.callableName
        val owner = symbol.callableId.classId

        val lazy = when (owner) {
            Remex.Client.Lazy.booleanOperations -> {
                name == Remex.Client.Lazy.and || name == Remex.Client.Lazy.or
            }

            Remex.Client.Lazy.optionalOperations -> name == Remex.Client.Lazy.orElse
            Remex.Client.ExpressionScope.classId -> name == Remex.Client.Lazy.let
            else -> false
        }

        return lazy && argumentList.arguments.firstOrNull()?.writes(session) == true
    }

    // The function a call names, as declared rather than as inherited.
    private fun FirFunctionCall.declaration() =
        calleeReference.toResolvedFunctionSymbol()?.unwrapFakeOverrides()

    // Whether the expression writes the program somewhere, like a call of a service function.
    private fun FirExpression.writes(session: FirSession): Boolean {
        var writes = false

        accept(object : FirVisitorVoid() {

            override fun visitElement(element: FirElement) {
                if (writes) {
                    return
                }

                if (element is FirFunctionCall && element.writes(session)) {
                    writes = true
                    return
                }

                element.acceptChildren(this)
            }
        })

        return writes
    }

    // A member of a scope writes the program, like MutableListOf or the call of a program, and so
    // does a function taking a scope, like the one of a service. The literals and the operations
    // of references only build an expression, like the Kotlin code around them.
    private fun FirFunctionCall.writes(session: FirSession): Boolean {
        val symbol = declaration() ?: return false
        val owner = symbol.callableId.classId

        if (owner != null) {
            val scope = BlockScopeType.isA(owner, session) && !LiteralScopeType.isA(owner, session)
            val type = owner.constructClassLikeType()

            return scope || type.isA(Remex.Client.ExpressionScope.classId, session)
        }

        val scopes = listOfNotNull(symbol.resolvedReceiverType) +
            symbol.contextParameterSymbols.map { it.resolvedReturnType }

        return scopes.any { it.isA(Remex.Client.ExpressionScope.classId, session) }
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
