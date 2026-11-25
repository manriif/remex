package shuttle.compiler.fir.service.api

import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.CodeBlock
import com.squareup.kotlinpoet.KModifier
import com.squareup.kotlinpoet.ParameterSpec
import com.squareup.kotlinpoet.ParameterizedTypeName
import com.squareup.kotlinpoet.UNIT
import com.squareup.kotlinpoet.joinToCode
import shuttle.compiler.KotlinBuiltins
import shuttle.compiler.Shuttle
import shuttle.compiler.fir.service.ClientServiceNames

// The Kotlin type of each builtin reference, like Int for IntReference.
private val BuiltinValues: Map<ClassName, ClassName> =
    Shuttle.Reference.builtins.zip(KotlinBuiltins).associate { (reference, value) ->
        reference.className() to value.className()
    }

private val Optional = Shuttle.Reference.optional.className()

// A parameter taking a Kotlin value, and how the program passes it on.
private class ValueParameter(
    val spec: ParameterSpec,
    val argument: CodeBlock,
    val converted: Boolean,
    val required: Boolean
)

// The program again, its builtin parameters taking Kotlin values it passes as literals, like
// JoinToString(","). A call giving none of them stays the program's, so when they are all left
// out by default, the first one is required. A vararg is left to Kotlin, which finds a call
// without elements ambiguous too. Null without a builtin parameter.
internal fun ApiProgram.withValues(): ApiProgram? {
    if (property) {
        return null
    }

    val values = parameters.map(::valueParameter).toMutableList()

    if (values.none { it.converted }) {
        return null
    }

    val distinct = values.any { value ->
        value.converted && (value.required || KModifier.VARARG in value.spec.modifiers)
    }

    if (!distinct) {
        val first = values.indexOfFirst { it.converted }
        values[first] = required(values[first].spec)
    }

    val body = CodeBlock.of(
        "%Lwith(%N) { %L }\n",
        if (returns == UNIT) "" else "return ",
        ClientServiceNames.scopeContext.asString(),
        call(values)
    )

    return ApiProgram(
        name = name,
        receiver = receiver,
        parameters = values.map { it.spec },
        returns = returns,
        body = body,
        modifiers = modifiers,
        typeVariables = typeVariables,
        contexts = contexts,
        annotations = annotations,
        kdoc = kdoc
    )
}

// The program called with the references, those after a vararg passed by name, on the receiver.
private fun ApiProgram.call(values: List<ValueParameter>): CodeBlock {
    val vararg = values.indexOfFirst { KModifier.VARARG in it.spec.modifiers }

    val arguments = values.mapIndexed { index, value ->
        when (vararg) {
            in 0..<index -> CodeBlock.of("%N = %L", value.spec, value.argument)
            else -> value.argument
        }
    }

    val call = CodeBlock.of("%N(%L)", name, arguments.joinToCode())
    return if (receiver != null) CodeBlock.of("this@%N.%L", name, call) else call
}

// An IntReference takes an Int, an optional one an Int?, and a vararg of them Ints. One left out
// by default takes an Int?, null when left out. Any other parameter stays as it is.
private fun valueParameter(parameter: ParameterSpec): ValueParameter {
    val name = parameter.name
    val type = parameter.type
    val defaulted = parameter.defaultValue != null
    val builtin = (type as? ClassName)?.let { BuiltinValues[it.copy(nullable = false)] }

    val optional = (type as? ParameterizedTypeName)
        ?.takeIf { it.rawType == Optional && !it.isNullable }
        ?.let { BuiltinValues[it.typeArguments.single()] }

    // The element of a vararg, an optional one nullable.
    val element = builtin ?: optional?.copy(nullable = true)

    return when {
        KModifier.VARARG in parameter.modifiers && element != null -> {
            val spec = ParameterSpec.builder(name, element, KModifier.VARARG).build()
            val argument = CodeBlock.of("*%N.map { Literal(it) }.toTypedArray()", spec)

            ValueParameter(spec, argument, converted = true, required = false)
        }

        builtin != null && type.isNullable && defaulted -> {
            val spec = ParameterSpec.builder(name, builtin.copy(nullable = true))
                .defaultValue("null")
                .build()

            ValueParameter(
                spec = spec,
                argument = CodeBlock.of("%N?.let { Literal(it) }", spec),
                converted = true,
                required = false
            )
        }

        builtin != null && !type.isNullable -> required(ParameterSpec(name, builtin))

        optional != null && !defaulted -> {
            val spec = ParameterSpec(name, optional.copy(nullable = true))

            ValueParameter(
                spec = spec,
                argument = CodeBlock.of("Literal(%N)", spec),
                converted = true,
                required = true
            )
        }

        else -> ValueParameter(
            spec = parameter,
            argument = CodeBlock.of("%N", parameter),
            converted = false,
            required = !defaulted
        )
    }
}

// A value the program needs, passed as its literal.
private fun required(parameter: ParameterSpec): ValueParameter {
    val spec = ParameterSpec(parameter.name, parameter.type.copy(nullable = false))

    return ValueParameter(
        spec = spec,
        argument = CodeBlock.of("Literal(%N)", spec),
        converted = true,
        required = true
    )
}
