package shuttle.plugins.compiler.ir

import org.jetbrains.kotlin.backend.common.extensions.DeclarationFinder
import org.jetbrains.kotlin.ir.builders.IrBuilderWithScope
import org.jetbrains.kotlin.ir.builders.irBlock
import org.jetbrains.kotlin.ir.builders.irCall
import org.jetbrains.kotlin.ir.builders.irCallConstructor
import org.jetbrains.kotlin.ir.builders.irGet
import org.jetbrains.kotlin.ir.builders.irString
import org.jetbrains.kotlin.ir.builders.irTemporary
import org.jetbrains.kotlin.ir.declarations.IrClass
import org.jetbrains.kotlin.ir.declarations.IrValueDeclaration
import org.jetbrains.kotlin.ir.expressions.IrExpression
import org.jetbrains.kotlin.ir.symbols.IrSimpleFunctionSymbol
import org.jetbrains.kotlin.ir.types.IrType
import org.jetbrains.kotlin.ir.types.classOrFail
import org.jetbrains.kotlin.ir.types.isMarkedNullable
import org.jetbrains.kotlin.ir.util.classId
import org.jetbrains.kotlin.ir.util.functions
import org.jetbrains.kotlin.ir.util.getPropertyGetter
import org.jetbrains.kotlin.ir.util.primaryConstructor
import org.jetbrains.kotlin.name.CallableId
import org.jetbrains.kotlin.name.Name
import org.jetbrains.kotlin.name.StandardClassIds
import shuttle.plugins.compiler.Kotlinx
import shuttle.plugins.compiler.Shuttle
import shuttle.plugins.compiler.fir.adapter.KotlinBuiltins

// Reads and writes the leaves of a function value on the server, inline.
// A model's leaves follow its primary constructor, the order the client adapters use.
internal class ServerCodec(private val finder: DeclarationFinder) {

    private val argumentReader = finder.findClass(Shuttle.Server.Adapter.argumentReader)!!.owner
    private val resultWriter = finder.findClass(Shuttle.Server.Adapter.resultWriter)!!.owner
    private val streams = setOf(Kotlinx.Coroutines.Flow.flow, Kotlinx.Coroutines.Flow.flowCollector)
    private val errorName = Name.identifier("error")

    // reader.readInt(), or Model(reader.readInt(), Nested(reader.readNullableString()))
    fun IrBuilderWithScope.read(type: IrType, reader: IrValueDeclaration): IrExpression {
        val owner = type.classOrFail.owner

        if (owner.classId in KotlinBuiltins) {
            return irCall(argumentReader.function("read", type)).apply {
                arguments[0] = irGet(reader)
            }
        }

        if (owner.classId in streams) {
            return unsupported("Flow and FlowCollector arguments are not supported yet")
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

    // readInt, readNullableInt, writeByteArray...
    private fun IrClass.function(prefix: String, type: IrType): IrSimpleFunctionSymbol {
        val nullable = if (type.isMarkedNullable()) "Nullable" else ""
        val name = Name.identifier("$prefix$nullable${type.classOrFail.owner.name}")

        return functions.single { it.name == name }.symbol
    }

    private fun IrBuilderWithScope.unsupported(message: String): IrExpression {
        val id = CallableId(StandardClassIds.BASE_KOTLIN_PACKAGE, errorName)
        val error = finder.findFunctions(id).single()

        return irCall(error).apply { arguments[0] = irString(message) }
    }
}
