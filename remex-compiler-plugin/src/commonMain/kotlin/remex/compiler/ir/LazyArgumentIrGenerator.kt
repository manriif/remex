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

import org.jetbrains.kotlin.backend.common.IrElementTransformerVoidWithContext
import org.jetbrains.kotlin.backend.common.extensions.IrPluginContext
import org.jetbrains.kotlin.ir.IrElement
import org.jetbrains.kotlin.ir.builders.irCall
import org.jetbrains.kotlin.ir.builders.irReturn
import org.jetbrains.kotlin.ir.declarations.IrDeclaration
import org.jetbrains.kotlin.ir.declarations.IrFile
import org.jetbrains.kotlin.ir.declarations.IrFunction
import org.jetbrains.kotlin.ir.declarations.IrModuleFragment
import org.jetbrains.kotlin.ir.declarations.IrParameterKind.Context
import org.jetbrains.kotlin.ir.declarations.IrParameterKind.DispatchReceiver
import org.jetbrains.kotlin.ir.declarations.IrParameterKind.ExtensionReceiver
import org.jetbrains.kotlin.ir.declarations.IrParameterKind.Regular
import org.jetbrains.kotlin.ir.declarations.IrSimpleFunction
import org.jetbrains.kotlin.ir.declarations.IrValueParameter
import org.jetbrains.kotlin.ir.expressions.IrBreakContinue
import org.jetbrains.kotlin.ir.expressions.IrCall
import org.jetbrains.kotlin.ir.expressions.IrExpression
import org.jetbrains.kotlin.ir.expressions.IrGetValue
import org.jetbrains.kotlin.ir.expressions.IrLoop
import org.jetbrains.kotlin.ir.expressions.IrReturn
import org.jetbrains.kotlin.ir.expressions.impl.IrGetValueImpl
import org.jetbrains.kotlin.ir.symbols.IrClassSymbol
import org.jetbrains.kotlin.ir.symbols.IrSimpleFunctionSymbol
import org.jetbrains.kotlin.ir.symbols.IrValueSymbol
import org.jetbrains.kotlin.ir.types.IrType
import org.jetbrains.kotlin.ir.types.classOrNull
import org.jetbrains.kotlin.ir.types.typeWith
import org.jetbrains.kotlin.ir.util.classId
import org.jetbrains.kotlin.ir.util.defaultType
import org.jetbrains.kotlin.ir.util.isSubtypeOfClass
import org.jetbrains.kotlin.ir.util.parentClassOrNull
import org.jetbrains.kotlin.ir.util.patchDeclarationParents
import org.jetbrains.kotlin.ir.visitors.IrElementTransformerVoid
import org.jetbrains.kotlin.ir.visitors.IrVisitorVoid
import org.jetbrains.kotlin.ir.visitors.acceptChildrenVoid
import org.jetbrains.kotlin.ir.visitors.transformChildrenVoid
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.Name
import remex.compiler.Remex

/**
 * Runs the arguments that Kotlin runs lazily where Kotlin runs them: the right side of `&&` and
 * `||`, the fallback of `?:`, the condition of a `while` or of an `else if`, and the guard of a
 * `when` branch. The program DSL takes each of them as a value, which Kotlin computes before the
 * call, so a function that the argument calls would run first, whatever the test. Each one moves
 * into a lambda, passed to the overload that runs it where the program tests it. The lambda takes a
 * BlockScope, which replaces the one the argument was written with.
 */
internal class LazyArgumentIrGenerator(private val pluginContext: IrPluginContext) {

    private val irBuiltIns = pluginContext.irBuiltIns

    fun generate(moduleFragment: IrModuleFragment) {
        moduleFragment.files.forEach(::generate)
    }

    private fun generate(file: IrFile) {
        val finder = pluginContext.finderForSource(file)
        val expression = finder.findClass(Remex.Client.ExpressionScope.classId) ?: return
        val scope = finder.findClass(Remex.Client.BlockScope.classId) ?: return
        val conditional = finder.findClass(Remex.Client.Lazy.conditionalIf) ?: return
        val doWhile = finder.findClass(Remex.Client.Lazy.doWhileScope) ?: return
        val guarded = finder.findClass(Remex.Client.Dsl.Flow.guardedWhenScope) ?: return
        val branch = finder.findClass(Remex.Client.Dsl.Flow.whenBranch) ?: return

        val overloads = Overloads(expression, scope, conditional, branch, doWhile, guarded)
        file.transformChildrenVoid(Arguments(overloads))
    }

    ///////////////////////////////////////////////////////////////////////////
    // Overloads
    ///////////////////////////////////////////////////////////////////////////

