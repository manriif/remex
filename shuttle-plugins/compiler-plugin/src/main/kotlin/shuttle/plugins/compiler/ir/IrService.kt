package shuttle.plugins.compiler.ir

import org.jetbrains.kotlin.descriptors.ClassKind
import org.jetbrains.kotlin.descriptors.Modality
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
import org.jetbrains.kotlin.ir.util.hasAnnotation
import org.jetbrains.kotlin.name.Name
import org.jetbrains.kotlin.name.StandardClassIds
import shuttle.plugins.compiler.Shuttle
import shuttle.plugins.compiler.fir.service.faultName

// The @Service of a client service, read from IR. Unit inputs and outputs are null.
internal class IrServiceFunction(val name: Name, val input: IrClass?, val output: IrClass?)

// A fault model, its parent fault, and whether it is an abstract group.
internal class IrServiceFault(
    val name: Name,
    val model: IrClass,
    val parent: IrClass?,
    val abstract: Boolean
)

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

    val faults = annotation.classes(Shuttle.Annotation.Service.faults).map { model ->
        IrServiceFault(
            name = faultName(model.name),
            model = model,
            parent = model.faultParent(),
            abstract = model.modality == Modality.ABSTRACT || model.modality == Modality.SEALED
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

private fun IrConstructorCall.classes(name: Name): List<IrClass> =
    (argument(name) as? IrVararg)?.elements.orEmpty().map { element ->
        (element as IrClassReference).classType.classOrFail.owner
    }

// The superclass of a fault, when it is a fault too.
internal fun IrClass.faultParent(): IrClass? =
    superTypes.firstNotNullOfOrNull { type ->
        type.classOrNull?.owner?.takeIf { superclass ->
            superclass.kind == ClassKind.CLASS &&
                    superclass.hasAnnotation(Shuttle.Annotation.Fault.classId.asSingleFqName())
        }
    }

private fun IrConstructorCall.string(name: Name): String =
    (argument(name) as IrConst).value as String

// The class of a class literal argument, or null for Unit.
private fun IrConstructorCall.type(name: Name): IrClass? {
    val owner = (argument(name) as IrClassReference).classType.classOrFail.owner
    return owner.takeIf { it.classId != StandardClassIds.Unit }
}
