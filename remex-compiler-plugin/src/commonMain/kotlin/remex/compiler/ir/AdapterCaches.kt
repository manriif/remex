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
import org.jetbrains.kotlin.backend.common.lower.DeclarationIrBuilder
import org.jetbrains.kotlin.descriptors.DescriptorVisibilities
import org.jetbrains.kotlin.ir.builders.IrBuilderWithScope
import org.jetbrains.kotlin.ir.builders.declarations.buildField
import org.jetbrains.kotlin.ir.builders.irBlock
import org.jetbrains.kotlin.ir.builders.irGet
import org.jetbrains.kotlin.ir.builders.irGetField
import org.jetbrains.kotlin.ir.builders.irGetObject
import org.jetbrains.kotlin.ir.builders.irIfNull
import org.jetbrains.kotlin.ir.builders.irImplicitCast
import org.jetbrains.kotlin.ir.builders.irSetField
import org.jetbrains.kotlin.ir.builders.irTemporary
import org.jetbrains.kotlin.ir.declarations.IrClass
import org.jetbrains.kotlin.ir.declarations.IrField
import org.jetbrains.kotlin.ir.declarations.IrSimpleFunction
import org.jetbrains.kotlin.ir.expressions.IrCall
import org.jetbrains.kotlin.ir.expressions.IrClassReference
import org.jetbrains.kotlin.ir.expressions.IrConst
import org.jetbrains.kotlin.ir.expressions.IrConstructorCall
import org.jetbrains.kotlin.ir.expressions.IrExpression
import org.jetbrains.kotlin.ir.expressions.IrGetObjectValue
import org.jetbrains.kotlin.ir.expressions.IrVararg
import org.jetbrains.kotlin.ir.symbols.IrTypeParameterSymbol
import org.jetbrains.kotlin.ir.types.IrSimpleType
import org.jetbrains.kotlin.ir.types.IrType
import org.jetbrains.kotlin.ir.types.makeNullable
import org.jetbrains.kotlin.ir.types.typeOrNull
import org.jetbrains.kotlin.ir.util.classId
import org.jetbrains.kotlin.ir.util.dump
import org.jetbrains.kotlin.ir.util.getAllSuperclasses
import org.jetbrains.kotlin.ir.util.isObject
import org.jetbrains.kotlin.ir.util.kotlinFqName
import org.jetbrains.kotlin.ir.util.parentAsClass
import org.jetbrains.kotlin.name.FqName
import org.jetbrains.kotlin.name.Name
import remex.compiler.Remex

/**
 * Keeps the adapters and the mappers a generated function of an object builds from objects and
 * constants only, like CompositeAdapter(mapper = InstantMapper, transfer = Companion) or
 * EnumMapper(Level.entries), so each is built once instead of at every call. A cache is filled at
 * its first read, once every object it uses exists.
 */
internal class AdapterCaches(private val pluginContext: IrPluginContext) {

    // The cache of each adapter, by its object and its expression.
    private val fields = mutableMapOf<Pair<IrClass, String>, IrField>()

    /**
     * The fields join their objects once the traversal is done, since it walks their declarations.
     */
    fun add() = fields.values.forEach { it.parentAsClass.declarations += it }

    /**
     * A generated function, whose body is built.
     */
    fun cache(function: IrSimpleFunction) {
        val owner = function.parent as? IrClass ?: return

        if (owner.isObject && function.body != null) {
            val _ = function.transform(Transformer(owner), null)
        }
    }

    private inner class Transformer(private val owner: IrClass) :
        IrElementTransformerVoidWithContext() {

        override fun visitConstructorCall(expression: IrConstructorCall): IrExpression {
            if (!expression.symbol.owner.parentAsClass.isCached || !expression.isConstant()) {
                return super.visitConstructorCall(expression)
            }

            val field = fields.getOrPut(owner to expression.dump()) { field(expression.type) }
            val scope = currentScope!!.scope.scopeOwnerSymbol

            return DeclarationIrBuilder(pluginContext, scope).cached(field, expression)
        }

        private fun field(type: IrType): IrField {
            val count = fields.keys.count { [cached, _] -> cached == owner }

            val field = pluginContext.irFactory.buildField {
                name = Name.identifier("adapterCache$count")
                this.type = type.makeNullable()
                visibility = DescriptorVisibilities.PRIVATE
                isFinal = false
            }

            field.parent = owner
            return field
        }

        // owner.field ?: expression.also { owner.field = it }
        private fun IrBuilderWithScope.cached(field: IrField, expression: IrExpression) =
            irBlock(resultType = expression.type) {
                val type = expression.type
                val cached = irTemporary(irGetField(irGetObject(owner.symbol), field))

                val made = irBlock(resultType = type) {
                    val value = irTemporary(expression)
                    +irSetField(irGetObject(owner.symbol), field, irGet(value))
                    +irGet(value)
                }

                +irIfNull(type, irGet(cached), made, irImplicitCast(irGet(cached), type))
            }
    }

    private val IrClass.isCached: Boolean
        get() = getAllSuperclasses().any { it.classId in Cached }

    // Built from objects and constants, without type parameters, so it is the same at every
    // call: an object, a property of an object, the entries of an enum, or a list of those.
    private fun IrExpression.isConstant(): Boolean = when (this) {
        is IrGetObjectValue, is IrConst, is IrClassReference -> true
        is IrVararg -> elements.all { it is IrExpression && it.isConstant() }

        is IrConstructorCall -> {
            !type.hasTypeParameter() && arguments.all { it == null || it.isConstant() }
        }

        is IrCall -> {
            val function = symbol.owner

            when {
                function.correspondingPropertySymbol == null -> {
                    function.kotlinFqName == ListOf && arguments.all { it?.isConstant() == true }
                }

                arguments.isEmpty() -> function.name == Entries
                else -> arguments.singleOrNull() is IrGetObjectValue
            }
        }

        else -> false
    }

    private fun IrType?.hasTypeParameter(): Boolean = this is IrSimpleType && (
        classifier is IrTypeParameterSymbol || arguments.any { it.typeOrNull.hasTypeParameter() }
    )
}

private val Cached = setOf(
    Remex.Adapter.adapter,
    Remex.Adapter.Mapper.classId
)

private val ListOf = FqName("kotlin.collections.listOf")
private val Entries = Name.special("<get-entries>")
