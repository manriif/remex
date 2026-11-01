package shuttle.plugins.compiler.ir

import org.jetbrains.kotlin.backend.common.extensions.DeclarationFinder
import org.jetbrains.kotlin.backend.common.extensions.IrPluginContext
import org.jetbrains.kotlin.ir.builders.IrBuilderWithScope
import org.jetbrains.kotlin.ir.builders.irBlock
import org.jetbrains.kotlin.ir.builders.irCall
import org.jetbrains.kotlin.ir.builders.irCallConstructor
import org.jetbrains.kotlin.ir.builders.irGet
import org.jetbrains.kotlin.ir.builders.irReturn
import org.jetbrains.kotlin.ir.builders.irTemporary
import org.jetbrains.kotlin.ir.declarations.IrClass
import org.jetbrains.kotlin.ir.declarations.IrValueDeclaration
import org.jetbrains.kotlin.ir.expressions.IrExpression
import org.jetbrains.kotlin.ir.symbols.IrSimpleFunctionSymbol
import org.jetbrains.kotlin.ir.types.IrSimpleType
import org.jetbrains.kotlin.ir.types.IrType
import org.jetbrains.kotlin.ir.types.classOrFail
import org.jetbrains.kotlin.ir.types.isMarkedNullable
import org.jetbrains.kotlin.ir.types.typeOrNull
import org.jetbrains.kotlin.ir.util.classId
import org.jetbrains.kotlin.ir.util.defaultType
import org.jetbrains.kotlin.ir.util.functions
import org.jetbrains.kotlin.ir.util.getPropertyGetter
import org.jetbrains.kotlin.ir.util.primaryConstructor
import org.jetbrains.kotlin.name.Name
import shuttle.plugins.compiler.Kotlinx
import shuttle.plugins.compiler.Shuttle
import shuttle.plugins.compiler.fir.adapter.KotlinBuiltins

// Reads and writes the leaves of a function value on the server, inline.
// A model's leaves follow its primary constructor, the order the client adapters use.
internal class ServerCodec(
    private val pluginContext: IrPluginContext,
    private val finder: DeclarationFinder
) {

    private val argumentReader = finder.findClass(Shuttle.Server.Adapter.argumentReader)!!.owner

    private val functionArgumentReader =
        finder.findClass(Shuttle.Server.Adapter.functionArgumentReader)!!.owner
    private val resultWriter = finder.findClass(Shuttle.Server.Adapter.resultWriter)!!.owner
    private val streams = setOf(Kotlinx.Coroutines.Flow.flow, Kotlinx.Coroutines.Flow.flowCollector)

    // reader.readInt(), or Model(reader.readInt(), Nested(reader.readNullableString()))
    fun IrBuilderWithScope.read(type: IrType, reader: IrValueDeclaration): IrExpression {
        val owner = type.classOrFail.owner

        if (owner.classId in KotlinBuiltins) {
            return irCall(argumentReader.function("read", type)).apply {
                arguments[0] = irGet(reader)
            }
        }

        if (owner.classId in streams) {
            return stream(type, reader)
        }

        val constructor = owner.primaryConstructor!!

        return irCallConstructor(constructor.symbol, emptyList()).apply {
            constructor.parameters.forEachIndexed { index, parameter ->
                arguments[index] = read(parameter.type, reader)
            }
        }
    }

    // writer.writeInt(value), or one write per leaf of the model
    fun IrBuilderWithScope.write(
        value: IrExpression,
        type: IrType,
        writer: IrValueDeclaration
    ): IrExpression {
        val owner = type.classOrFail.owner

        if (owner.classId in KotlinBuiltins) {
            return irCall(resultWriter.function("write", type)).apply {
                arguments[0] = irGet(writer)
                arguments[1] = value
            }
        }

        return irBlock {
            val model = irTemporary(value)

            owner.primaryConstructor!!.parameters.forEach { parameter ->
                val getter = owner.getPropertyGetter(parameter.name.asString())!!
                val property = irCall(getter).apply { arguments[0] = irGet(model) }

                +write(property, parameter.type, writer)
            }
        }
    }

    // reader.readFlow { elements -> Element(elements.readInt(), ...) }
    // reader.readFlowCollector { value, results -> results.writeInt(value.field) ... }
    private fun IrBuilderWithScope.stream(type: IrType, reader: IrValueDeclaration): IrExpression {
        val element = (type as IrSimpleType).arguments.single().typeOrNull!!
        val flow = type.classOrFail.owner.classId == Kotlinx.Coroutines.Flow.flow
        val name = if (flow) "readFlow" else "readFlowCollector"
        val function = functionArgumentReader.functions.single { it.name.asString() == name }
        val parent = scope.getLocalDeclarationParent()
        val unit = pluginContext.irBuiltIns.unitType

        val conversion = if (flow) {
            val parameters = listOf(Name.identifier("elements") to argumentReader.defaultType)

            irLambda(pluginContext, parent, parameters, element, suspend = false) { (elements) ->
                +irReturn(read(element, elements))
            }
        } else {
            val parameters = listOf(
                Name.identifier("value") to element,
                Name.identifier("results") to resultWriter.defaultType
            )

            irLambda(pluginContext, parent, parameters, unit, suspend = false) { (value, results) ->
                +write(irGet(value), element, results)
            }
        }

        return irCall(function.symbol, type, 1).apply {
            typeArguments[0] = element
            arguments[0] = irGet(reader)
            arguments[1] = conversion
        }
    }

    // readInt, readNullableInt, writeByteArray...
    private fun IrClass.function(prefix: String, type: IrType): IrSimpleFunctionSymbol {
        val nullable = if (type.isMarkedNullable()) "Nullable" else ""
        val name = Name.identifier("$prefix$nullable${type.classOrFail.owner.name}")

        return functions.single { it.name == name }.symbol
    }
}
