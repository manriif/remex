package shuttle.compiler.fir.service

import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.ParameterSpec
import com.squareup.kotlinpoet.ParameterizedTypeName.Companion.parameterizedBy
import com.squareup.kotlinpoet.STAR
import com.squareup.kotlinpoet.TypeName
import com.squareup.kotlinpoet.TypeVariableName
import com.squareup.kotlinpoet.UNIT
import com.squareup.kotlinpoet.WildcardTypeName.Companion.consumerOf
import com.squareup.kotlinpoet.WildcardTypeName.Companion.producerOf
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.resolve.fullyExpandedType
import org.jetbrains.kotlin.fir.types.ConeClassLikeType
import org.jetbrains.kotlin.fir.types.ConeKotlinType
import org.jetbrains.kotlin.fir.types.ConeKotlinTypeProjectionIn
import org.jetbrains.kotlin.fir.types.ConeKotlinTypeProjectionOut
import org.jetbrains.kotlin.fir.types.ConeStarProjection
import org.jetbrains.kotlin.fir.types.type
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.Name
import org.jetbrains.kotlin.types.Variance
import shuttle.compiler.Shuttle

///////////////////////////////////////////////////////////////////////////
// Kotlin types
///////////////////////////////////////////////////////////////////////////

internal fun ClassId.className(): ClassName =
    ClassName(packageFqName.asString(), relativeClassName.pathSegments().map(Name::asString))

internal fun ConeKotlinType.typeName(session: FirSession): TypeName {
    val type = fullyExpandedType(session) as ConeClassLikeType
    val className = type.lookupTag.classId.className()

    val arguments = type.typeArguments.map { argument ->
        when (argument) {
            is ConeStarProjection -> STAR
            is ConeKotlinTypeProjectionOut -> producerOf(argument.type.typeName(session))
            is ConeKotlinTypeProjectionIn -> consumerOf(argument.type.typeName(session))
            else -> argument.type!!.typeName(session)
        }
    }

    val name = if (arguments.isEmpty()) className else className.parameterizedBy(arguments)
    return name.copy(nullable = type.isMarkedNullable)
}

///////////////////////////////////////////////////////////////////////////
// Service types
///////////////////////////////////////////////////////////////////////////

internal fun ServiceType.valueTypeNameOrNull(): TypeName? = when (this) {
    None -> null
    is Builtin -> value.className()
    is Model -> model.className()
    is Resource -> Shuttle.Resource.handle.className().parameterizedBy(type.className())
    is Handle -> Shuttle.Handle.serverHandle.className().parameterizedBy(type.className())
    is Composite -> type.className()
}

internal fun ServiceType.valueTypeName(): TypeName = valueTypeNameOrNull() ?: UNIT

// A builtin, resource, handle or composite output is returned as its reference, a model output
// as its Export.
internal fun ServiceType.programOutput(): TypeName = when (this) {
    None -> UNIT
    is Builtin -> reference.className()
    is Model -> export.className()
    is Resource -> reference()
    is Handle -> reference()
    is Composite -> reference()
}

// The reference of a resource in programs.
internal fun ServiceType.Resource.reference(): TypeName =
    Shuttle.Reference.resource.className().parameterizedBy(type.className())

// The reference of a handle in programs.
internal fun ServiceType.Handle.reference(): TypeName =
    Shuttle.Reference.handle.className().parameterizedBy(type.className())

// The reference of a composite in programs. The mapper of an enum or of a sealed hierarchy of
// objects is generic.
internal fun ServiceType.Composite.reference(): TypeName {
    val mapperType = if (mapper.isAutomaticMapper) {
        mapper.className().parameterizedBy(mapped.className())
    } else {
        mapper.className()
    }

    return Shuttle.Reference.composite.className().parameterizedBy(type.className(), mapperType)
}

///////////////////////////////////////////////////////////////////////////
// Inline types
///////////////////////////////////////////////////////////////////////////

// The reference programs hold for a type of an inline function, an optional for a nullable one.
internal fun InlineType.typeName(): TypeName {
    val reference = when (this) {
        is InlineType.Parameter -> TypeVariableName(name.asString())
        InlineType.Unit -> UNIT
        is InlineType.Value -> type.programOutput()

        is InlineType.Container -> {
            val className = reference.className()

            if (arguments.isEmpty()) {
                className
            } else {
                className.parameterizedBy(arguments.map { it.typeName() })
            }
        }
    }

    val optional = Shuttle.Reference.optional.className()
    return if (nullable) optional.parameterizedBy(reference) else reference
}

private fun InlineArgument.typeName(): TypeName = when (variance) {
    Variance.IN_VARIANCE -> consumerOf(type.typeName())
    Variance.OUT_VARIANCE -> producerOf(type.typeName())
    Variance.INVARIANT -> type.typeName()
}

// A type parameter of an inline function, bounded by references.
internal fun InlineTypeParameter.typeVariable(): TypeVariableName =
    TypeVariableName(name.asString(), bounds.map { it.typeName() })
