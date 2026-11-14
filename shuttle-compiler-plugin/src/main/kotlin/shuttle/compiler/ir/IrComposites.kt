package shuttle.compiler.ir

import org.jetbrains.kotlin.backend.common.extensions.DeclarationFinder
import org.jetbrains.kotlin.descriptors.ClassKind
import org.jetbrains.kotlin.ir.builders.IrBuilderWithScope
import org.jetbrains.kotlin.ir.builders.irCall
import org.jetbrains.kotlin.ir.builders.irCallConstructor
import org.jetbrains.kotlin.ir.builders.irGetObject
import org.jetbrains.kotlin.ir.builders.irInt
import org.jetbrains.kotlin.ir.builders.irGetObjectValue
import org.jetbrains.kotlin.ir.declarations.IrClass
import org.jetbrains.kotlin.ir.expressions.IrExpression
import org.jetbrains.kotlin.ir.expressions.impl.IrClassReferenceImpl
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

// The type of a mapper implementing Mapper<Type, Transfer>.
private val IrClass.mapperValue: IrClass?
    get() = superTypes
        .single { it.classOrNull?.owner?.classId == Shuttle.Adapter.Mapper.classId }
        .let { (it as IrSimpleType).arguments[0].typeOrFail.classOrNull?.owner }

// Whether the mapper maps a supertype of the type, which then goes through a SubtypeMapper of it:
// a declared composite above it, or the root of its sealed hierarchy of objects.
internal fun IrClass.mapsSupertypeOf(type: IrType): Boolean = when (classId) {
    Shuttle.Adapter.EnumMapper.classId -> false
    Shuttle.Adapter.SealedObjectMapper.classId -> type.mapped(this) != type.classOrNull?.owner
    else -> mapperValue != type.classOrNull?.owner
}

// The class an automatic mapper maps: the enum itself, or the root of a sealed hierarchy of
// objects.
private fun IrType.mapped(mapper: IrClass): IrClass {
    val owner = classOrFail.owner
    val sealed = mapper.classId == Shuttle.Adapter.SealedObjectMapper.classId

    return if (sealed) owner.sealedObjectRoot() else owner
}

// The mapper of a declared composite, or the one of its closest declared supertype, like the
// plugin's ancestorMapper.
internal fun Map<IrClass, IrClass>.declaredMapper(type: IrClass): IrClass? {
    this[type]?.let { return it }

    if (type.classId in KotlinBuiltins) {
        return null
    }

    val visited = mutableSetOf(type)
    var level = type.directSupertypes()

    while (level.isNotEmpty()) {
        val mappers = level.mapNotNull { this[it] }.distinct()

        if (mappers.isNotEmpty()) {
            return mappers.singleOrNull()
        }

        level = level.filter(visited::add).flatMap { it.directSupertypes() }
    }

    return null
}

private fun IrClass.directSupertypes(): List<IrClass> =
    superTypes.mapNotNull { it.classOrNull?.owner }

// The mapper of a composite, the one of its closest declared supertype, or the automatic mapper
// of an enum or of a sealed hierarchy of objects no composite maps.
internal fun Map<IrClass, IrClass>.mapperOf(type: IrClass, finder: DeclarationFinder): IrClass? {
    declaredMapper(type)?.let { return it }

    val automatic = when {
        type.kind == ClassKind.ENUM_CLASS -> Shuttle.Adapter.EnumMapper.classId
        type.sealedObjects() != null -> Shuttle.Adapter.SealedObjectMapper.classId
        else -> return null
    }

    return finder.findClass(automatic)?.owner
}

private val IrClass.isAutomaticMapper: Boolean
    get() = classId == Shuttle.Adapter.EnumMapper.classId ||
            classId == Shuttle.Adapter.SealedObjectMapper.classId

// The type of a mapper, which is generic for an enum or a sealed hierarchy of objects, like
// EnumMapper<Status> or SealedObjectMapper<Root>.
internal fun IrClass.mapperType(type: IrType): IrType =
    if (isAutomaticMapper) typeWith(type.mapped(this).defaultType) else defaultType

// The mapper object, EnumMapper(Type.entries) for an enum, or SealedObjectMapper(objects, sizes)
// for a sealed hierarchy of objects. A subtype goes through a SubtypeMapper of its composite or
// of its root.
internal fun IrBuilderWithScope.irMapper(
    mapper: IrClass,
    type: IrType,
    finder: DeclarationFinder
): IrExpression {
    if (mapper.classId == Shuttle.Adapter.EnumMapper.classId) {
        val entries = type.classOrFail.owner.getPropertyGetter("entries")!!

        return irCallConstructor(mapper.primaryConstructor!!.symbol, listOf(type)).apply {
            this.type = mapper.typeWith(type)
            arguments[0] = irCall(entries)
        }
    }

    val value = if (mapper.classId == Shuttle.Adapter.SealedObjectMapper.classId) {
        irSealedObjectMapper(mapper, type.mapped(mapper).defaultType, finder)
    } else {
        irGetObjectValue(mapper.defaultType, mapper.symbol)
    }

    return if (mapper.mapsSupertypeOf(type)) {
        irSubtypeMapper(value, mapper, type, finder)
    } else {
        value
    }
}

// SubtypeMapper<Type, Transfer>(Mapper, Type::class), the mapper of a supertype checking what it
// unmaps.
private fun IrBuilderWithScope.irSubtypeMapper(
    value: IrExpression,
    mapper: IrClass,
    type: IrType,
    finder: DeclarationFinder
): IrExpression {
    val subtype = finder.findClass(Shuttle.Adapter.SubtypeMapper.classId)!!.owner
    val owner = type.classOrFail.owner
    val arguments = listOf(owner.defaultType, mapper.mapperTransfer.defaultType)

    val kClass = IrClassReferenceImpl(
        startOffset = startOffset,
        endOffset = endOffset,
        type = context.irBuiltIns.kClassClass.typeWith(owner.defaultType),
        symbol = owner.symbol,
        classType = owner.defaultType
    )

    return irCallConstructor(subtype.primaryConstructor!!.symbol, arguments).apply {
        this.type = subtype.typeWith(arguments)
        this.arguments[0] = value
        this.arguments[1] = kClass
    }
}

// The class whose map and unmap the mapper of a composite calls: SubtypeMapper for a subtype.
internal fun IrClass.mapperClass(type: IrType, finder: DeclarationFinder): IrClass =
    if (mapsSupertypeOf(type)) finder.findClass(Shuttle.Adapter.SubtypeMapper.classId)!!.owner
    else this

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

    return IrComposite(irMapper(mapper, type, finder), adapter)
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

// SealedObjectMapper(listOf(objects), listOf(sizes)), in the order the client lists them.
private fun IrBuilderWithScope.irSealedObjectMapper(
    mapper: IrClass,
    type: IrType,
    finder: DeclarationFinder
): IrExpression {
    val objects = type.classOrFail.owner.sealedObjects()!!
    val intType = context.irBuiltIns.intType
    val values = objects.map { irGetObject(it.objectClass.symbol) }

    return irCallConstructor(mapper.primaryConstructor!!.symbol, listOf(type)).apply {
        this.type = mapper.typeWith(type)
        arguments[0] = irList(type, values, finder)
        arguments[1] = irList(intType, objects.map { irInt(it.size) }, finder)
    }
}
