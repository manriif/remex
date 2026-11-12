package shuttle.compiler.ir

import org.jetbrains.kotlin.backend.common.extensions.DeclarationFinder
import org.jetbrains.kotlin.descriptors.ClassKind
import org.jetbrains.kotlin.ir.builders.IrBuilderWithScope
import org.jetbrains.kotlin.ir.builders.irCall
import org.jetbrains.kotlin.ir.builders.irCallConstructor
import org.jetbrains.kotlin.ir.builders.irGetObjectValue
import org.jetbrains.kotlin.ir.declarations.IrClass
import org.jetbrains.kotlin.ir.expressions.IrExpression
import org.jetbrains.kotlin.ir.types.IrSimpleType
import org.jetbrains.kotlin.ir.types.IrType
import org.jetbrains.kotlin.ir.types.classOrFail
import org.jetbrains.kotlin.ir.types.classOrNull
import org.jetbrains.kotlin.ir.types.typeOrFail
import org.jetbrains.kotlin.ir.types.typeWith
import org.jetbrains.kotlin.ir.util.classId
import org.jetbrains.kotlin.ir.util.companionObject
import org.jetbrains.kotlin.ir.util.defaultType
import org.jetbrains.kotlin.ir.util.getPropertyGetter
import org.jetbrains.kotlin.ir.util.primaryConstructor
import shuttle.compiler.Shuttle
import shuttle.compiler.fir.adapter.KotlinBuiltins

// The mapper object of a composite, and the adapter of its transfer.
internal class IrComposite(val mapper: IrExpression, val transfer: IrExpression)

// The transfer of a mapper implementing Mapper<Type, Transfer>.
internal val IrClass.mapperTransfer: IrClass
    get() = superTypes
        .single { it.classOrNull?.owner?.classId == Shuttle.Adapter.Mapper.classId }
        .let { (it as IrSimpleType).arguments[1].typeOrFail.classOrFail.owner }

// The mapper of a composite, or EnumMapper for an enum no composite maps.
internal fun Map<IrClass, IrClass>.mapperOf(type: IrClass, finder: DeclarationFinder): IrClass? {
    val enumMapper = finder.findClass(Shuttle.Adapter.EnumMapper.classId)?.owner
    return this[type] ?: enumMapper?.takeIf { type.kind == ClassKind.ENUM_CLASS }
}

// The type of a mapper, which is generic for an enum, like EnumMapper<Status>.
internal fun IrClass.mapperType(type: IrType): IrType =
    if (classId == Shuttle.Adapter.EnumMapper.classId) typeWith(type) else defaultType

// The mapper object, or EnumMapper(Type.entries) for an enum.
internal fun IrBuilderWithScope.irMapper(mapper: IrClass, type: IrType): IrExpression {
    if (mapper.classId != Shuttle.Adapter.EnumMapper.classId) {
        return irGetObjectValue(mapper.defaultType, mapper.symbol)
    }

    val entries = type.classOrFail.owner.getPropertyGetter("entries")!!

    return irCallConstructor(mapper.primaryConstructor!!.symbol, listOf(type)).apply {
        this.type = mapper.typeWith(type)
        arguments[0] = irCall(entries)
    }
}

// A builtin transfer is adapted by BuiltinAdapters, a model transfer by its companion.
internal fun IrBuilderWithScope.irComposite(
    type: IrType,
    mapper: IrClass,
    finder: DeclarationFinder
): IrComposite {
    val transfer = mapper.mapperTransfer

    val adapter = if (transfer.classId in KotlinBuiltins) {
        val adapters = finder.findClass(Shuttle.Reference.BuiltinAdapters.classId)!!.owner

        irCall(adapters.getPropertyGetter(transfer.name.asString())!!).apply {
            arguments[0] = irGetObjectValue(adapters.defaultType, adapters.symbol)
        }
    } else {
        val companion = transfer.companionObject()!!
        irGetObjectValue(companion.defaultType, companion.symbol)
    }

    return IrComposite(irMapper(mapper, type), adapter)
}

// CompositeAdapter<Type, Mapper, Transfer, Reference>(Mapper, transfer adapter)
// The reference is a builtin one, or the twin of a transfer model.
internal fun IrBuilderWithScope.irCompositeAdapter(
    type: IrType,
    mapper: IrClass,
    finder: DeclarationFinder
): IrExpression {
    val adapter = finder.findClass(Shuttle.Reference.CompositeAdapter.classId)!!.owner
    val transfer = mapper.mapperTransfer
    val builtin = KotlinBuiltins.indexOf(transfer.classId)

    val reference = if (builtin >= 0) {
        finder.findClass(Shuttle.Reference.builtins[builtin])!!.owner
    } else {
        val twin = transfer.classId!!.createNestedClassId(Shuttle.Adapter.transferName)
        finder.findClass(twin)!!.owner
    }

    val mapperType = mapper.mapperType(type)
    val arguments = listOf(type, mapperType, transfer.defaultType, reference.defaultType)
    val composite = irComposite(type, mapper, finder)
    val constructor = adapter.primaryConstructor!!

    return irCallConstructor(constructor.symbol, arguments).apply {
        this.type = adapter.typeWith(arguments)
        this.arguments[0] = composite.mapper
        this.arguments[1] = composite.transfer
    }
}
