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

import org.jetbrains.kotlin.backend.common.extensions.IrPluginContext
import org.jetbrains.kotlin.backend.common.lower.DeclarationIrBuilder
import org.jetbrains.kotlin.ir.IrElement
import org.jetbrains.kotlin.ir.IrStatement
import org.jetbrains.kotlin.ir.builders.IrBuilderWithScope
import org.jetbrains.kotlin.ir.builders.irBlock
import org.jetbrains.kotlin.ir.builders.irCall
import org.jetbrains.kotlin.ir.builders.irGet
import org.jetbrains.kotlin.ir.builders.irInt
import org.jetbrains.kotlin.ir.builders.irNull
import org.jetbrains.kotlin.ir.builders.irString
import org.jetbrains.kotlin.ir.builders.irTry
import org.jetbrains.kotlin.ir.declarations.IrClass
import org.jetbrains.kotlin.ir.declarations.IrDeclaration
import org.jetbrains.kotlin.ir.declarations.IrDeclarationOrigin
import org.jetbrains.kotlin.ir.declarations.IrDeclarationParent
import org.jetbrains.kotlin.ir.declarations.IrFile
import org.jetbrains.kotlin.ir.declarations.IrFunction
import org.jetbrains.kotlin.ir.declarations.IrModuleFragment
import org.jetbrains.kotlin.ir.declarations.IrParameterKind.Context
import org.jetbrains.kotlin.ir.declarations.IrParameterKind.ExtensionReceiver
import org.jetbrains.kotlin.ir.declarations.IrSimpleFunction
import org.jetbrains.kotlin.ir.declarations.IrValueParameter
import org.jetbrains.kotlin.ir.declarations.IrVariable
import org.jetbrains.kotlin.ir.declarations.name
import org.jetbrains.kotlin.ir.declarations.path
import org.jetbrains.kotlin.ir.expressions.IrBlock
import org.jetbrains.kotlin.ir.expressions.IrBlockBody
import org.jetbrains.kotlin.ir.expressions.IrCall
import org.jetbrains.kotlin.ir.expressions.IrExpression
import org.jetbrains.kotlin.ir.expressions.IrFunctionExpression
import org.jetbrains.kotlin.ir.symbols.IrClassSymbol
import org.jetbrains.kotlin.ir.symbols.IrSimpleFunctionSymbol
import org.jetbrains.kotlin.ir.util.functions
import org.jetbrains.kotlin.ir.util.hasAnnotation
import org.jetbrains.kotlin.ir.util.isSubtypeOfClass
import org.jetbrains.kotlin.ir.visitors.IrVisitorVoid
import org.jetbrains.kotlin.ir.visitors.acceptChildrenVoid
import org.jetbrains.kotlin.name.Name
import remex.compiler.Remex
import java.io.File

/**
 * Tells the program where it stands in its source, so a failing program reports the line of each
 * frame it failed in. A body is a function or a lambda taking a BlockScope as its receiver or as a
 * context. A function or an accessor is a frame of its own, as is a lambda running as a task. Every
 * statement a body runs tells its line first, nested blocks and lambdas without a BlockScope of
 * their own included, in the call of the body it is written in. A lambda another function runs is
 * then a frame of its own, like in a Kotlin stack trace. The generated API writes no line, a call
 * to it belongs to the statement of its caller.
 */
