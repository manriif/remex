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
package remex.compiler.fir.service.api

import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.LambdaTypeName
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
import org.jetbrains.kotlin.name.StandardClassIds
import org.jetbrains.kotlin.types.Variance
import remex.compiler.Remex
import remex.compiler.fir.service.InlineArgument
import remex.compiler.fir.service.InlineType
import remex.compiler.fir.service.InlineTypeParameter
import remex.compiler.fir.service.ServiceType
import remex.compiler.fir.service.isAutomaticMapper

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

    // A function type is written like Kotlin's, like suspend (String) -> Boolean.
    val classId = type.lookupTag.classId
    val arity = arguments.size - 1
    val suspend = classId == StandardClassIds.SuspendFunctionN(arity)

    if (suspend || classId == StandardClassIds.FunctionN(arity)) {
        val types = type.typeArguments.map { it.type!!.typeName(session) }
        val values = types.dropLast(1).map(ParameterSpec::unnamed)
        val lambda = LambdaTypeName.get(parameters = values, returnType = types.last())

        return lambda.copy(nullable = type.isMarkedNullable, suspending = suspend)
    }

    val name = if (arguments.isEmpty()) className else className.parameterizedBy(arguments)
    return name.copy(nullable = type.isMarkedNullable)
}

///////////////////////////////////////////////////////////////////////////
// Service types
///////////////////////////////////////////////////////////////////////////

/**
 * A builtin, resource, handle or composite output is returned as its reference, a model output
 * as its twin.
 */
internal fun ServiceType.programOutput(): TypeName = when (this) {
    None -> UNIT
    is Generic -> reference()
    is Builtin -> reference.className()
    is Model -> twin.className()
    is Resource -> reference()
    is Handle -> reference()
    is Composite -> reference()
}

/**
 * The reference programs hold for a value of a type parameter, which the adapter of its type
 * argument gives, like TReference for T.
 */
internal fun ServiceType.Generic.reference(): TypeVariableName =
    TypeVariableName("${parameter}Reference", Remex.Reference.reference.className())

/**
 * The reference of a resource in programs.
 */
internal fun ServiceType.Resource.reference(): TypeName =
    Remex.Reference.resource.className().parameterizedBy(type.className())

/**
 * The reference of a handle in programs.
 */
internal fun ServiceType.Handle.reference(): TypeName =
    Remex.Reference.handle.className().parameterizedBy(type.className())

/**
 * The reference of a composite in programs. The mapper of an enum or of a sealed hierarchy of
 * objects is generic.
 */
internal fun ServiceType.Composite.reference(): TypeName {
    val mapperType = if (mapper.isAutomaticMapper) {
        mapper.className().parameterizedBy(mapped.className())
    } else {
        mapper.className()
    }

    return Remex.Reference.composite.className().parameterizedBy(type.className(), mapperType)
}

///////////////////////////////////////////////////////////////////////////
// Inline types
///////////////////////////////////////////////////////////////////////////

/**
 * The reference programs hold for a type of an inline function, an optional for a nullable one.
 */
internal fun InlineType.typeName(session: FirSession): TypeName {
    val reference = when (this) {
        is InlineType.Parameter -> TypeVariableName(name.asString())
        InlineType.Unit -> UNIT
        is InlineType.Model -> reference(session).typeName(session)
        is InlineType.Value -> type.programOutput()

        is InlineType.Comparable -> {
            val comparable = StandardClassIds.Comparable.className().parameterizedBy(STAR)
            Remex.Reference.typed.className().parameterizedBy(comparable)
        }

        is InlineType.Container -> {
            val className = reference.className()

            if (arguments.isEmpty()) {
                className
            } else {
                className.parameterizedBy(arguments.map { it.typeName(session) })
            }
        }
    }

    val optional = Remex.Reference.optional.className()
    return if (nullable) optional.parameterizedBy(reference) else reference
}

private fun InlineArgument.typeName(session: FirSession): TypeName = when (this) {
    InlineArgument.Star -> STAR

    is InlineArgument.Typed -> when (variance) {
        Variance.IN_VARIANCE -> consumerOf(type.typeName(session))
        Variance.OUT_VARIANCE -> producerOf(type.typeName(session))
        Variance.INVARIANT -> type.typeName(session)
    }
}

/**
 * A type parameter of an inline function, bounded by references.
 */
internal fun InlineTypeParameter.typeVariable(session: FirSession): TypeVariableName =
    TypeVariableName(name.asString(), bounds.map { it.typeName(session) })
