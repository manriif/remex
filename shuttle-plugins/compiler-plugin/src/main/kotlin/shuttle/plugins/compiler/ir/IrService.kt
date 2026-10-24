package shuttle.plugins.compiler.ir

import org.jetbrains.kotlin.ir.declarations.IrClass
import org.jetbrains.kotlin.ir.expressions.IrClassReference
import org.jetbrains.kotlin.ir.expressions.IrConst
import org.jetbrains.kotlin.ir.expressions.IrConstructorCall
import org.jetbrains.kotlin.ir.expressions.IrExpression
import org.jetbrains.kotlin.ir.expressions.IrVararg
import org.jetbrains.kotlin.ir.types.classOrFail
import org.jetbrains.kotlin.ir.types.classOrNull
import org.jetbrains.kotlin.ir.util.classId
import org.jetbrains.kotlin.ir.util.getAnnotation
import org.jetbrains.kotlin.name.Name
import org.jetbrains.kotlin.name.StandardClassIds
import shuttle.plugins.compiler.Shuttle

// The @Service of a client service, read from IR. Unit inputs and outputs are null.
internal class IrServiceFunction(val name: Name, val input: IrClass?, val output: IrClass?)

internal class IrServiceFault(val name: Name, val model: IrClass)

internal class IrService(
    val id: String,
    val functions: List<IrServiceFunction>,
    val faults: List<IrServiceFault>
)

internal fun IrClass.implementedService(): IrService? =
    superTypes.firstNotNullOfOrNull { it.classOrNull?.owner?.service() }

private fun IrClass.service(): IrService? {
    val annotation = getAnnotation(Shuttle.Annotation.Service.classId.asSingleFqName())
        ?: return null

    val functions = annotation.annotations(Shuttle.Annotation.Service.functions).map { function ->
        IrServiceFunction(
            name = Name.identifier(function.string(Shuttle.Annotation.Function.name)),
            input = function.type(Shuttle.Annotation.Function.input),
            output = function.type(Shuttle.Annotation.Function.output)
        )
    }

    val faults = annotation.annotations(Shuttle.Annotation.Service.faults).map { fault ->
        IrServiceFault(
            name = Name.identifier(fault.string(Shuttle.Annotation.Fault.id)),
            model = fault.type(Shuttle.Annotation.Fault.model)!!
        )
    }

    return IrService(annotation.string(Shuttle.Annotation.Service.id), functions, faults)
}

private fun IrConstructorCall.argument(name: Name): IrExpression? {
    val index = symbol.owner.parameters.indexOfFirst { it.name == name }
    return arguments.getOrNull(index)
}

private fun IrConstructorCall.annotations(name: Name): List<IrConstructorCall> =
    (argument(name) as? IrVararg)?.elements?.filterIsInstance<IrConstructorCall>().orEmpty()

private fun IrConstructorCall.string(name: Name): String =
    (argument(name) as IrConst).value as String

// The class of a class literal argument, or null for Unit.
private fun IrConstructorCall.type(name: Name): IrClass? {
    val owner = (argument(name) as IrClassReference).classType.classOrFail.owner
    return owner.takeIf { it.classId != StandardClassIds.Unit }
}
