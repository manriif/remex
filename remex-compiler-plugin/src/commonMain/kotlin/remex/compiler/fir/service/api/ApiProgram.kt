@file:OptIn(ExperimentalKotlinPoetApi::class)

package remex.compiler.fir.service.api

import com.squareup.kotlinpoet.AnnotationSpec
import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.CodeBlock
import com.squareup.kotlinpoet.ContextParameter
import com.squareup.kotlinpoet.Documentable
import com.squareup.kotlinpoet.ExperimentalKotlinPoetApi
import com.squareup.kotlinpoet.FileSpec
import com.squareup.kotlinpoet.FunSpec
import com.squareup.kotlinpoet.KModifier
import com.squareup.kotlinpoet.ParameterSpec
import com.squareup.kotlinpoet.ParameterizedTypeName
import com.squareup.kotlinpoet.PropertySpec
import com.squareup.kotlinpoet.TypeName
import com.squareup.kotlinpoet.TypeVariableName

// A program function before its JVM name is known, which overloads with the same erasure need.
// An extension without parameters is a property, like Int.seconds.
// Contexts replace those of the service, like an inline function's BlockScope<R>.
internal class ApiProgram(
    val name: String,
    val receiver: ParameterSpec?,
    val parameters: List<ParameterSpec>,
    val returns: TypeName,
    val body: CodeBlock,
    val property: Boolean = false,
    val modifiers: List<KModifier> = emptyList(),
    val typeVariables: List<TypeVariableName> = emptyList(),
    val contexts: List<ContextParameter>? = null,
    val setter: CodeBlock? = null,
    val annotations: List<AnnotationSpec> = emptyList(),
    val kdoc: String? = null
) {

    // Like a data class copy, of the parts that change. The class stays plain, since programs
    // key maps by identity.
    fun copy(
        name: String = this.name,
        receiver: ParameterSpec? = this.receiver,
        body: CodeBlock = this.body,
        modifiers: List<KModifier> = this.modifiers,
        contexts: List<ContextParameter>? = this.contexts,
        setter: CodeBlock? = this.setter,
        annotations: List<AnnotationSpec> = this.annotations,
        kdoc: String? = this.kdoc
    ): ApiProgram = ApiProgram(
        name = name,
        receiver = receiver,
        parameters = parameters,
        returns = returns,
        body = body,
        property = property,
        modifiers = modifiers,
        typeVariables = typeVariables,
        contexts = contexts,
        setter = setter,
        annotations = annotations,
        kdoc = kdoc
    )

    val erasure: String
        get() = (listOfNotNull(receiver) + parameters).joinToString(
            prefix = "$name(",
            postfix = ")"
        ) { it.type.erased() }

    fun addTo(file: FileSpec.Builder, contexts: List<ContextParameter>, jvmName: String?) {
        if (property) {
            file.addProperty(propertySpec(contexts, jvmName))
        } else {
            file.addFunction(spec(contexts, jvmName))
        }
    }

    private fun propertySpec(contexts: List<ContextParameter>, jvmName: String?): PropertySpec {
        val getter = FunSpec.getterBuilder()
            .apply { jvmName?.let { addAnnotation(jvmNameAnnotation(it)) } }
            .addCode(body)
            .build()

        return PropertySpec.builder(name, returns)
            .kdoc(kdoc)
            .addAnnotations(annotations)
            .contextParameters(this.contexts ?: contexts)
            .apply { receiver?.let { receiver(it.type) } }
            .getter(getter)
            .apply {
                setter?.let { body ->
                    mutable(true)

                    val setter = FunSpec.setterBuilder()
                        .addParameter(SETTER_VALUE, returns)
                        .addCode(body)
                        .build()

                    setter(setter)
                }
            }
            .build()
    }

    private fun spec(
        contexts: List<ContextParameter>,
        jvmName: String?
    ): FunSpec = FunSpec.builder(name)
        .kdoc(kdoc)
        .addAnnotations(annotations)
        .addModifiers(modifiers)
        .addTypeVariables(typeVariables)
        .contextParameters(this.contexts ?: contexts)
        .apply {
            jvmName?.let { addAnnotation(jvmNameAnnotation(it)) }
            receiver?.let { receiver(it.type) }
        }
        .addParameters(parameters)
        .returns(returns)
        .addCode(body)
        .build()
}

// The parameter of a setter, named like the field of the value it sets.
private const val SETTER_VALUE = "value"

///////////////////////////////////////////////////////////////////////////
// KDoc
///////////////////////////////////////////////////////////////////////////

// The KDoc of the service declaration a generated one calls, written as is.
internal fun <T : Documentable.Builder<T>> T.kdoc(text: String?): T =
    if (text == null) this else addKdoc("%L", text)

///////////////////////////////////////////////////////////////////////////
// JVM names
///////////////////////////////////////////////////////////////////////////

// A JVM name for each program function that shares its erasure with another one.
internal fun List<ApiProgram>.jvmNames(): Map<ApiProgram, String> =
    groupBy { it.erasure }.values
        .filter { it.size > 1 }
        .flatMap { clashing ->
            clashing.mapIndexed { index, program ->
                program to "${program.name}$$index"
            }
        }
        .toMap()

// Like the JVM erases it: a type variable is its first bound, or Any.
private fun TypeName.erased(): String = when (this) {
    is ClassName -> canonicalName
    is ParameterizedTypeName -> rawType.canonicalName
    is TypeVariableName -> bounds.firstOrNull()?.erased() ?: "kotlin.Any"
    else -> toString()
}

// Written as a plain literal. A name and its index hold no quote, and $ before a digit starts no
// template. Escaped like %S does, the template would not be a literal the compiler can read early.
private fun jvmNameAnnotation(name: String): AnnotationSpec =
    AnnotationSpec.builder(JvmName::class).addMember("\"%L\"", name).build()
