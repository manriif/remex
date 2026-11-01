package shuttle.plugins.compiler.fir.service

import com.squareup.kotlinpoet.FileSpec
import com.squareup.kotlinpoet.FunSpec
import com.squareup.kotlinpoet.KModifier
import com.squareup.kotlinpoet.ParameterSpec
import com.squareup.kotlinpoet.THROWABLE
import com.squareup.kotlinpoet.TypeSpec
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.declarations.primaryConstructorIfAny
import org.jetbrains.kotlin.fir.resolve.providers.symbolProvider
import org.jetbrains.kotlin.fir.symbols.impl.FirClassSymbol
import org.jetbrains.kotlin.name.ClassId

// interface ServerServiceFunctions, with one function per service function and one matcher per
// concrete fault. Functions take the fields of their input model as parameters.
internal class ServerServiceApi(
    private val session: FirSession,
    private val serverService: ClassId,
    private val internal: Boolean,
    private val service: ServiceDescription
) {

    // Null when an input model cannot be read.
    fun file(): FileSpec? {
        val name = ServerServiceNames.functions(serverService)
        val functions = service.functions.map { function(it) ?: return null }

        val type = TypeSpec.interfaceBuilder(name.shortClassName.asString())
            .apply { if (internal) addModifiers(KModifier.INTERNAL) }
            .addFunctions(functions)
            .addFunctions(service.faults.filter { !it.abstract }.map(::matcher))
            .build()

        return FileSpec.builder(name.packageFqName.asString(), name.shortClassName.asString())
            .addType(type)
            .build()
    }

    // fun name(field: Type, ...): Output
    private fun function(function: ServiceFunction): FunSpec? {
        val parameters = parameters(function.input) ?: return null

        return FunSpec.builder(function.name.asString())
            .addModifiers(KModifier.ABSTRACT)
            .apply { if (function.suspend) addModifiers(KModifier.SUSPEND) }
            .addParameters(parameters)
            .returns(function.output.valueTypeName())
            .build()
    }

    // fun fault(throwable: Throwable): Model? = null
    // Optional, it matches nothing until the server service overrides it.
    private fun matcher(fault: ServiceFault): FunSpec =
        FunSpec.builder(fault.name.asString())
            .addParameter(ServerServiceNames.throwable.asString(), THROWABLE)
            .returns(fault.model.className().copy(nullable = true))
            .addStatement("return null")
            .build()

    // A builtin is a single parameter, a model gives its constructor parameters.
    private fun parameters(input: ServiceType): List<ParameterSpec>? = when (input) {
        ServiceType.None -> emptyList()
        is ServiceType.Builtin -> {
            listOf(ParameterSpec(ServerServiceNames.value.asString(), input.value.className()))
        }

        is ServiceType.Model -> {
            val symbol = session.symbolProvider.getClassLikeSymbolByClassId(input.model)
            val constructor = (symbol as? FirClassSymbol<*>)?.primaryConstructorIfAny(session)

            constructor?.valueParameterSymbols?.map { parameter ->
                ParameterSpec(
                    parameter.name.asString(),
                    parameter.resolvedReturnType.typeName(session)
                )
            }
        }
    }
}