internal class SourcePositionIrGenerator(
    private val pluginContext: IrPluginContext,
    private val generatedSources: File?
) {

    private val irBuiltIns = pluginContext.irBuiltIns
    private val taskBody = Remex.Annotation.TaskBody.classId.asSingleFqName()

    fun generate(moduleFragment: IrModuleFragment) {
        moduleFragment.files.forEach(::generate)
    }

    private fun generate(file: IrFile) {
        if (generatedSources != null && File(file.path).startsWith(generatedSources)) {
            return
        }

        val finder = pluginContext.finderForSource(file)
        val scope = finder.findClass(Remex.Client.BlockScope.classId) ?: return

        file.acceptChildrenVoid(Bodies(Source(scope, file)))
    }

    ///////////////////////////////////////////////////////////////////////////
    // Bodies
    ///////////////////////////////////////////////////////////////////////////

    // Visits the bodies of a file, the outer ones first, so a lambda finds the call it is written
    // in.
    private inner class Bodies(private val source: Source) : IrVisitorVoid() {

        // The lambdas running as tasks of their own.
        private val tasks = mutableSetOf<IrFunction>()

        // The call each body writes in.
        private val calls = mutableMapOf<IrFunction, IrVariable>()

        override fun visitElement(element: IrElement) {
            element.acceptChildrenVoid(this)
        }

        override fun visitCall(expression: IrCall) {
            val callee = expression.symbol.owner

            callee.parameters.zip(expression.arguments).forEach { [parameter, argument] ->
                val lambda = (argument as? IrFunctionExpression)?.function

                if (lambda != null && parameter.hasAnnotation(taskBody)) {
                    tasks += lambda
                }
            }

            super.visitCall(expression)
        }

        override fun visitFunction(declaration: IrFunction) {
            val receiver = declaration.receiverOf(source.scope)

            if (receiver != null) {
                locate(declaration, receiver)
            }

            super.visitFunction(declaration)
        }

        // A function enters a frame named after it, a task one named after the call it is written
        // in. Another lambda writes in the call it is written in, or in the call running it when
        // written outside a body, like the body of a program.
        private fun locate(function: IrFunction, receiver: IrValueParameter) {
            val body = function.body as? IrBlockBody ?: return
            val name = function.frameName

            if (name == null && !function.isLambda) {
                return
            }

            val builder = function.builder(function)
            val enclosing = function.enclosingCall()
            val task = function in tasks

            val start = when {
                name != null -> builder.enter(source, receiver, name, enclosing = null)
                task -> builder.enter(source, receiver, function = null, enclosing)
                enclosing == null -> builder.call(source.current, receiver)
                else -> null
            }

            val variable = start?.let { builder.scope.createTemporaryVariable(it, "sourceCall") }
            val call = variable ?: enclosing ?: return

            calls[function] = call
            body.acceptChildrenVoid(Lines(receiver, call, function))
            body.statements.locate(source, receiver, call, function)

            if (name != null || task) {
                body.exits(builder, source, receiver, call)
            }

            variable?.let { body.statements.add(0, it) }
        }

        // The call of the closest body this function is written in.
        private fun IrFunction.enclosingCall(): IrVariable? {
            var parent: IrDeclarationParent = parent

            while (true) {
                if (parent is IrFunction) {
                    calls[parent]?.let { return it }
                }

                parent = (parent as? IrDeclaration)?.parent ?: return null
            }
        }

        // The code of a body without a BlockScope of its own: its nested blocks, like those of
        // an if or a loop, and its lambdas, like the one of forEach. A function nested in it is a
        // frame of its own.
        private inner class Lines(
            private val receiver: IrValueParameter,
            private val call: IrVariable,
            private val owner: IrFunction
        ) : IrVisitorVoid() {

            override fun visitElement(element: IrElement) {
                element.acceptChildrenVoid(this)
            }

            override fun visitClass(declaration: IrClass) = Unit

            override fun visitFunction(declaration: IrFunction) {
                if (declaration.receiverOf(source.scope) != null) {
                    return
                }

                val body = declaration.body as? IrBlockBody ?: return

                if (declaration.isLambda) {
                    body.acceptChildrenVoid(Lines(receiver, call, declaration))
                    body.statements.locate(source, receiver, call, declaration)
                    return
                }

                locate(declaration, receiver)
            }

            // Only a block the user wrote, others hold the parts of an expression.
            override fun visitBlock(expression: IrBlock) {
                expression.acceptChildrenVoid(this)

                if (expression.origin == null) {
                    expression.statements.locate(source, receiver, call, owner)
                }
            }
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Statements
    ///////////////////////////////////////////////////////////////////////////

    // A lambda, unlike an accessor whose name is special too.
    private val IrFunction.isLambda: Boolean
        get() = origin == IrDeclarationOrigin.LOCAL_FUNCTION_FOR_LAMBDA

    // The frame of a function is named after it, the one of an accessor after its property, like
    // `getSize` in a Kotlin stack trace on the JVM. The accessors of a local delegated property
    // have none, a read belonging to the statement making it.
    private val IrFunction.frameName: String?
        get() {
            if (!name.isSpecial) {
                return name.asString()
            }

            val property = (this as? IrSimpleFunction)?.correspondingPropertySymbol?.owner
                ?: return null

            val prefix = if (property.setter == this) "set" else "get"
            return prefix + property.name.asString().replaceFirstChar(Char::uppercaseChar)
        }

    // The BlockScope a body the user wrote takes, as its receiver or as a context.
    private fun IrFunction.receiverOf(scope: IrClassSymbol): IrValueParameter? {
        if (origin is IrDeclarationOrigin.GeneratedByPlugin) {
            return null
        }

        return parameters.firstOrNull { parameter ->
            parameter.kind in ScopeKinds && parameter.type.isSubtypeOfClass(scope)
        }
    }

    // Each statement of the owner tells its line first.
    private fun MutableList<IrStatement>.locate(
        source: Source,
        receiver: IrValueParameter,
        call: IrVariable,
        owner: IrFunction
    ) {
        val located = flatMap { statement ->
            val line = statement.line(source.file) ?: return@flatMap listOf(statement)
            val builder = owner.builder(statement)
            val file = builder.irString(source.fileName)

            listOf(
                builder.call(source.line, receiver, builder.irGet(call), file, builder.irInt(line)),
                statement
            )
        }

        clear()
        addAll(located)
    }

    // The frame is exited however the body ends.
    private fun IrBlockBody.exits(
        builder: IrBuilderWithScope,
        source: Source,
        receiver: IrValueParameter,
        call: IrVariable
    ) {
        val statements = statements.toList()

        this.statements.clear()

        this.statements += builder.irTry(
            type = irBuiltIns.unitType,
            tryResult = builder.irBlock(resultType = irBuiltIns.unitType) {
                statements.forEach { +it }
            },
            catches = emptyList(),
            finallyExpression = builder.call(source.exit, receiver, builder.irGet(call))
        )
    }

    private fun IrBuilderWithScope.enter(
        source: Source,
        receiver: IrValueParameter,
        function: String?,
        enclosing: IrVariable?
    ): IrCall = call(
        function = source.enter,
        receiver = receiver,
        function?.let { irString(it) } ?: irNull(),
        enclosing?.let { irGet(it) } ?: irNull()
    )

    private fun IrBuilderWithScope.call(
        function: IrSimpleFunctionSymbol,
        receiver: IrValueParameter,
        vararg arguments: IrExpression
    ): IrCall = irCall(function).apply {
        this.arguments[0] = irGet(receiver)

        arguments.forEachIndexed { index, argument ->
            this.arguments[index + 1] = argument
        }
    }

    private fun IrFunction.builder(element: IrElement) = DeclarationIrBuilder(
        generatorContext = pluginContext,
        symbol = symbol,
        startOffset = element.startOffset,
        endOffset = element.endOffset
    )

    // Lines start at 1, like those of a Kotlin stack trace. A synthetic statement has none.
    private fun IrStatement.line(file: IrFile): Int? =
        if (startOffset < 0) null else file.fileEntry.getLineNumber(startOffset) + 1

    ///////////////////////////////////////////////////////////////////////////
    // Source
    ///////////////////////////////////////////////////////////////////////////

    // The source functions of the BlockScope a file sees.
    private class Source(val scope: IrClassSymbol, val file: IrFile) {

        val fileName = file.name
        val enter = function(Remex.Client.BlockScope.sourceEnter)
        val current = function(Remex.Client.BlockScope.sourceCurrent)
        val line = function(Remex.Client.BlockScope.sourceLine)
        val exit = function(Remex.Client.BlockScope.sourceExit)

        private fun function(name: Name): IrSimpleFunctionSymbol =
            scope.owner.functions.single { it.name == name }.symbol
    }

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    private companion object {

        val ScopeKinds = setOf(ExtensionReceiver, Context)
    }
}
