package shuttle.plugins.compiler.fir.service

import com.squareup.kotlinpoet.AnnotationSpec
import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.CodeBlock
import com.squareup.kotlinpoet.ContextParameter
import com.squareup.kotlinpoet.FunSpec
import com.squareup.kotlinpoet.ParameterSpec
import com.squareup.kotlinpoet.ParameterizedTypeName
import com.squareup.kotlinpoet.TypeName

// A program function before its JVM name is known, which overloads with the same erasure need.
internal class ApiProgram(
    val name: String,
    val receiver: ParameterSpec?,
    val parameters: List<ParameterSpec>,
    val returns: TypeName,
    val body: CodeBlock
) {

    val erasure: String
        get() = (listOfNotNull(receiver) + parameters).joinToString(
            prefix = "$name(",
            postfix = ")"
        ) { it.type.erased() }

    fun spec(contexts: List<ContextParameter>, jvmName: String?): FunSpec = FunSpec.builder(name)
        .contextParameters(contexts)
        .apply {
            jvmName?.let {
                addAnnotation(AnnotationSpec.builder(JvmName::class).addMember("%S", it).build())
            }

            receiver?.let { receiver(it.type) }
        }
        .addParameters(parameters)
        .returns(returns)
        .addCode(body)
        .build()
}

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

private fun TypeName.erased(): String = when (this) {
    is ClassName -> canonicalName
    is ParameterizedTypeName -> rawType.canonicalName
    else -> toString()
}
