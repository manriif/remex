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
package remex.compiler.fir.adapter

import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.resolve.fullyExpandedType
import org.jetbrains.kotlin.fir.types.ConeClassLikeType
import org.jetbrains.kotlin.fir.types.ConeKotlinType
import org.jetbrains.kotlin.fir.types.ConeTypeProjection
import org.jetbrains.kotlin.fir.types.classId
import org.jetbrains.kotlin.fir.types.constructClassLikeType
import org.jetbrains.kotlin.fir.types.type
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.Name
import org.jetbrains.kotlin.name.StandardClassIds
import org.jetbrains.kotlin.util.OperatorNameConventions
import remex.compiler.KotlinBuiltins
import remex.compiler.Kotlinx
import remex.compiler.Remex
import remex.compiler.fir.service.compositeMapper
import remex.compiler.fir.service.isModel
import remex.compiler.fir.service.mapsInCallbacks

///////////////////////////////////////////////////////////////////////////
// Model
///////////////////////////////////////////////////////////////////////////

/**
 * The twin of a model, its `Reference`, whose fields are references. A program builds it and
 * reads it, and its companion adapts the model both ways.
 *
 * It may hold flows, flow collectors, callbacks and handles. Where a model that holds one may be
 * used is checked where it is used.
 */
internal data object ModelTwin : Twin(
    annotation = Remex.Annotation.Model.classId,
    predicate = Remex.Annotation.Model.predicate,
    parentPredicate = Remex.Annotation.Model.parentPredicate
) {

    override val isConstructible: Boolean
        get() = true

    // A callback of the client, which the server calls back. Its values leave the server like an
    // output, and its result comes in like an input. A nullable one sits behind its presence.
    // One taking or giving a value of a type parameter has the Kotlin type of its argument.
    override fun callback(
        type: ConeClassLikeType,
        session: FirSession,
        parameters: TypeParameters
    ): TwinField {
        val arguments = type.typeArguments.map { it.type ?: return Unsupported }
        val result = arguments.last()
        val unit = (result as? ConeClassLikeType)?.lookupTag?.classId == StandardClassIds.Unit
        val values = arguments.dropLast(1)

        fun ConeKotlinType.crosses(): Boolean =
            isTypeParameter(this, session, parameters) || crossesCallbacks(session)

        if (!values.all { it.crosses() } || !unit && !result.crosses()) {
            return Unsupported
        }

        val kotlinTypes = arguments.map { parameters.kotlinType(it, session) }
        val function = type.lookupTag.classId.constructClassLikeType(kotlinTypes.toTypedArray())
        val callback = Remex.Reference.clientCallback.constructClassLikeType(arrayOf(function))

        if (!type.isMarkedNullable) {
            return TwinField.Mapped(callback)
        }

        val optional = Remex.Reference.optional.constructClassLikeType(arrayOf(callback))
        return TwinField.Mapped(optional)
    }

    // A flow and a flow collector, each of the twin of its elements.
    override fun stream(
        type: ConeClassLikeType,
        argument: ConeTypeProjection,
        session: FirSession,
        parameters: TypeParameters
    ): TwinField {
        val wrapper = when (type.classId) {
            Kotlinx.Coroutines.Flow.flow -> Remex.Reference.flow
            Kotlinx.Coroutines.Flow.flowCollector -> Remex.Reference.flowCollector
            else -> return super.stream(type, argument, session, parameters)
        }

        val element = element(argument, session, parameters)

        if (element !is Mapped) {
            return element
        }

        return TwinField.Mapped(wrapper.constructClassLikeType(arrayOf(element.type)))
    }
}

///////////////////////////////////////////////////////////////////////////
// Fault
///////////////////////////////////////////////////////////////////////////

/**
 * A fault model. It may be abstract, as a group that programs catch but never create.
 * The server sends a concrete one and the client sends it back for its failing streams, so it
 * crosses both ways. The models that it holds do too.
 */
internal data object FaultTwin : Twin(
    annotation = Remex.Annotation.Fault.classId,
    predicate = Remex.Annotation.Fault.predicate,
    parentPredicate = Remex.Annotation.Fault.parentPredicate
)

///////////////////////////////////////////////////////////////////////////
// Descriptor
///////////////////////////////////////////////////////////////////////////

/**
 * TwinDescriptor<Twin>, which the companion of a model implements, and the adapter of a generic
 * one. A sealed model has no twin to describe.
 */
internal fun descriptorSupertype(twin: ConeClassLikeType): ConeClassLikeType =
    Remex.Adapter.TwinDescriptor.classId.constructClassLikeType(arrayOf(twin))

