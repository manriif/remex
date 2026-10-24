package shuttle.plugins.compiler.fir.service

import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.ParameterizedTypeName.Companion.parameterizedBy
import com.squareup.kotlinpoet.STAR
import com.squareup.kotlinpoet.TypeName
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
    ServiceType.None -> null
    is ServiceType.Builtin -> value.className()
    is ServiceType.Model -> model.className()
}

internal fun ServiceType.valueTypeName(): TypeName = valueTypeNameOrNull() ?: UNIT

// A builtin output is returned as its reference, a model output as its Export.
internal fun ServiceType.programOutput(): TypeName = when (this) {
    ServiceType.None -> UNIT
    is ServiceType.Builtin -> reference.className()
    is ServiceType.Model -> export.className()
}
