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

/**
 * A program function before its JVM name is known, which overloads with the same erasure need.
 * A property of the service is a property, like Int.seconds.
 * Contexts replace those of the service, like an inline function's BlockScope<R>.
 */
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

    /**
     * Like a data class copy, of the parts that change. The class stays plain, since programs
     * key maps by identity.
     */
    fun copy(
        receiver: ParameterSpec? = this.receiver,
        parameters: List<ParameterSpec> = this.parameters,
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

    fun addTo(
        file: FileSpec.Builder,
        contexts: List<ContextParameter>,
        jvmName: String?,
        links: KDocLinks
    ) {
        val own = (parameters.map { it.name } + typeVariables.map { it.name }).toSet()
        val documentation = kdoc?.let { links.rewrite(it, own) }

        if (property) {
            file.addProperty(propertySpec(contexts, jvmName, documentation))
        } else {
            file.addFunction(spec(contexts, jvmName, documentation))
        }
    }

    private fun propertySpec(
        contexts: List<ContextParameter>,
        jvmName: String?,
        documentation: CodeBlock?
    ): PropertySpec {
        val getter = FunSpec.getterBuilder()
            .apply { jvmName?.let { addAnnotation(jvmNameAnnotation(it)) } }
            .addCode(body)
            .build()

        return PropertySpec.builder(name, returns)
            .kdoc(documentation)
            .addAnnotations(annotations)
            .contextParameters(this.contexts ?: contexts)
            .apply { receiver?.let { receiver(it.type) } }
            .getter(getter)
            .apply {
                setter?.let { body ->
                    mutable(true)

                    val setter = FunSpec.setterBuilder()
                        .apply { jvmName?.let { addAnnotation(jvmNameAnnotation("set$it")) } }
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
        jvmName: String?,
        documentation: CodeBlock?
    ): FunSpec = FunSpec.builder(name)
        .kdoc(documentation)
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

/**
 * The KDoc of the service declaration a generated one calls, with its links as [KDocLinks]
 * rewrites them.
 */
internal fun <T : Documentable.Builder<T>> T.kdoc(text: CodeBlock?): T =
    if (text == null) this else addKdoc(text)

/**
 * The KDoc of a model class, split for the declarations that stand for it: its description, then
 * the text of its `@property` and `@param` tags by field. Its other block tags are left out.
 */
internal class ModelKDoc(text: String?) {

    val description: String
    val fields: Map<String, String>

    init {
        val description = mutableListOf<String>()
        val fields = linkedMapOf<String, MutableList<String>>()

        // The lines of the field tag being read, or null once another tag starts.
        @Suppress("CanBeVal") var field: MutableList<String>? = null
        @Suppress("CanBeVal") var tagged = false

        text.orEmpty().lines().forEach { line ->
            val tag = FieldTag.matchEntire(line)

            when {
                tag != null -> {
                    val [name, start] = tag.destructured
                    field = mutableListOf(start).also { fields[name] = it }
                    tagged = true
                }

                line.startsWith("@") -> {
                    field = null
                    tagged = true
                }

                tagged -> field?.add(line)
                else -> description += line
            }
        }

        this.description = description.joinToString("\n").trim()
        this.fields = fields.mapValues { [_, lines] -> lines.joinToString("\n").trim() }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    private companion object {

        val FieldTag = Regex("""@(?:property|param)\s+(\w+)\s*(.*)""")
    }
}

///////////////////////////////////////////////////////////////////////////
// JVM names
///////////////////////////////////////////////////////////////////////////

/**
 * A JVM name for each program function that shares its erasure with another one.
 */
internal fun List<ApiProgram>.jvmNames(): Map<ApiProgram, String> =
    jvmNames(ApiProgram::erasure, ApiProgram::name)

/**
 * The direct calls, each with a JVM name when it shares its erasure with another one, like those
 * of a member that two resources inherit, which only the marker of their receiver tells apart.
 */
internal fun List<FunSpec>.jvmNamed(): List<FunSpec> {
    val names = jvmNames(FunSpec::erasure, FunSpec::name)

    return map { function ->
        val name = names[function] ?: return@map function
        function.toBuilder().addAnnotation(jvmNameAnnotation(name)).build()
    }
}

// A JVM name for each element that shares its erasure with another one: its name, then its
// position among them, like read$0 and read$1.
private fun <T> List<T>.jvmNames(erasure: (T) -> String, name: (T) -> String): Map<T, String> =
    groupBy(erasure).values
        .filter { it.size > 1 }
        .flatMap { clashing ->
            clashing.mapIndexed { index, element ->
                element to "${name(element)}$$index"
            }
        }
        .toMap()

private val FunSpec.erasure: String
    get() {
        val types = buildList {
            contextParameters.mapTo(this) { it.type }
            addAll(listOfNotNull(receiverType))
            parameters.mapTo(this) { it.type }
        }

        return types.joinToString(prefix = "$name(", postfix = ")") { it.erased() }
    }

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