/**
 * fields(scope: FieldScope, twin: Twin?): Twin, the single walk of a twin.
 */
internal fun fieldsFunction(twin: ConeClassLikeType): TwinFunction {
    val scope = Remex.Adapter.TwinDescriptor.fieldScope.constructClassLikeType()

    val nullable = twin.lookupTag.classId.constructClassLikeType(
        typeArguments = twin.typeArguments,
        isMarkedNullable = true
    )

    return TwinFunction(
        name = Remex.Adapter.TwinDescriptor.fields,
        receiver = null,
        returnType = twin,
        parameters = mapOf(
            Remex.Adapter.TwinDescriptor.scope to scope,
            Remex.Adapter.TwinDescriptor.twin to nullable
        )
    )
}

/**
 * equals(other: Any?): Boolean and hashCode(): Int of the adapter of a generic model, which
 * compare the adapters of its type arguments. So two adapters of the same types are one key, like
 * the companion of a model that is not generic.
 */
internal fun equalityFunctions(): List<TwinFunction> = listOf(
    TwinFunction(
        name = OperatorNameConventions.EQUALS,
        receiver = null,
        returnType = StandardClassIds.Boolean.constructClassLikeType(),
        parameters = mapOf(
            Name.identifier("other") to
                    StandardClassIds.Any.constructClassLikeType(isMarkedNullable = true)
        )
    ),
    TwinFunction(
        name = OperatorNameConventions.HASH_CODE,
        receiver = null,
        returnType = StandardClassIds.Int.constructClassLikeType()
    )
)

///////////////////////////////////////////////////////////////////////////
// Codec
///////////////////////////////////////////////////////////////////////////

/**
 * LeafReader.read(): Model, LeafWriter.write(value: Model) and Leaves.absent(), the codec of a
 * model. A [sealed] one takes the null in its own leaf, so it overrides the nullable functions
 * too.
 */
internal fun codecFunctions(model: ClassId, sealed: Boolean): List<TwinFunction> {
    val names = Remex.Adapter.LeafCodec
    val type = model.constructClassLikeType()

    val functions = listOf(
        readFunction(type, names.read),
        writeFunction(type, names.write),
        absentFunction(names.absent)
    )

    if (!sealed) {
        return functions
    }

    val nullable = model.constructClassLikeType(isMarkedNullable = true)

    return functions + listOf(
        readFunction(nullable, names.readNullable),
        writeFunction(nullable, names.writeNullable),
        absentFunction(names.absentNullable)
    )
}

/**
 * LeafReader.read(): Model<T>, LeafWriter.write(value: Model<T>) and Leaves.absent(), the codec
 * of the adapter of a generic model, which reads and writes its values through the adapters of
 * its type arguments.
 */
internal fun genericCodecFunctions(model: ConeKotlinType): List<TwinFunction> = listOf(
    readFunction(model, Remex.Adapter.LeafCodec.read),
    writeFunction(model, Remex.Adapter.LeafCodec.write),
    absentFunction(Remex.Adapter.LeafCodec.absent)
)

private fun readFunction(type: ConeKotlinType, name: Name) = TwinFunction(
    name = name,
    receiver = Remex.Adapter.leafReader.constructClassLikeType(),
    returnType = type
)

private fun writeFunction(type: ConeKotlinType, name: Name) = TwinFunction(
    name = name,
    receiver = Remex.Adapter.leafWriter.constructClassLikeType(),
    returnType = StandardClassIds.Unit.constructClassLikeType(),
    parameters = mapOf(Remex.Adapter.LeafCodec.value to type)
)

private fun absentFunction(name: Name) = TwinFunction(
    name = name,
    receiver = Remex.Adapter.leaves.constructClassLikeType(),
    returnType = StandardClassIds.Unit.constructClassLikeType()
)

///////////////////////////////////////////////////////////////////////////
// Callbacks
///////////////////////////////////////////////////////////////////////////

// A value of a callback that the twin carries: a builtin, a model, or a value of a composite that
// the client maps without a service, like an enum.
private fun ConeKotlinType.crossesCallbacks(session: FirSession): Boolean {
    val expanded = fullyExpandedType(session) as? ConeClassLikeType ?: return false
    val classId = expanded.lookupTag.classId
    val plain = expanded.typeArguments.isEmpty()

    val mapped = plain && session.mapsInCallbacks(classId, session.compositeMapper(classId))
    val known = classId in KotlinBuiltins || plain && session.isModel(classId) || mapped

    return known && ModelTwin.field(expanded, session) is TwinField.Mapped
}