    // The overloads taking a lazy argument as a lambda, in the place of the first regular
    // parameter of the function they stand for, the other parameters in the same order. The
    // lambda takes a BlockScope, which stands for the scope the argument was written with.
    private class Overloads(
        val expression: IrClassSymbol,
        val scope: IrClassSymbol,
        val conditional: IrClassSymbol,
        val branch: IrClassSymbol,
        doWhile: IrClassSymbol,
        guarded: IrClassSymbol
    ) {

        private val and = expression.lambdaOverload(Remex.Client.Lazy.and)
        private val or = expression.lambdaOverload(Remex.Client.Lazy.or)
        private val orElse = expression.lambdaOverload(Remex.Client.Lazy.orElse)
        val orElseOptional = expression.lambdaOverload(Remex.Client.Lazy.orElseOptional)
        private val whileLoop = scope.lambdaOverload(Remex.Client.Lazy.whileLoop)
        private val doWhileLoop = doWhile.lambdaOverload(Remex.Client.Lazy.whileLoop)
        private val elseIf = conditional.lambdaOverload(Remex.Client.Lazy.elseIf)
        private val whenElseIf = guarded.lambdaOverload(Remex.Client.Lazy.elseIf)
        private val guard = branch.lambdaOverload(Remex.Client.Lazy.guard)

        /**
         * The overload of the function that a call names, null when it takes no lazy argument.
         * The overloads themselves take a lambda instead of a condition.
         */
        fun of(function: IrSimpleFunction): IrSimpleFunctionSymbol? {
            val owner = function.parentClassOrNull?.classId
            val lazy = Remex.Client.Lazy
            val flow = Remex.Client.Dsl.Flow
            val condition = function.takesCondition()

            return when (function.name) {
                lazy.and if owner == lazy.booleanOperations -> and
                lazy.or if owner == lazy.booleanOperations -> or
                lazy.orElse if owner == lazy.optionalOperations -> orElseOf(function)
                lazy.whileLoop if condition && owner == Remex.Client.BlockScope.classId -> whileLoop
                lazy.whileLoop if condition && owner == lazy.doWhileScope -> doWhileLoop
                lazy.elseIf if condition && owner == lazy.conditionalIf -> elseIf
                lazy.elseIf if condition && owner == flow.guardedWhenScope -> whenElseIf
                lazy.guard if condition && owner == flow.whenBranch -> guard
                else -> null
            }
        }

        // Only the OrElse of an optional, the others are the errors of a non-null value. A
        // nullable fallback keeps the value nullable.
        private fun orElseOf(function: IrSimpleFunction): IrSimpleFunctionSymbol? {
            val receiver = function.parameters.single { it.kind == ExtensionReceiver }

            if (receiver.type.classIdOrNull != Remex.Reference.optional) {
                return null
            }

            return if (function.returnType.classIdOrNull == Remex.Reference.optional) {
                orElseOptional
            } else {
                orElse
            }
        }

        private fun IrClassSymbol.lambdaOverload(name: Name): IrSimpleFunctionSymbol =
            owner.declarations
                .filterIsInstance<IrSimpleFunction>()
                .single { !it.isFakeOverride && it.name == name && !it.takesCondition() }
                .symbol

        private fun IrSimpleFunction.takesCondition(): Boolean {
            val first = parameters.firstOrNull { it.kind == Regular }
            return first?.type?.classIdOrNull == Remex.Reference.boolean
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Arguments
    ///////////////////////////////////////////////////////////////////////////

    // The inner calls first, so an argument moves with the lambdas of the calls written in it.
    private inner class Arguments(private val overloads: Overloads) :
        IrElementTransformerVoidWithContext() {

        override fun visitCall(expression: IrCall): IrExpression {
            val call = super.visitCall(expression) as? IrCall ?: return expression
            val callee = call.symbol.owner
            val overload = overloads.of(callee.declaration) ?: return call
            val parameters = callee.parameters
            val lazyIndex = parameters.indexOfFirst { it.kind == Regular }
            val argument = call.arguments[lazyIndex] ?: return call
            val receiver = call.arguments[parameters.indexOfFirst { it.kind == DispatchReceiver }]

            // An ElseIf is called on its If, which the closest block writes, and a guard on its
            // branch, which the closest scope of a When writes. The others are called on the
            // scope.
            val holder = overload.owner.parentClassOrNull?.symbol

            val scope = when (holder) {
                overloads.conditional -> closestScope(overloads.scope)
                overloads.branch -> closestScope(overloads.expression)
                else -> (receiver as? IrGetValue)?.symbol?.owner
            }

            if (receiver == null || scope?.type?.isSubtypeOfClass(overloads.expression) != true) {
                return call
            }

            if (!argument.isMovable()) {
                return call
            }

            val owner = when (holder) {
                overloads.conditional -> overloads.conditional
                overloads.branch -> overloads.branch
                else -> overloads.expression
            }

            val returned = receiver.type.argumentsOf(owner, irBuiltIns).first()
            val lambdaScope = overloads.scope.typeWith(returned)

            val builder = currentScope!!.builderAt(pluginContext, call)

            val lambda = builder.irLambda(
                pluginContext = pluginContext,
                parent = currentDeclarationParent!!,
                parameters = listOf(LazyScope to lambdaScope),
                returnType = argument.type,
                suspend = false
            ) { [lazyScope] ->
                +irReturn(argument.repointed(scope.symbol, lazyScope, overloads.scope))
            }

            lambda.patchDeclarationParents(currentDeclarationParent)

            return builder.irCall(overload, call.type).apply {
                overload.owner.parameters.forEach { parameter ->
                    val index = parameter.indexInParameters

                    arguments[index] = when {
                        index == lazyIndex -> lambda
                        else -> call.arguments[index]
                    }
                }

                // The value an OrElse gives, or the optional of a nullable fallback.
                if (overload == overloads.orElseOptional) {
                    typeArguments[0] = call.typeArguments.single()
                } else if (typeArguments.isNotEmpty()) {
                    typeArguments[0] = call.type
                }
            }
        }

        // The scope of the type a body takes as its receiver or as a context, the closest body
        // first.
        private fun closestScope(type: IrClassSymbol): IrValueParameter? = allScopes
            .asReversed()
            .mapNotNull { it.irElement as? IrFunction }
            .firstNotNullOfOrNull { function ->
                function.parameters.firstOrNull { parameter ->
                    (parameter.kind == ExtensionReceiver || parameter.kind == Context) &&
                        parameter.type.isSubtypeOfClass(type)
                }
            }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Moving
    ///////////////////////////////////////////////////////////////////////////

    // A lambda cannot hold what leaves the code around it, like a Kotlin return, nor suspend.
    private fun IrExpression.isMovable(): Boolean {
        val inside = mutableSetOf<IrElement>()
        var movable = true

        acceptChildrenVoid(object : IrVisitorVoid() {

            override fun visitElement(element: IrElement) {
                if (element is IrDeclaration || element is IrLoop) {
                    inside += element
                }

                element.acceptChildrenVoid(this)
            }

            override fun visitReturn(expression: IrReturn) {
                movable = movable && expression.returnTargetSymbol.owner in inside
                super.visitReturn(expression)
            }

            override fun visitBreakContinue(jump: IrBreakContinue) {
                movable = movable && jump.loop in inside
                super.visitBreakContinue(jump)
            }

            override fun visitCall(expression: IrCall) {
                movable = movable && !expression.symbol.owner.isSuspend
                super.visitCall(expression)
            }
        })

        return movable
    }

    // The argument reads the scope of the lambda instead of the one it was written with. A call
    // through another scope type, like a When scope, names a member of that type, which the plain
    // BlockScope of the lambda does not implement, so it names the member of a supertype of
    // BlockScope instead.
    private fun IrExpression.repointed(
        from: IrValueSymbol,
        to: IrValueParameter,
        scope: IrClassSymbol
    ): IrExpression = transform(
        object : IrElementTransformerVoid() {

            override fun visitGetValue(expression: IrGetValue): IrExpression {
                if (expression.symbol != from) {
                    return expression
                }

                return IrGetValueImpl(
                    startOffset = expression.startOffset,
                    endOffset = expression.endOffset,
                    type = to.type,
                    symbol = to.symbol
                )
            }

            override fun visitCall(expression: IrCall): IrExpression {
                expression.transformChildrenVoid(this)

                val callee = expression.symbol.owner
                val dispatch = callee.parameters.indexOfFirst { it.kind == DispatchReceiver }
                val receiver = expression.arguments.getOrNull(dispatch) as? IrGetValue

                if (receiver?.symbol == to.symbol) {
                    callee.inScope(scope)?.let { expression.symbol = it }
                }

                return expression
            }
        },
        null
    )

    // The member that a member of another scope type overrides in the scope or a supertype of it.
    private fun IrSimpleFunction.inScope(scope: IrClassSymbol): IrSimpleFunctionSymbol? {
        val owner = parentClassOrNull ?: return null

        if (scope.owner.defaultType.isSubtypeOfClass(owner.symbol)) {
            return symbol
        }

        return overriddenSymbols.firstNotNullOfOrNull { it.owner.inScope(scope) }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    private companion object {

        val LazyScope = Name.identifier("lazyScope")
    }
}

private val IrType.classIdOrNull: ClassId?
    get() = classOrNull?.owner?.classId

// The function a fake override stands for, as declared.
private val IrSimpleFunction.declaration: IrSimpleFunction
    get() = if (isFakeOverride) overriddenSymbols.first().owner.declaration else this
