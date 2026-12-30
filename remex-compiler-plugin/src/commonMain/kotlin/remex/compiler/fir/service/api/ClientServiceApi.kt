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

import com.squareup.kotlinpoet.ANY
import com.squareup.kotlinpoet.AnnotationSpec
import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.CodeBlock
import com.squareup.kotlinpoet.ContextParameter
import com.squareup.kotlinpoet.ExperimentalKotlinPoetApi
import com.squareup.kotlinpoet.FileSpec
import com.squareup.kotlinpoet.FunSpec
import com.squareup.kotlinpoet.KModifier
import com.squareup.kotlinpoet.LambdaTypeName
import com.squareup.kotlinpoet.MemberName
import com.squareup.kotlinpoet.NOTHING
import com.squareup.kotlinpoet.ParameterSpec
import com.squareup.kotlinpoet.ParameterizedTypeName
import com.squareup.kotlinpoet.ParameterizedTypeName.Companion.parameterizedBy
import com.squareup.kotlinpoet.PropertySpec
import com.squareup.kotlinpoet.STAR
import com.squareup.kotlinpoet.TypeAliasSpec
import com.squareup.kotlinpoet.TypeName
import com.squareup.kotlinpoet.TypeSpec
import com.squareup.kotlinpoet.TypeVariableName
import com.squareup.kotlinpoet.UNIT
import com.squareup.kotlinpoet.WildcardTypeName.Companion.producerOf
import com.squareup.kotlinpoet.asClassName
import com.squareup.kotlinpoet.joinToCode
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.declarations.hasAnnotation
import org.jetbrains.kotlin.fir.declarations.primaryConstructorIfAny
import org.jetbrains.kotlin.fir.declarations.toAnnotationClassIdSafe
import org.jetbrains.kotlin.fir.expressions.FirLiteralExpression
import org.jetbrains.kotlin.fir.resolve.ScopeSession
import org.jetbrains.kotlin.fir.resolve.fullyExpandedType
import org.jetbrains.kotlin.fir.resolve.lookupSuperTypes
import org.jetbrains.kotlin.fir.resolve.providers.symbolProvider
import org.jetbrains.kotlin.fir.scopes.FirTypeScope
import org.jetbrains.kotlin.fir.scopes.unsubstitutedScope
import org.jetbrains.kotlin.fir.symbols.SymbolInternals
import org.jetbrains.kotlin.fir.symbols.impl.FirClassSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirRegularClassSymbol
import org.jetbrains.kotlin.fir.types.ConeClassLikeType
import org.jetbrains.kotlin.fir.types.ConeKotlinType
import org.jetbrains.kotlin.fir.types.constructClassLikeType
import org.jetbrains.kotlin.fir.types.isSubtypeOf
import org.jetbrains.kotlin.fir.types.type
import org.jetbrains.kotlin.name.CallableId
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.Name
import org.jetbrains.kotlin.name.StandardClassIds
import org.jetbrains.kotlin.resolve.checkers.OptInNames
import remex.compiler.KotlinBuiltins
import remex.compiler.KotlinPair
import remex.compiler.KotlinPrimitiveArrays
import remex.compiler.KotlinTuples
import remex.compiler.Kotlinx
import remex.compiler.Remex
import remex.compiler.fir.adapter.ModelTwin
import remex.compiler.fir.adapter.TwinField
import remex.compiler.fir.heldFields
import remex.compiler.fir.isSealedModel
import remex.compiler.fir.sealedObjectRoot
import remex.compiler.fir.sealedObjects
import remex.compiler.fir.service.ClientServiceNames
import remex.compiler.fir.service.FunctionKind
import remex.compiler.fir.service.InlineType
import remex.compiler.fir.service.InlineValue
import remex.compiler.fir.service.ServiceArguments
import remex.compiler.fir.service.ServiceDescription
import remex.compiler.fir.service.ServiceFault
import remex.compiler.fir.service.ServiceFunction
import remex.compiler.fir.service.ServiceInline
import remex.compiler.fir.service.ServiceLambda
import remex.compiler.fir.service.ServiceNames
import remex.compiler.fir.service.ServiceOutput
import remex.compiler.fir.service.ServiceType
import remex.compiler.fir.service.ServiceValue
import remex.compiler.fir.service.SignatureFunction
import remex.compiler.fir.service.SignatureType
import remex.compiler.fir.service.ancestorMapper
import remex.compiler.fir.service.automaticMapped
import remex.compiler.fir.service.automaticMapper
import remex.compiler.fir.service.deprecation
import remex.compiler.fir.service.holdsHandle
import remex.compiler.fir.service.isEnum
import remex.compiler.fir.service.mapperTransfer
import remex.compiler.fir.service.varargElement
import kotlin.reflect.KClass

internal class ClientServiceApi(
    private val session: FirSession,
    private val clientService: ClassId,
    serviceId: ClassId,
    private val service: ServiceDescription
) {

    private val serviceName = clientService.className()

    private val provider =
        clientService.createNestedClassId(ClientServiceNames.provider).className()

    // A function giving nothing is a statement, written in a block. Any other is an expression,
    // which a condition of a When may hold too.
    private val blockScope = Remex.Client.BlockScope.classId.className().parameterizedBy(STAR)

    private val expressionScope = Remex.Client.ExpressionScope.classId.className()
        .parameterizedBy(STAR)

    private val container = Remex.Client.Service.ServiceContainer.classId.className()
        .parameterizedBy(producerOf(provider))

    // The members keeping the KDoc of the service, compiled in it when it comes from another
    // module, each named after its function.
    private val documentation = documentation(serviceId)

    // The classes that the KDoc of the service may name without their package.
    private val linkable = buildList {
        add(serviceId)
        service.faults.mapTo(this) { it.model }
        addAll(service.resources)
        addAll(service.handles)
        addAll(service.composites.keys)
    }

    // The opt-in markers the service exposes, which generated code uses freely.
    private val exposedOptIns = service.functions.flatMap(::optIns).distinct()

    private val signaturesObject = ClientServiceNames.signatures(clientService)

    // The reference of each argument of a function that takes several, which its program takes.
    // A defaulted one may be left out, so it is nullable and defaults to null. A function that
    // takes a value without reference has no program.
    private val argumentReferences: Map<ServiceFunction, List<ParameterSpec>> = buildMap {
        service.functions.forEach { function ->
            val arguments = function.input as? ServiceArguments ?: return@forEach

            val parameters = arguments.written.map { [name, type] ->
                val reference = function.referenceOf(type) ?: return@forEach

                if (name in arguments.defaults) {
                    ParameterSpec.builder(name.asString(), reference.copy(nullable = true))
                        .defaultValue("null")
                        .build()
                } else {
                    ParameterSpec(name.asString(), reference)
                }
            }

            put(function, parameters)
        }
    }

    // The type the program returns, the block scope of the lambdas of inline functions.
    private val returnType = TypeVariableName("Return")

    private val inlineScope = Remex.Client.BlockScope.classId.className()
        .parameterizedBy(returnType)

    private val inlineExpressionScope = Remex.Client.ExpressionScope.classId.className()
        .parameterizedBy(returnType)

    private val ignorable = AnnotationSpec
        .builder(StandardClassIds.Annotations.IgnorableReturnValue.className())
        .build()

    private val reevaluated = AnnotationSpec
        .builder(Remex.Annotation.Reevaluated.classId.className())
        .build()

    // Enums no composite maps, which cross through EnumMapper.
    private val enums = object {

        operator fun contains(classId: ClassId): Boolean = session.isEnum(classId)
    }

    // The scope of a lambda body, which returns nothing from the program.
    private val lambdaScope = Remex.Client.BlockScope.classId.className()
        .parameterizedBy(NOTHING)

    /**
     * The service API for regular code, and the DSL for programs in a dsl subpackage.
     * Apart, a fault property never conflicts with the fault class it is named after.
     * The interface of the inline functions the client service writes comes from FIR.
     */
    fun files(): List<FileSpec> {
        val programs = programs()

        return listOf(api(programs), dsl(programs))
    }

    // The programs of the DSL, and those among them that take their receiver in context.
    private class Programs(val all: List<ApiProgram>, val receivers: List<ApiProgram>) {

        // What a member of the service is named among the programs, like Open for open.
        fun names(): Map<String, String> = all.map { it.name }
            .associateBy { it.replaceFirstChar(Char::lowercaseChar) }
            .filter { [member, program] -> member != program }
    }

    // The direct calls. A function passing a handle, which never leaves the server, is only
    // called by programs, like one taking lambdas, which only programs write, one called on an
    // object with a member of its name, like Clock.System.now, which the member would shadow,
    // and one marked program-only. A resource is the receiver of the members that it inherits
    // from a handle marker, like in programs.
    private fun api(programs: Programs): FileSpec {
        // Generated code may use what the service deprecates or marks for opt-in, the
        // declarations exposing it carry the deprecation and the marker instead.
        // The adapter of a callback casts each value that the server gives it.
        val callbacks = service.functions.any { it.signature.callbacks.isNotEmpty() }
        val suppressed = listOfNotNull("DEPRECATION", "UNCHECKED_CAST".takeIf { callbacks })

        val file = FileSpec.builder(
            clientService.packageFqName.asString(),
            "${clientService.shortClassName}Api"
        ).addAnnotation(
            AnnotationSpec.builder(Suppress::class).useSiteTarget(FILE)
                .apply { suppressed.forEach { addMember("%S", it) } }
                .build()
        )

        val functions = service.functions.filter { it.isDirect() }
        val inherited = inheritedFunctions()
        val signatures = signatures(inherited.map { it.first }.distinct())

        // A flow function calls the generated API helper, a generic one the generic adapters, an
        // inherited one the helper of its invocable, and the signatures build adapters.
        val helpers = signatures != null ||
                inherited.isNotEmpty() ||
                functions.any { it.flow || it.signature.typeParameters.isNotEmpty() }

        optIn(helpers)?.let(file::addAnnotation)

        val calls = functions.map { it to null } + inherited

        val undocumented = calls.mapNotNull { [function, resource] ->
            direct(function, resource)?.let { function to it }
        }

        // A member without a direct call is linked to its program, by the full name of it.
        val dslPackage = ClientServiceNames.dsl(clientService)
        val names = undocumented.map { [_, direct] -> direct.name }.toSet()

        val links = KDocLinks(
            callables = programs.names().mapValues { [_, program] -> "$dslPackage.$program" },
            classes = ::linkedClass
        )

        val directs = undocumented.map { [function, direct] ->
            val own = names + direct.parameters.map { it.name }

            val kdoc = kdoc(ServiceNames.documented(function.name, function.key))
                ?.let { links.rewrite(it, own) }

            direct.toBuilder().addAnnotations(annotations(function)).kdoc(kdoc).build()
        }

        directs.jvmNamed().forEach(file::addFunction)
        signatures?.let(file::addType)

        return file.build()
    }

    // Whether regular code calls the function. An [inherited] one is called on a resource, which
    // crosses where the function takes the handle.
    private fun ServiceFunction.isDirect(inherited: Boolean = false): Boolean =
        !holdsHandle(inherited) &&
                !signature.programOnly &&
                signature.lambdas.isEmpty() &&
                !isShadowed() &&
                crosses()

    // The members that a resource inherits from a handle marker it extends, each with the
    // resource, like inheritedPrograms gives them to programs. The member of the nearest marker
    // wins, and one the resource declares itself wins over them all, like an override. The
    // members of a program-only resource stay with programs.
    private fun inheritedFunctions(): List<Pair<ServiceFunction, ClassId>> {
        fun ServiceFunction.overload() =
            Triple(name, signature.setter, signature.parameters.map { it.second.canonical })

        fun membersOf(marker: ClassId) = service.functions.filter { function ->
            function.signature.receiver?.takeIf { !it.nullable }?.classId == marker
        }

        return service.resources.filter { !it.isProgramOnly() }.flatMap { resource ->
            val own = membersOf(resource).map { it.overload() }

            handleParents(resource).flatMap(::membersOf)
                .distinctBy { it.overload() }
                .filter { it.overload() !in own && it.isDirect(inherited = true) }
                .map { it to resource }
        }
    }

    private fun ClassId.isProgramOnly(): Boolean = session.symbolProvider
        .getClassLikeSymbolByClassId(this)
        ?.hasAnnotation(Remex.Annotation.ProgramOnly.classId, session) == true

    // The receiver comes first in the input. A resource stands for it in an [inherited] function,
    // so only what else the function passes counts there.
    private fun ServiceFunction.holdsHandle(inherited: Boolean): Boolean {
        val input = when (val input = input) {
            is ServiceArguments -> {
                input.fields.drop(if (inherited) 1 else 0).any { it.second.holdsHandle(session) }
            }

            is ServiceType -> !inherited && input.holdsHandle(session)
        }

        val output = when (val output = output) {
            is ServiceValue -> output.type.holdsHandle(session)
            is ServiceType -> output.holdsHandle(session)
        }

        return input || output
    }

    ///////////////////////////////////////////////////////////////////////////
    // Signatures
    ///////////////////////////////////////////////////////////////////////////

    // The adapter that a function crosses its arguments or its value through, kept under its
    // name in the signatures object.
    private class SignatureAdapter(val name: Name, val type: TypeName, val code: CodeBlock)

    // internal object ServiceSignatures {
    //     val name3Input: ArgumentsAdapter = ArgumentsAdapter(String.adapter, Int.adapter)
    //     val name3Output: Adapter<Int?, OptionalReference<IntReference>> = Int.adapter.nullable
    // }
    // What the functions of the service body cross through when they take more than one plain
    // value, or give no single plain type. A generic function has a function there, which takes
    // the adapters of its type arguments. An [inherited] function has a second input there, for
    // the resource that is its receiver. Null without any.
    private fun signatures(inherited: List<ServiceFunction>): TypeSpec? {
        val type = TypeSpec.objectBuilder(signaturesObject.className())
            .addModifiers(KModifier.INTERNAL)

        var empty = true

        service.functions.forEach { function ->
            val adapters = listOfNotNull(
                function.inputAdapter(),
                function.outputAdapter(),
                function.takeIf { it in inherited }?.inputAdapter(inherited = true)
            )

            adapters.forEach { adapter ->
                function.declare(adapter, type)
                empty = false
            }
        }

        return type.build().takeIf { !empty }
    }

    private fun ServiceFunction.declare(adapter: SignatureAdapter, owner: TypeSpec.Builder) {
        val name = adapter.name.asString()

        if (signature.typeParameters.isEmpty()) {
            owner.addProperty(
                PropertySpec.builder(name, adapter.type).initializer(adapter.code).build()
            )

            return
        }

        owner.addFunction(
            FunSpec.builder(name)
                .addTypeVariables(typeVariables())
                .addParameters(adapterParameters())
                .returns(adapter.type)
                .addStatement("return %L", adapter.code)
                .build()
        )
    }

    // ArgumentsAdapter(adapters), the adapter of the type of each parameter. One with a default
    // may be left out, so it crosses nullable, and a nullable one behind its presence, through
    // DefaultedAdapter(adapter), like the server reads it. Null when an adapter cannot be written.
    // The receiver comes first. In the input of an [inherited] function, it has the adapter of a
    // resource of its handle marker, which the handle of any resource that extends it fits.
    private fun ServiceFunction.inputAdapter(inherited: Boolean = false): SignatureAdapter? {
        val arguments = input as? ServiceArguments ?: return null
        val defaultedAdapter = Remex.Adapter.defaultedAdapter.className()

        val parameters = arguments.written.mapIndexed { index, [name, type] ->
            val defaulted = name in arguments.defaults

            val adapter = when {
                inherited && index == 0 -> resourceAdapter(type.classId)
                else -> adapterOf(type.nullableIf(defaulted)) ?: return null
            }

            if (defaulted && type.nullable) {
                CodeBlock.of("%T(%L)", defaultedAdapter, adapter)
            } else {
                adapter
            }
        }

        val adapter = Remex.Adapter.argumentsAdapter.className()
        val signature = if (inherited) inheritedSignature else inputSignature

        return SignatureAdapter(
            name = signature.callableName,
            type = adapter,
            code = CodeBlock.of("%T(%L)", adapter, parameters.joinToCode())
        )
    }

    // The adapter of the declared type of a value. Null when it cannot be written, or when the
    // value has no reference.
    private fun ServiceFunction.outputAdapter(): SignatureAdapter? {
        if (output !is ServiceValue) {
            return null
        }

        val type = signature.output
        val reference = referenceOf(type) ?: return null
        val adapter = Remex.Adapter.adapter.className()

        return SignatureAdapter(
            name = outputSignature.callableName,
            type = adapter.parameterizedBy(type.valueTypeName(), reference),
            code = adapterOf(type) ?: return null
        )
    }

    // Signatures.name3Input, or Signatures.name3Input(t) for a generic function, which builds it
    // from the adapters of its type arguments.
    private fun ServiceFunction.signatureAdapter(adapter: CallableId): CodeBlock {
        val name = adapter.callableName.asString()

        val owner = signaturesObject.className()

        if (signature.typeParameters.isEmpty()) {
            return CodeBlock.of("%T.%N", owner, name)
        }

        val adapters = signature.typeParameters.map { CodeBlock.of("%N", adapterName(it.name)) }
        return CodeBlock.of("%T.%N(%L)", owner, name, adapters.joinToCode())
    }

    // Signatures.name3Input(references), the arguments of a call in a program.
    private fun ServiceFunction.arguments(references: List<CodeBlock>): CodeBlock =
        CodeBlock.of("%L(%L)", signatureAdapter(inputSignature), references.joinToCode())

    private val ServiceFunction.inputSignature: CallableId
        get() = ClientServiceNames.signatureInput(signaturesObject, name, key)

    private val ServiceFunction.outputSignature: CallableId
        get() = ClientServiceNames.signatureOutput(signaturesObject, name, key)

    private val ServiceFunction.inheritedSignature: CallableId
        get() = ClientServiceNames.signatureInherited(signaturesObject, name, key)

    // Whether the adapters that the function crosses through can be written. One of a composite
    // whose mapper is unreadable cannot, so the function has neither a direct call nor a program.
    private fun ServiceFunction.crosses(): Boolean =
        (input !is ServiceArguments || inputAdapter() != null) &&
                (output !is ServiceValue || outputAdapter() != null)

    // arrayOf<Any?>(values), the arguments of a direct call in the order of the parameters.
    private fun directArguments(values: List<CodeBlock>): CodeBlock =
        CodeBlock.of("arrayOf<%T>(%L)", ANY.copy(nullable = true), values.joinToCode())

    // The adapter of a value that the function takes or gives, built for a generic function from
    // the adapters of its type arguments. A handle crosses, since programs pass it.
    private fun ServiceFunction.adapterOf(type: SignatureType): CodeBlock? =
        exportAdapter(type, handles = true, function = this)

    // The reference that a program holds a value of the type as. Null when it has none.
    private fun ServiceFunction.referenceOf(type: SignatureType): TypeName? {
        if (type.holdsTypeParameter) {
            return programType(type)
        }

        val field = ModelTwin.field(type.wire(), session) as? TwinField.Mapped
        return field?.type?.typeName(session)
    }

    // A parameter of a direct call. A defaulted one defaults to the function computing it, like
    // Service.Defaults.name3Parameter(receiver, other), or name3Parameter<T>(first) when generic.
    private fun ServiceArguments.parameter(name: Name, type: TypeName): ParameterSpec {
        val default = defaults[name] ?: return ParameterSpec(name.asString(), type)
        val function = default.function
        val arguments = default.parameters.map { CodeBlock.of("%N", it.asString()) }.joinToCode()

        val typeArguments = default.typeParameters.takeIf { it.isNotEmpty() }
            ?.map { CodeBlock.of("%T", TypeVariableName(it.asString())) }
            ?.joinToCode(prefix = "<", suffix = ">")
            ?: CodeBlock.of("")

        return ParameterSpec.builder(name.asString(), type)
            .defaultValue(
                "%T.%N%L(%L)",
                function.classId!!.className(),
                function.callableName.asString(),
                typeArguments,
                arguments
            )
            .build()
    }

    // Every program of the DSL, with the KDoc of the member of the service that it calls.
    private fun programs(): Programs {
        val functionPrograms = service.functions.filter { it.crosses() }.flatMap { function ->
            val kdoc = kdoc(ServiceNames.documented(function.name, function.key))
            val annotations = annotations(function)

            // A program keeps the annotations of its own, like @Suspending.
            programs(function).map { program ->
                program.copy(annotations = program.annotations + annotations, kdoc = kdoc)
            }
        }

        val inherited = inheritedPrograms(functionPrograms)
        val receivers = receiverPrograms(functionPrograms)

        val inlines = service.inlines.mapNotNull { inline ->
            val kdoc = kdoc(ServiceNames.documented(inline.name, inline.key))
            inline(inline)?.copy(kdoc = kdoc)
        }

        // The stdlib takes Kotlin values too, like JoinToString(",").
        val valued = when (clientService) {
            Remex.Client.Stdlib.clientService -> {
                (functionPrograms + inlines).mapNotNull { it.withValues() }
            }

            else -> emptyList()
        }

        val arrays = (functionPrograms + inlines).mapNotNull { it.withArray() }

        val programs = buildList {
            addAll(functionPrograms)
            addAll(inherited)
            addAll(receivers)
            addAll(inlines)
            addAll(valued)
            addAll(arrays)
        }

        return Programs(programs, receivers)
    }

    // The program functions, fault properties and throw factories.
    private fun dsl(programs: Programs): FileSpec {
        val file = FileSpec.builder(
            ClientServiceNames.dsl(clientService).asString(),
            "${clientService.shortClassName}Dsl"
        ).addAnnotation(
            AnnotationSpec.builder(Suppress::class).useSiteTarget(FILE)
                .addMember("%S", "FunctionName")
                .addMember("%S", "DEPRECATION")
                .build()
        )

        optIn(helpers = true)?.let(file::addAnnotation)

        // A context variant compiles like the extension it calls, its context then its receiver.
        val jvmNames = programs.all.jvmNames() +
                programs.receivers.associateWith { "${it.name}_receiver" }

        val links = KDocLinks(programs.names(), ::linkedClass)

        programs.all.forEach { it.addTo(file, contexts(it.scope), jvmNames[it], links) }

        service.faults.forEachIndexed { index, fault ->
            file.addProperty(fault(fault, index))
        }

        service.faults.forEachIndexed { index, fault ->
            throwable(fault, index)?.let(file::addFunction)
        }

        service.declaredComposites.forEach { [type, mapper] ->
            val reference = compositeReference(type)

            val aliased = ServiceType.Composite(type, mapper).programOutput()
            file.addTypeAlias(compositeAlias(reference, aliased, type, mapper))

            val transfer = mapper.mapperTransfer(session) ?: return@forEach
            val mapperCode = CodeBlock.of("%T", mapper.className())

            literals(type, mapperCode, transfer, reference).forEach(file::addFunction)

            // A hierarchy of objects keeps its narrowing, compared through its mapper.
            if (session.sealedObjects(type) != null) {
                sealedObjects(file, type, mapped = true)
            } else {
                file.addFunction(compositeWhen(type, reference))
            }
        }

        // A subtype of a composite crosses through its mapper, checked when unmapped. Its
        // reference is one of the composite, so it fills what takes the composite.
        compositeSubtypes.forEach { type ->
            val mapper = subtypeMapper(type) ?: return@forEach
            val reference = compositeReference(type)
            val mapped = session.automaticMapped(type, mapper)

            val aliased = ServiceType.Composite(type, mapper, mapped).programOutput()
            file.addTypeAlias(compositeAlias(reference, aliased, type, mapper))

            val transfer = mapper.mapperTransfer(session) ?: return@forEach
            val mapperCode = mapperCode(type, mapper)

            literals(type, mapperCode, transfer, reference).forEach(file::addFunction)
        }

        sealedObjectTypes.forEach { sealedObjects(file, it, mapped = false) }

        return file.build()
    }

    ///////////////////////////////////////////////////////////////////////////
    // Direct
    ///////////////////////////////////////////////////////////////////////////

    // suspend fun ServiceContainer<out Provider>.name(input: Input): Output
    // A function of the service body takes its parameters, and its receiver first, in the order
    // its arguments cross. The call runs in the calling coroutine.
    // fun ServiceContainer<out Provider>.name(parameters): Flow<Element> for a flow function:
    // each collection runs one invocation, which emits into the collector its input ends with.
    // A generic function takes the adapters of its type arguments first, like
    // name(t: Adapter<T, TReference>, value: T), and makes its invocable of them at each call.
    // The [resource] that inherits the function is its receiver.
    private fun direct(function: ServiceFunction, resource: ClassId?): FunSpec? {
        val signature = function.signature
        val generic = signature.typeParameters.isNotEmpty()

        if (generic && !function.takesAdapters) {
            return null
        }

        val adapters = if (generic) function.invocableAdapters() ?: return null else null
        val arguments = function.input as? ServiceArguments
        val collector = ServiceNames.collector.asString().takeIf { function.flow }

        val passed = function.directValues(resource).map { [name, type] ->
            val typeName = type.valueTypeName()
            val parameter = arguments?.parameter(name, typeName)

            function.direct(parameter ?: ParameterSpec(name.asString(), typeName))
        }

        val values = passed.map { it.second } +
                listOfNotNull(collector?.let { CodeBlock.of("%N", it) })

        val argument = when {
            arguments != null -> directArguments(values)
            else -> values.singleOrNull() ?: CodeBlock.of("Unit")
        }

        val inherited = if (resource == null) null else function.inheritedAdapter() ?: return null
        val call = directCall(function, argument, adapters, inherited)

        // A setter is named like Kotlin's, setName.
        val name = if (signature.setter) {
            "set${function.name.asString().replaceFirstChar(Char::uppercaseChar)}"
        } else {
            function.name.asString()
        }

        val direct = FunSpec.builder(name)
            .addTypeVariables(function.typeVariables())
            .directReceiver(function)
            .addParameters(function.adapterParameters() + passed.map { it.first })

        if (collector != null) {
            val element = signature.output.arguments.single().valueTypeName()
            val invocationFlow = Remex.Client.Stream.invocationFlow

            val flow = MemberName(
                invocationFlow.packageName.asString(),
                invocationFlow.callableName.asString()
            )

            return direct.returns(Kotlinx.Coroutines.Flow.flow.className().parameterizedBy(element))
                .addStatement("return %M { %N -> %L }", flow, collector, call)
                .build()
        }

        direct.addModifiers(KModifier.SUSPEND)

        if (function.output == ServiceType.None) {
            return direct.addStatement("%L", call).build()
        }

        return direct.returns(signature.output.valueTypeName())
            .addStatement("return %L", call)
            .build()
    }

    // What a direct call takes: its receiver first, unless it is an object, then its parameters.
    // The [resource] that inherits the function is its receiver.
    private fun ServiceFunction.directValues(
        resource: ClassId?
    ): List<Pair<Name, SignatureType>> {
        val inheritor = resource?.let { SignatureType(it, nullable = false, emptyList()) }
        val receiver = inheritor ?: signature.receiver?.takeIf { objectReceiver == null }

        return listOfNotNull(receiver?.let { ServiceNames.receiver to it }) + signature.values
    }

    // The input adapter of an inherited function: the one of its arguments, or the one of the
    // resource when the function takes nothing else.
    private fun ServiceFunction.inheritedAdapter(): CodeBlock? = when (input) {
        is ServiceArguments -> signatureAdapter(inheritedSignature)
        is ServiceType -> signature.receiver?.let { resourceAdapter(it.classId) }
    }

    // A vararg parameter takes its elements, like Kotlin's. The input holds their array, copied
    // from an Array<out T>, the type of the vararg of an Array. A generic function takes the
    // array itself, since only a reified type makes an array of its elements.
    private fun ServiceFunction.direct(parameter: ParameterSpec): Pair<ParameterSpec, CodeBlock> {
        val vararg = varargElement(parameter).takeIf { signature.typeParameters.isEmpty() }
            ?: return parameter to CodeBlock.of("%N", parameter)

        val elements = ParameterSpec.builder(parameter.name, vararg, KModifier.VARARG).build()

        val argument = if (parameter.type is ParameterizedTypeName) {
            CodeBlock.of("arrayOf(*%N)", elements)
        } else {
            CodeBlock.of("%N", elements)
        }

        return elements to argument
    }

    // The type of the elements of the vararg parameter: the argument of its Array, or the builtin
    // of its primitive array. Null for any other parameter.
    private fun ServiceFunction.varargElement(parameter: ParameterSpec): TypeName? {
        val vararg = signature.vararg?.takeIf { it.asString() == parameter.name } ?: return null
        val type = signature.parameters.first { it.first == vararg }.second

        return when (val typeName = parameter.type) {
            is ParameterizedTypeName -> typeName.typeArguments.single()
            else -> KotlinPrimitiveArrays[type.classId]?.className()
        }
    }

    // services[ClientService].name$key(argument), or container.services for a function called on
    // an object. A generic function first makes its invocable of the [adapters] of its type
    // arguments, like name$key.invocable(adapters)(argument). A function that a resource inherits
    // is called through the [inherited] adapter of its input, like
    // name$key.inherited(adapter)(argument).
    private fun directCall(
        function: ServiceFunction,
        argument: CodeBlock,
        adapters: CodeBlock?,
        inherited: CodeBlock?
    ): CodeBlock {
        val services = if (function.objectReceiver == null) {
            CodeBlock.of("services")
        } else {
            CodeBlock.of("%N.services", ClientServiceNames.container.asString())
        }

        val property = ClientServiceNames.property(function.name, function.key).asString()
        val registered = CodeBlock.of("%L[%T].%N", services, serviceName, property)

        val invocable = if (adapters == null) {
            registered
        } else {
            val generic = Remex.Client.GenericFunction.invocable.asString()
            CodeBlock.of("%L.%N(%L)", registered, generic, adapters)
        }

        if (inherited == null) {
            return CodeBlock.of("%L(%L)", invocable, argument)
        }

        val callable = Remex.Client.InheritedFunction.inherited
        val helper = MemberName(callable.packageName.asString(), callable.callableName.asString())

        return CodeBlock.of("%L.%M(%L)(%L)", invocable, helper, inherited, argument)
    }

    // The container is the receiver. A function called on an object has the object instead, the
    // container as context, like SQLite.open(name) in context(client), so the object only names it.
    private fun FunSpec.Builder.directReceiver(function: ServiceFunction): FunSpec.Builder {
        val namespace = function.objectReceiver ?: return receiver(container)
        val context = ContextParameter(ClientServiceNames.container.asString(), container)

        return contextParameters(listOf(context)).receiver(namespace.className())
    }

    // Whether its object has a member of its name, which a direct call on the object would call.
    @OptIn(SymbolInternals::class)
    private fun ServiceFunction.isShadowed(): Boolean {
        val namespace = objectReceiver ?: return false
        val symbol = session.symbolProvider.getClassLikeSymbolByClassId(namespace)
        val owner = (symbol as? FirClassSymbol<*>)?.fir ?: return false
        val scope = owner.unsubstitutedScope(session, ScopeSession(), false, null)
        var shadowed = false

        scope.processFunctionsByName(name) { shadowed = true }
        scope.processPropertiesByName(name) { shadowed = true }

        return shadowed
    }

    ///////////////////////////////////////////////////////////////////////////
    // Programs
    ///////////////////////////////////////////////////////////////////////////

    // The program functions of a service function. The setter of a var has none of its own: the
    // property of its getter takes its body, like a Kotlin var.
    private fun programs(function: ServiceFunction): List<ApiProgram> {
        if (function.signature.setter) {
            return emptyList()
        }

        val setter = service.functions.firstOrNull { other ->
            other.signature.setter &&
                    other.name == function.name &&
                    other.signature.receiver?.canonical == function.signature.receiver?.canonical
        }

        val setterBody = setter?.let { accessPrograms(it).singleOrNull()?.body }

        return accessPrograms(function).map { program ->
            val body = setterBody?.takeIf { program.property }
            if (body != null) program.copy(setter = body) else program
        }
    }

    // The arguments of a function are the parameters of its program.
    // An extension takes the first one as receiver, an object input is only the receiver.
    // A function called on an object, a factory on its composite's companion included, takes
    // every input as a parameter.
    // A generic function takes the adapters of its type arguments first, like
    // fun <T, TReference : Reference> Name(t: Adapter<T, TReference>, value: TReference).
    private fun accessPrograms(function: ServiceFunction): List<ApiProgram> {
        val generic = function.signature.typeParameters.isNotEmpty()

        if (generic && (!function.takesAdapters || function.operator)) {
            return emptyList()
        }

        if (function.operator) {
            return operatorPrograms(function)
        }

        if (function.flow) {
            return flowPrograms(function)
        }

        val adapters = if (generic) function.invocableAdapters() ?: return emptyList() else null
        val name = ClientServiceNames.program(function.name).asString()
        val property = ClientServiceNames.property(function.name, function.key).asString()
        val self = CodeBlock.of("this@%N", name)
        val returns = programReturn(function) ?: return emptyList()

        val lambdas = function.signature.lambdas.map { lambda ->
            programLambda(lambda) { function.typeArgument(it) } ?: return emptyList()
        }

        fun program(
            receiver: ParameterSpec?,
            parameters: List<ParameterSpec>,
            argument: CodeBlock?
        ) = ApiProgram(
            name = name,
            receiver = receiver,
            parameters = buildList {
                addAll(function.adapterParameters())
                addAll(parameters)
                lambdas.mapTo(this) { it.first }
            },
            returns = returns,
            body = programBody(
                property = property,
                argument = argument,
                output = function.output,
                lambdas = lambdas.map { it.second },
                adapters = adapters
            ),
            property = function.kind == FunctionKind.Property,
            modifiers = listOfNotNull(
                KModifier.INFIX.takeIf {
                    function.signature.infix && receiver != null && parameters.size == 1 &&
                        lambdas.isEmpty() && !generic
                }
            ),
            typeVariables = function.typeVariables(),
            annotations = listOfNotNull(suspending(function))
        )

        val objectReceiver = function.objectReceiver

        if (objectReceiver != null) {
            val receiver = ParameterSpec.unnamed(objectReceiver.className())
            return parameterPrograms(function, receiver, ::program)
        }

        // A regular function takes its input as a parameter, like sqrt(value).
        if (function.kind == FunctionKind.Regular && function.input !is ServiceArguments) {
            return parameterPrograms(function, receiver = null, program = ::program)
        }

        return when (val input = function.input) {
            ServiceType.None -> listOf(program(null, emptyList(), null))

            is ServiceType -> listOf(
                program(ParameterSpec.unnamed(input.programOutput()), emptyList(), self)
            )

            is ServiceArguments -> {
                val references = argumentReferences[function] ?: return emptyList()

                // An extension or a property is called on the first argument, its receiver.
                val called = function.kind == FunctionKind.Extension ||
                        function.kind == FunctionKind.Property

                val receiver = references.firstOrNull()?.takeIf { called }
                val passed = references.drop(if (receiver != null) 1 else 0)
                    .map { function.programParameter(it) }

                val arguments = listOfNotNull(receiver?.let { self }) + passed.map { it.second }

                val flattened = program(
                    receiver = receiver?.let { ParameterSpec.unnamed(it.type) },
                    parameters = passed.map { it.first },
                    argument = function.arguments(arguments)
                )

                listOf(flattened)
            }
        }
    }

    // The members a resource inherits from a handle marker it extends, like Buffer from
    // ReadableBuffer, called on its handle: buffer.ReadBytes() is buffer.AsHandle().ReadBytes().
    // The member of the nearest marker wins, and one the resource declares itself wins over them
    // all, like an override.
    private fun inheritedPrograms(programs: List<ApiProgram>): List<ApiProgram> {
        val handle = Remex.Reference.handle.className()
        val resource = Remex.Reference.resource.className()

        fun ApiProgram.on(wrapper: ClassName): TypeName? {
            val type = receiver?.type as? ParameterizedTypeName ?: return null
            return type.typeArguments.singleOrNull()?.takeIf { type.rawType == wrapper }
        }

        fun ApiProgram.signature() = name to parameters.map { it.type }

        return service.resources.flatMap { marker ->
            val markerType = marker.className()
            val own = programs.filter { it.on(resource) == markerType }.map { it.signature() }

            val inherited = handleParents(marker).map { it.className() }.flatMap { parent ->
                programs.filter { it.on(handle) == parent }.map { it to parent }
            }

            inherited.distinctBy { [program, _] -> program.signature() }
                .filter { [program, _] -> program.signature() !in own }
                .map { [program, parent] ->
                    program.inheritedBy(resource.parameterizedBy(markerType), parent)
                }
        }
    }

    // The members of a marker some lambda takes as receiver, callable through the context its body
    // gets: Index() is receiver.Index(), like a call on the receiver of a Kotlin lambda.
    private fun receiverPrograms(programs: List<ApiProgram>): List<ApiProgram> {
        val markers = service.functions
            .flatMap { it.signature.lambdas }
            .filter { it.second.extension }
            .map { it.second.arguments.first().classId }
            .toSet()

        val references = markers.map { marker ->
            val wrapper = if (marker in service.resources) {
                Remex.Reference.resource
            } else {
                Remex.Reference.handle
            }

            wrapper.className().parameterizedBy(marker.className())
        }

        val receiver = ServiceNames.receiver.asString()

        return programs.filter { it.receiver?.type in references }.map { program ->
            val context = ContextParameter(receiver, program.receiver!!.type)

            // Without receiver, an infix function is no longer one.
            program.calledOn(CodeBlock.of("%N", receiver)).copy(
                receiver = null,
                modifiers = program.modifiers - KModifier.INFIX,
                contexts = contexts(program.scope) + context
            )
        }
    }

    // The handle markers a resource marker extends. A marker extends more of them than each one
    // that it extends, so it comes first, with the members that it declares again.
    private fun handleParents(marker: ClassId): List<ClassId> =
        handleSupertypes(marker).sortedByDescending { handleSupertypes(it).size }

    private fun handleSupertypes(marker: ClassId): List<ClassId> {
        val symbol = session.symbolProvider.getClassLikeSymbolByClassId(marker)
            as? FirClassSymbol<*> ?: return emptyList()

        val supertypes = lookupSuperTypes(symbol, lookupInterfaces = true, deep = true, session)
        return supertypes.map { it.lookupTag.classId }.filter { it in service.handles }
    }

    // AsHandle<Parent>() names the marker that declares the member. Two markers that the resource
    // extends may declare the same one, which a handle of the resource itself could not choose.
    private fun ApiProgram.inheritedBy(receiver: TypeName, parent: TypeName): ApiProgram {
        val callable = Remex.Client.Dsl.Reference.asHandle
        val asHandle = MemberName(callable.packageName.asString(), callable.callableName.asString())
        val handle = CodeBlock.of("%M<%T>()", asHandle, parent)

        return calledOn(handle).copy(receiver = ParameterSpec.unnamed(receiver))
    }

    // A program that passes its call on to the [target], like target.Name(arguments). A property
    // reads target.Name, and its setter sets it.
    private fun ApiProgram.calledOn(target: CodeBlock): ApiProgram {
        val body = if (property) {
            CodeBlock.of("return %L.%N\n", target, name)
        } else {
            val arguments = parameters.map { CodeBlock.of("%N", it) }.joinToCode()
            CodeBlock.of("return %L.%N(%L)\n", target, name, arguments)
        }

        val setter = setter?.let { statement(CodeBlock.of("%L.%N = value", target, name)) }

        return copy(body = body, setter = setter)
    }

    // scope.InBlock { assignment }: the setter of a property is given an expression scope, and
    // setting a program value is a statement, which only a block writes.
    private fun statement(assignment: CodeBlock): CodeBlock = CodeBlock.of(
        "%N.%N { %L }\n",
        ClientServiceNames.scopeContext.asString(),
        Remex.Client.ExpressionScope.inBlock.asString(),
        assignment
    )

    // @Deprecated(message, level = DeprecationLevel.LEVEL), copied from the function, its marker,
    // or a type it passes, so users of the generated code get the warning the declaration gives.
    private fun deprecation(function: ServiceFunction): AnnotationSpec? {
        val signature = function.signature

        val deprecation = signature.deprecation ?: signature.passedTypes().firstNotNullOfOrNull {
            val symbol = session.symbolProvider.getClassLikeSymbolByClassId(it.classId)
            symbol?.resolvedAnnotationsWithArguments?.deprecation(file = null)
        } ?: return null

        return AnnotationSpec.builder(Deprecated::class)
            .addMember("%S", deprecation.message)
            .apply {
                deprecation.level?.let { level ->
                    addMember("level = %T.%L", DeprecationLevel::class, level)
                }
            }
            .build()
    }

    @OptIn(SymbolInternals::class)
    private fun documentation(serviceId: ClassId): FirTypeScope? {
        val documentation = ServiceNames.documentation(serviceId)
        val symbol = session.symbolProvider.getClassLikeSymbolByClassId(documentation)

        return (symbol as? FirClassSymbol<*>)?.fir?.unsubstitutedScope(
            useSiteSession = session,
            scopeSession = ScopeSession(),
            withForcedTypeCalculator = false,
            memberRequiredPhase = null
        )
    }

    // The KDoc of a member of the service, which the declarations calling it take.
    private fun kdoc(member: Name): String? {
        var kdoc: String? = null

        documentation?.processFunctionsByName(member) { function ->
            val annotation = function.resolvedAnnotationsWithArguments.firstOrNull {
                it.toAnnotationClassIdSafe(session) == Remex.Annotation.KDoc.classId
            }

            val text = annotation?.argumentMapping?.mapping?.get(Remex.Annotation.KDoc.text)
            kdoc = (text as? FirLiteralExpression)?.value as? String
        }

        return kdoc
    }

    // The class that a short name stands for in the KDoc of the service: one that the service
    // names, else one of the same packages.
    private fun linkedClass(name: String): ClassName? {
        val found = linkable.firstOrNull { it.shortClassName.asString() == name }
            ?: linkable.map { it.packageFqName }.distinct().firstNotNullOfOrNull { packageName ->
                val id = ClassId(packageName, Name.identifier(name))
                id.takeIf { session.symbolProvider.getClassLikeSymbolByClassId(it) != null }
            }

        return found?.className()
    }

    // The deprecation and the opt-in markers of the declaration a generated one calls.
    private fun annotations(function: ServiceFunction): List<AnnotationSpec> =
        listOfNotNull(deprecation(function)) + optIns(function).map {
            AnnotationSpec.builder(it).build()
        }

    // The opt-in markers of the function, its resource or handle marker, its service, or a type it
    // passes, so users of the generated code opt in like they would for the declaration.
    private fun optIns(function: ServiceFunction): List<ClassName> {
        val signature = function.signature

        val types = signature.passedTypes().flatMap { type ->
            val symbol = session.symbolProvider.getClassLikeSymbolByClassId(type.classId)
            symbol?.resolvedAnnotationsWithArguments.orEmpty().mapNotNull {
                it.toAnnotationClassIdSafe(session)
            }
        }

        return (signature.annotations + types).distinct()
            .filter { it.isOptInMarker() }
            .map { it.className() }
    }

    private fun ClassId.isOptInMarker(): Boolean = session.symbolProvider
        .getClassLikeSymbolByClassId(this)
        ?.hasAnnotation(OptInNames.REQUIRES_OPT_IN_CLASS_ID, session) == true

    // The types the function passes, their type arguments included.
    private fun SignatureFunction.passedTypes(): Sequence<SignatureType> = generateSequence(
        listOfNotNull(receiver, output) + parameters.map { it.second }
    ) { types -> types.flatMap { it.arguments }.takeIf { it.isNotEmpty() } }.flatten()

    // @file:OptIn(RemexGeneratedApi::class, ...), for the helpers generated code calls, and the
    // opt-in markers it uses. Null without any.
    private fun optIn(helpers: Boolean): AnnotationSpec? {
        val generated = Remex.Annotation.RemexGeneratedApi.classId.className()
        val classes = listOfNotNull(generated.takeIf { helpers }) + exposedOptIns

        if (classes.isEmpty()) {
            return null
        }

        return AnnotationSpec.builder(ClassName("kotlin", "OptIn")).useSiteTarget(FILE)
            .apply { classes.forEach { addMember("%T::class", it) } }
            .build()
    }

    // Every input is a parameter, the object is only the receiver, like Instant.Parse(text).
    // Without an object, the function is top-level, like Sqrt(value).
    private fun parameterPrograms(
        function: ServiceFunction,
        receiver: ParameterSpec?,
        program: (ParameterSpec?, List<ParameterSpec>, CodeBlock?) -> ApiProgram
    ): List<ApiProgram> {
        // The plain input is the single parameter, named as declared in the service body.
        fun single(type: TypeName): List<ApiProgram> {
            val value = function.signature.values.single().first.asString()

            return listOf(
                program(receiver, listOf(ParameterSpec(value, type)), CodeBlock.of("%N", value))
            )
        }

        return when (val input = function.input) {
            ServiceType.None -> listOf(program(receiver, emptyList(), null))
            is ServiceType -> single(input.programOutput())

            is ServiceArguments -> {
                val passed = argumentReferences[function]?.map { function.programParameter(it) }
                    ?: return emptyList()

                val parameters = passed.map { it.first }
                val arguments = function.arguments(passed.map { it.second })

                listOf(program(receiver, parameters, arguments))
            }
        }
    }

    // What a program gets from a function: the reference of its output. Null when a value has
    // none.
    private fun programReturn(function: ServiceFunction): TypeName? =
        when (val output = function.output) {
            is ServiceValue -> function.referenceOf(function.signature.output)
            is ServiceType -> output.programOutput()
        }

    // Operators keep their Kotlin name. Programs compare references, not Kotlin values, so
    // compareTo gives CompareTo and the infix comparisons, and contains an infix Contains.
    private fun operatorPrograms(function: ServiceFunction): List<ApiProgram> {
        val property = ClientServiceNames.property(function.name, function.key).asString()
        val returns = programReturn(function) ?: return emptyList()

        fun program(name: String, modifier: KModifier?, comparison: String? = null): ApiProgram? {
            val call = extensionCall(function, name) ?: return null
            val boolean = Remex.Reference.boolean.className()

            val body = programBody(
                property = property,
                argument = call.argument,
                output = function.output,
                comparison = comparison
            )

            return ApiProgram(
                name = name,
                receiver = ParameterSpec.unnamed(call.receiver),
                parameters = call.parameters,
                returns = if (comparison == null) returns else boolean,
                body = body,
                modifiers = listOfNotNull(modifier)
            )
        }

        return when (val name = function.name.asString()) {
            "compareTo" -> {
                val comparisons = Comparisons.map { program(it, KModifier.INFIX, comparison = it) }
                listOfNotNull(program("CompareTo", null)) + comparisons.filterNotNull()
            }

            "contains" -> listOfNotNull(program("Contains", KModifier.INFIX))
            else -> listOfNotNull(program(name, KModifier.OPERATOR))
        }
    }

    // The receiver, parameters and input of a program called on its input, or on the first of
    // its arguments.
    private fun extensionCall(function: ServiceFunction, name: String): ExtensionCall? {
        val self = CodeBlock.of("this@%N", name)

        return when (val input = function.input) {
            ServiceType.None -> null
            is ServiceType -> ExtensionCall(input.programOutput(), emptyList(), self)

            is ServiceArguments -> {
                val references = argumentReferences[function]?.takeIf { it.isNotEmpty() }
                    ?: return null

                val parameters = references.drop(1)
                val arguments = listOf(self) + parameters.map(::argument)

                ExtensionCall(
                    receiver = references.first().type,
                    parameters = parameters,
                    argument = function.arguments(arguments)
                )
            }
        }
    }

    // Produce(adapter) { collector ->
    //     provider[Service].name$key(Signatures.input(values, collector))
    // }
    // The collector is the last argument, so programs never pass it.
    private fun flowPrograms(function: ServiceFunction): List<ApiProgram> {
        val generic = function.signature.typeParameters.isNotEmpty()
        val adapters = if (generic) function.invocableAdapters() ?: return emptyList() else null
        val fields = argumentReferences[function] ?: return emptyList()
        val collector = fields.lastOrNull() ?: return emptyList()

        val element = (collector.type as? ParameterizedTypeName)?.typeArguments?.singleOrNull()
            ?: return emptyList()

        // The flow is produced in the program, so its elements may be handles, like MatchResult.
        val adapter = function.signature.output.arguments.singleOrNull()
            ?.let { exportAdapter(it, handles = true, function = function) }
            ?: return emptyList()

        val name = ClientServiceNames.program(function.name).asString()
        val property = ClientServiceNames.property(function.name, function.key).asString()

        // An object is only the receiver, its input holds no field for it, like SQLite.Logs().
        val objectReceiver = function.objectReceiver?.let { ParameterSpec.unnamed(it.className()) }

        val receiver = fields.first()
            .takeIf { function.kind == FunctionKind.Extension && objectReceiver == null }

        val passed = fields.dropLast(1).drop(if (receiver != null) 1 else 0)
            .map { function.programParameter(it) }

        val parameters = passed.map { it.first }

        val arguments = buildList {
            addAll(listOfNotNull(receiver?.let { CodeBlock.of("this@%N", name) }))
            passed.mapTo(this) { it.second }
            add(argument(collector))
        }

        val call = CodeBlock.of(
            "%L.%L(%L)",
            implementation(),
            invocable(property, adapters),
            function.arguments(arguments)
        )

        val body = CodeBlock.of(
            "return %N.%N { Produce(%L) { %N -> %L } }\n",
            ClientServiceNames.scopeContext.asString(),
            Remex.Client.ExpressionScope.inBlock.asString(),
            adapter,
            collector,
            call
        )

        val program = ApiProgram(
            name = name,
            receiver = objectReceiver ?: receiver?.let { ParameterSpec.unnamed(it.type) },
            parameters = function.adapterParameters() + parameters,
            returns = Remex.Reference.flow.className().parameterizedBy(element),
            body = body,
            typeVariables = function.typeVariables()
        )

        return listOf(program)
    }

    // The adapter of a value of the type: the reference adapter of a builtin, the companion of a
    // model, or one built for the type. A value of a type parameter of the [function] crosses
    // through the adapter of its type argument. Null for a composite whose mapper is unreadable,
    // or for a handle, which never leaves the server, unless a program passes it.
    private fun exportAdapter(
        type: SignatureType,
        handles: Boolean = false,
        function: ServiceFunction? = null
    ): CodeBlock? {
        val classId = type.classId
        val parameter = type.parameter

        fun nested(inner: SignatureType): CodeBlock? = exportAdapter(inner, handles, function)

        builtinAdapter(classId, type.nullable)?.let { return it }

        val adapter = when {
            parameter != null -> CodeBlock.of("%N", function?.adapterName(parameter) ?: return null)
            type.isLambda -> callbackAdapter(type, ::nested) ?: return null
            else -> classAdapter(type, handles, ::nested) ?: return null
        }

        if (!type.nullable) {
            return adapter
        }

        // A nullable sealed value is one leaf, null when absent, read through its companion. Any
        // other sits behind a presence.
        if (classId.isSealedModel()) {
            return CodeBlock.of("%T(%L)", Remex.Adapter.nullableSealedAdapter.className(), adapter)
        }

        return CodeBlock.of("%T(%L)", Remex.Adapter.OptionalAdapter.classId.className(), adapter)
    }

    // The adapter of a value of a class, the [nested] one giving that of each type argument.
    private fun classAdapter(
        type: SignatureType,
        handles: Boolean,
        nested: (SignatureType) -> CodeBlock?
    ): CodeBlock? {
        return when (val classId = type.classId) {
            in service.handles -> if (handles) handleAdapter(classId) else null
            in service.resources -> resourceAdapter(classId)

            in service.composites, in compositeSubtypes -> {
                val mapper = service.composites[classId]
                    ?: subtypeMapper(classId)
                    ?: return null

                compositeAdapter(classId, mapper) ?: return null
            }

            // A sealed hierarchy of objects no composite maps crosses as the position of its
            // object, an enum no composite maps as the position of its entry.
            in sealedObjectTypes -> {
                val mapper = Remex.Adapter.SealedObjectMapper.classId
                compositeAdapter(classId, mapper) ?: return null
            }

            in enums -> compositeAdapter(classId, Remex.Adapter.EnumMapper.classId) ?: return null

            in ElementAdapters -> {
                val element = nested(type.arguments.single()) ?: return null
                CodeBlock.of("%T(%L)", ElementAdapters.getValue(classId).className(), element)
            }

            // An array is built back from the list of its elements.
            StandardClassIds.Array -> {
                val element = nested(type.arguments.single()) ?: return null
                CodeBlock.of("%T.of(%L) { it.toTypedArray() }", arrayAdapter, element)
            }

            in KotlinPrimitiveArrays -> {
                val builtin = KotlinPrimitiveArrays.getValue(classId)
                val element = SignatureType(builtin, nullable = false, arguments = emptyList())

                CodeBlock.of(
                    "%T(%L, { it.asList() }, { it.%N() })",
                    arrayAdapter,
                    exportAdapter(element),
                    "to${classId.shortClassName}"
                )
            }

            StandardClassIds.Map -> {
                val [key, value] = type.arguments.map { nested(it) ?: return null }
                CodeBlock.of("%T(%L, %L)", Remex.Adapter.mapAdapter.className(), key, value)
            }

            in KotlinTuples -> {
                val parts = type.arguments.map { nested(it) ?: return null }

                val adapter = when (classId) {
                    KotlinPair -> Remex.Adapter.pairAdapter
                    else -> Remex.Adapter.tripleAdapter
                }

                CodeBlock.of("%T(%L)", adapter.className(), parts.joinToCode())
            }

            // The adapter of a generic model takes those of its type arguments.
            else -> {
                val arguments = type.arguments.map { nested(it) ?: return null }
                val model = classId.className()

                if (arguments.isEmpty()) {
                    CodeBlock.of("%T", model)
                } else {
                    val adapter = Remex.Adapter.adapterName.asString()
                    CodeBlock.of("%T.%N(%L)", model, adapter, arguments.joinToCode())
                }
            }
        }
    }

    private val arrayAdapter = Remex.Adapter.arrayAdapter.className()

    // ClientCallbackAdapter<suspend (Int) -> Boolean>(listOf(Int.adapter), Boolean.adapter) {
    // callback, values -> callback(values[0] as Int) }, for a callback of the client. The adapters
    // read its values and write its result, null for Unit.
    private fun callbackAdapter(
        type: SignatureType,
        adapter: (SignatureType) -> CodeBlock?
    ): CodeBlock? {
        val values = type.arguments.dropLast(1)
        val result = type.arguments.last()
        val adapters = values.map { adapter(it) ?: return null }

        val resultAdapter = if (result.classId == StandardClassIds.Unit) {
            CodeBlock.of("null")
        } else {
            adapter(result) ?: return null
        }

        val passed = values.mapIndexed { index, value ->
            CodeBlock.of("values[%L] as %T", index, value.valueTypeName())
        }

        return CodeBlock.of(
            "%T<%T>(listOf(%L), %L) { callback, values -> callback(%L) }",
            Remex.Adapter.clientCallbackAdapter.className(),
            type.nonNull.valueTypeName(),
            adapters.joinToCode(),
            resultAdapter,
            passed.joinToCode()
        )
    }

    // The reference adapter of a builtin, like Int.adapter, which reads and writes it. Null for
    // any other type.
    private fun builtinAdapter(classId: ClassId, nullable: Boolean): CodeBlock? {
        if (classId !in KotlinBuiltins) {
            return null
        }

        val adapters = Remex.Client.Adapter.fqn.asString()

        // A ByteArray has no companion to extend.
        val byteArray = StandardClassIds.primitiveArrayTypeByElementType[StandardClassIds.Byte]

        val adapter = if (classId == byteArray) {
            CodeBlock.of("%M", MemberName(adapters, "ByteArrayAdapter"))
        } else {
            CodeBlock.of("%T.%M", classId.className(), MemberName(adapters, "adapter"))
        }

        return if (nullable) CodeBlock.of("%L.nullable", adapter) else adapter
    }

    private fun ClassId.isSealedModel(): Boolean {
        val symbol = session.symbolProvider.getClassLikeSymbolByClassId(this)
        return (symbol as? FirClassSymbol<*>)?.isSealedModel(session) == true
    }

    // name$key, the stub member of a function, or name$key.invocable(adapters) for a generic one,
    // whose invocable its adapters make.
    private fun invocable(property: String, adapters: CodeBlock?): CodeBlock {
        if (adapters == null) {
            return CodeBlock.of("%N", property)
        }

        val name = Remex.Client.GenericFunction.invocable.asString()
        return CodeBlock.of("%N.%N(%L)", property, name, adapters)
    }

    // with(scope) { provider[Service].name$key(argument) }
    // A comparison compares the result of compareTo with 0, like LessThan(Literal(0)).
    // Lambdas follow the argument, Unit without one. A generic function takes the invocable its
    // adapters make.
    private fun programBody(
        property: String,
        argument: CodeBlock?,
        output: ServiceOutput,
        comparison: String? = null,
        lambdas: List<CodeBlock> = emptyList(),
        adapters: CodeBlock? = null
    ): CodeBlock {
        val arguments = if (lambdas.isEmpty()) {
            argument ?: CodeBlock.of("")
        } else {
            CodeBlock.of("%L, listOf(%L)", argument ?: "Unit", lambdas.joinToCode())
        }

        val call = CodeBlock.of(
            "%L.%L(%L)",
            implementation(),
            invocable(property, adapters),
            arguments
        )

        val compared = if (comparison == null) {
            call
        } else {
            CodeBlock.of("%L.%N(Literal(0))", call, comparison)
        }

        val scope = ClientServiceNames.scopeContext.asString()

        // A call giving nothing is a statement, like the one of a setter, which may stand in an
        // expression scope.
        if (output == ServiceType.None) {
            return CodeBlock.of(
                "%N.%N { %L }\n",
                scope,
                Remex.Client.ExpressionScope.inBlock.asString(),
                compared
            )
        }

        // The return is an argument, so KotlinPoet keeps a block body.
        return CodeBlock.of("%Lwith(%N) { %L }\n", "return ", scope, compared)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Lambdas
    ///////////////////////////////////////////////////////////////////////////

    // name: @BlockDsl BlockScope<Nothing>.(values) -> Result, passed on through lambdaBody.
    // The values read like a function output, the result passes like a function input.
    // A value or result of a type parameter of a generic function is the reference its adapter
    // gives, read or given like a value of its type argument, nullable like it too.
    private fun programLambda(
        lambda: Pair<Name, SignatureType>,
        typeArgument: (SignatureType) -> Pair<TypeName, CodeBlock>?
    ): Pair<ParameterSpec, CodeBlock>? {
        val [name, type] = lambda
        val values = type.arguments.dropLast(1)
        val result = type.arguments.last()

        fun generic(value: SignatureType) =
            typeArgument(value) ?: optionalTypeArgument(value, typeArgument)

        val valueTypes = values.map { value ->
            generic(value)?.first?.let { return@map it }

            val field = ModelTwin.field(value.wire(), session) as? TwinField.Mapped
            field?.type?.typeName(session) ?: return null
        }

        val adapters = values.map { value ->
            generic(value)?.second ?: exportAdapter(value, handles = true) ?: return null
        }

        val [resultType, descriptor] = lambdaResult(result, typeArgument) ?: return null

        val dsl = AnnotationSpec.builder(Remex.Client.BlockDsl.classId.className()).build()

        // A receiver is a context of the body, whose receiver stays the block scope, so the
        // members of its marker are called on it like in Kotlin. Annotated, a function type with
        // a context would hide its block scope: the class of the scope carries the marker.
        val receiver = valueTypes.firstOrNull()?.takeIf { type.extension }
        val unnamed = valueTypes.drop(if (receiver != null) 1 else 0).map(ParameterSpec::unnamed)
        val annotations = if (receiver == null) listOf(dsl) else emptyList()

        val lambdaType = LambdaTypeName.get(
            receiver = lambdaScope,
            parameters = unnamed,
            returnType = resultType,
            contextParameters = listOfNotNull(receiver)
        ).copy(nullable = type.nullable, annotations = annotations)

        val factory = MemberName(
            Remex.Client.Dsl.serviceLambda.packageName.asString(),
            Remex.Client.Dsl.serviceLambda.callableName.asString()
        )

        // A nullable lambda passes null when the program leaves it out, its only default.
        val body = if (type.nullable) "lambda" else name.asString()

        val read = lambdaBody(
            suspend = type.isSuspendLambda,
            adapters = adapters,
            descriptor = descriptor,
            shape = resultShape(result),
            body = body,
            factory = factory,
            extension = type.extension
        )

        val argument = if (type.nullable) {
            CodeBlock.of("%N?.let { lambda -> %L }", name.asString(), read)
        } else {
            read
        }

        val parameter = ParameterSpec.builder(name.asString(), lambdaType)
            .addAnnotation(taskBody(suspending = type.isSuspendLambda))
            .apply { if (type.nullable) defaultValue("null") }
            .build()

        return parameter to argument
    }

    // The server calls a lambda as another task of the program, which suspends only when the
    // lambda is suspend.
    private fun taskBody(suspending: Boolean): AnnotationSpec {
        val annotation = AnnotationSpec.builder(Remex.Annotation.TaskBody.classId.className())
        return annotation.apply { if (!suspending) addMember("suspending = false") }.build()
    }

    // A suspend function suspends its program, which a task that never suspends cannot call.
    private fun suspending(function: ServiceFunction): AnnotationSpec? =
        AnnotationSpec.builder(Remex.Annotation.Suspending.classId.className())
            .build()
            .takeIf { function.suspend }

    // ServiceLambda(suspend, body) { values in order, then returning(descriptor) { body(values) } }
    // of any arity, with the shape of a result holding a collection. The body itself names a
    // lambda the program defined once. The receiver of a body with one comes first, as its
    // context, then the block scope.
    private fun lambdaBody(
        suspend: Boolean,
        adapters: List<CodeBlock>,
        descriptor: CodeBlock,
        shape: CodeBlock?,
        body: String,
        factory: MemberName,
        extension: Boolean
    ): CodeBlock {
        val names = adapters.indices.map { "value$it" }
        val code = CodeBlock.builder().add("%M(%L, %N) {\n", factory, suspend, body).indent()

        names.zip(adapters).forEach { [name, adapter] ->
            code.addStatement("val %N = value(%L)", name, adapter)
        }

        val arguments = names.map { CodeBlock.of("%N", it) }.toMutableList()

        if (extension) {
            arguments.add(1, CodeBlock.of("this"))
        }

        val result = if (shape == null) descriptor else CodeBlock.of("%L, %L", descriptor, shape)

        code.addStatement("returning(%L) { %N(%L) }", result, body, arguments.joinToCode())

        return code.unindent().add("}").build()
    }

    // The reference a lambda gives and the descriptor of what crosses, like an input of a
    // function: Unit without one. A value of a type parameter crosses through the adapter of its
    // type argument, nullable like a value of that type.
    private fun lambdaResult(
        result: SignatureType,
        typeArgument: (SignatureType) -> Pair<TypeName, CodeBlock>?
    ): Pair<TypeName, CodeBlock>? {
        if (result.classId == StandardClassIds.Unit) {
            return UNIT to CodeBlock.of("null")
        }

        typeArgument(result)?.let { return it }

        optionalTypeArgument(result, typeArgument)?.let { return it }

        val field = ModelTwin.field(result.wire(), session) as? TwinField.Mapped
        val type = field?.type?.typeName(session) ?: return null

        return type to (resultDescriptor(result) ?: return null)
    }

    // The shape of a result holding a collection or a map, which a lambda kept with a narrower
    // result type lacks, like a List<User> where the function takes a List<User?>. Null for any
    // other result, which the descriptor lays out.
    private fun resultShape(result: SignatureType): CodeBlock? =
        shapeOf(result).takeIf { result.holdsElements() }

    // Whether a value of the type holds a collection or a map, itself or in a pair or a triple.
    private fun SignatureType.holdsElements(): Boolean = when (classId) {
        StandardClassIds.List, StandardClassIds.Set, StandardClassIds.Array -> true
        StandardClassIds.Map -> true
        in KotlinTuples -> arguments.any { it.holdsElements() }
        else -> false
    }

    // Shape.Elements(Shape.Elements.Kind.List, Shape.Nullable(Shape.Opaque)) for a List<User?>,
    // the layout of a value of the type at every depth.
    private fun shapeOf(type: SignatureType): CodeBlock {
        val shape = Remex.Client.Adapter.Shape.classId.className()
        val kind = Remex.Client.Adapter.Shape.kind.className()
        val parts = type.arguments.map(::shapeOf)

        val value = when (type.classId) {
            StandardClassIds.List, StandardClassIds.Set, StandardClassIds.Array -> {
                val name = type.classId.shortClassName.asString()
                CodeBlock.of("%T.Elements(%T.%N, %L)", shape, kind, name, parts.single())
            }

            StandardClassIds.Map ->
                CodeBlock.of("%T.Entries(%L, mutable = false)", shape, parts.joinToCode())

            in KotlinTuples -> CodeBlock.of("%T.Parts(%L)", shape, parts.joinToCode())
            else -> CodeBlock.of("%T.Opaque", shape)
        }

        return if (type.nullable) CodeBlock.of("%T.Nullable(%L)", shape, value) else value
    }

    // OptionalReference<TReference> and Optional(t), for a nullable value of a type parameter,
    // one leaf for a builtin argument, its presence then the value for any other. Null for any
    // other type.
    private fun optionalTypeArgument(
        type: SignatureType,
        typeArgument: (SignatureType) -> Pair<TypeName, CodeBlock>?
    ): Pair<TypeName, CodeBlock>? {
        if (type.parameter == null || !type.nullable) {
            return null
        }

        val [reference, adapter] = typeArgument(type.nonNull) ?: return null
        val optionalType = Remex.Reference.optional.className().parameterizedBy(reference)
        val optional = Remex.Adapter.OptionalAdapter.classId.className()

        return optionalType to CodeBlock.of("%T(%L)", optional, adapter)
    }

    // What describes a result, like an input of a function: its adapter. Null for a flow, which a
    // lambda never gives.
    private fun resultDescriptor(result: SignatureType): CodeBlock? {
        if (result.classId in Kotlinx.Coroutines.Flow.streams) {
            return null
        }

        return exportAdapter(result, handles = true)
    }

    private fun SignatureType.wire(): ConeClassLikeType = wire(service.resources, service.handles)

    // HandleAdapter.of<Marker>()
    private fun handleAdapter(marker: ClassId): CodeBlock = CodeBlock.of(
        "%T.of<%T>()",
        Remex.Adapter.HandleAdapter.classId.className(),
        marker.className()
    )

    // ResourceAdapter.of<Marker>()
    private fun resourceAdapter(marker: ClassId): CodeBlock = CodeBlock.of(
        "%T.of<%T>()",
        Remex.Adapter.ResourceAdapter.classId.className(),
        marker.className()
    )

    ///////////////////////////////////////////////////////////////////////////
    // Inline functions
    ///////////////////////////////////////////////////////////////////////////

    // A nullable builtin parameter takes any optional, so Null fits it, and passes its reference
    // on, like typed(value, BuiltinAdapters.NullableInt). A defaulted one is null when the
    // program leaves it out. A vararg one takes the elements, like varargOf(values, Int.adapter).
    // Any other passes as it is.
    private fun parameter(value: InlineValue): Pair<ParameterSpec, CodeBlock> {
        val name = value.name.asString()
        val type = value.type.typeName(session)

        value.vararg?.let { element ->
            val builtin = (element as? InlineType.Value)?.type as? Builtin
            val adapter = builtin?.let { builtinAdapter(it.value, element.nullable) }

            return varargParameter(name, element.typeName(session), adapter)
        }

        if (value.defaulted) {
            val defaulted = ParameterSpec.builder(name, type.copy(nullable = true))
                .defaultValue("null")
                .build()

            return defaulted to CodeBlock.of("%N", defaulted)
        }

        val builtin = (value.type as? InlineType.Value)?.type as? Builtin
        val parameter = ParameterSpec(name, type)

        if (!value.type.nullable || builtin == null) {
            return parameter to CodeBlock.of("%N", parameter)
        }

        val adapters = Remex.Adapter.BuiltinAdapters.classId.className()
        val adapter = CodeBlock.of("%T.Nullable%L", adapters, builtin.value.shortClassName)
        val typed = Remex.Client.Adapter.typed

        val argument = CodeBlock.of(
            "%M(%N, %L)",
            MemberName(typed.packageName.asString(), typed.callableName.asString()),
            parameter,
            adapter
        )

        return parameter to argument
    }

    // context(provider: Provider, scope: ExpressionScope<Return>)
    // fun <Return, T> Receiver.Name(parameters, lambdas): Output =
    //     with(provider[Service].service) { scope.InBlock { name() } }
    // The body of an inline function writes statements, so one giving a value writes them in a
    // block where it is called, and one giving nothing is a statement, taking a BlockScope. Without
    // a lambda that may return from the program, Return is left out, the scope being star
    // projected, so the type arguments are those of the Kotlin function. One giving a value
    // without taking a function mostly gives an expression of its values, like first or isEmpty,
    // where one taking a lambda or a comparator loops and gives what it stored, like maxWith. So
    // the first is marked as computed again, for the checker of the values held with =.
    private fun inline(inline: ServiceInline): ApiProgram? {
        if (!inline.supported) {
            return null
        }

        val name = ClientServiceNames.program(inline.name).asString()
        val values = inline.values!!.map(::parameter)
        val lambdas = inline.lambdas.map(::lambda)
        val returns = inline.lambdas.any { !it.crossinline }
        val receiver = values.firstOrNull()?.first?.takeIf { inline.extension }

        val received = if (receiver != null) 1 else 0
        val given = values.drop(received)
        val rest = given.map { it.first } + lambdas
        val compares = inline.values.drop(received).any { it.type.isComparator }

        val arguments = buildList {
            addAll(listOfNotNull(receiver?.let { CodeBlock.of("this@%N", name) }))
            given.mapTo(this) { it.second }
            lambdas.mapTo(this) { CodeBlock.of("%N", it) }
        }

        val unit = inline.output == InlineType.Unit
        val scope = ClientServiceNames.scopeContext.asString()

        val call = if (unit) {
            CodeBlock.of("%N.%N(%L)", scope, inline.member.asString(), arguments.joinToCode())
        } else {
            CodeBlock.of(
                "%N.%N { %N(%L) }",
                scope,
                Remex.Client.ExpressionScope.inBlock.asString(),
                inline.member.asString(),
                arguments.joinToCode()
            )
        }

        val body = CodeBlock.of(
            "%Lwith(%N[%T].%N) { %L }\n",
            if (unit) "" else "return ",
            ClientServiceNames.providerContext.asString(),
            serviceName,
            ClientServiceNames.service.asString(),
            call
        )

        val scopeType = when {
            unit && returns -> inlineScope
            unit -> blockScope
            returns -> inlineExpressionScope
            else -> expressionScope
        }

        return ApiProgram(
            name = name,
            receiver = receiver?.let { ParameterSpec.unnamed(it.type) },
            parameters = rest,
            returns = inline.output!!.typeName(session),
            body = body,
            typeVariables = listOfNotNull(returnType.takeIf { returns }) +
                    inline.typeParameters!!.map { it.typeVariable(session) },
            modifiers = listOfNotNull(KModifier.INFIX.takeIf { inline.infix }),
            annotations = listOfNotNull(
                ignorable.takeIf { inline.ignorable },
                reevaluated.takeIf { !unit && lambdas.isEmpty() && !compares }
            ),
            contexts = listOf(
                ContextParameter(ClientServiceNames.providerContext.asString(), provider),
                ContextParameter(scope, scopeType)
            )
        )
    }

    // name: @BlockDsl BlockScope<Return>.(parameters) -> Output, or BlockScope<*> for a
    // crossinline lambda, which cannot return from the program. A nullable one defaults to null.
    // A vararg one takes several lambdas.
    private fun lambda(lambda: ServiceLambda): ParameterSpec {
        val parameters = lambda.values!!.map { ParameterSpec.unnamed(it.typeName(session)) }
        val scope = if (lambda.crossinline) blockScope else inlineScope
        val dsl = AnnotationSpec.builder(Remex.Client.BlockDsl.classId.className()).build()

        val type = LambdaTypeName.get(scope, parameters, lambda.output!!.typeName(session))
            .copy(nullable = lambda.nullable, annotations = listOf(dsl))

        val parameter = ParameterSpec.builder(lambda.name.asString(), type)

        if (lambda.vararg) {
            parameter.addModifiers(KModifier.VARARG)
        }

        if (lambda.nullable) {
            parameter.defaultValue("null")
        }

        return parameter.build()
    }

    ///////////////////////////////////////////////////////////////////////////
    // Faults
    ///////////////////////////////////////////////////////////////////////////

    // context(provider: Provider) val Fault: Catchable<Model, Model.Reference>
    // Named like the fault class. In an expression, a property wins over the class companion.
    private fun fault(fault: ServiceFault, index: Int): PropertySpec {
        val getter = FunSpec.getterBuilder()
            .addStatement(
                "return %L.%N",
                implementation(),
                ClientServiceNames.property(fault.name, index.toString()).asString()
            )
            .build()

        val summary = "Matches the `${fault.model.shortClassName}` fault and its descendants, in " +
                "`Catch`, `Is` and `As`."

        return PropertySpec.builder(fault.model.shortClassName.asString(), catchable(fault))
            .addKdoc("%L", faultKDoc(fault, summary))
            .contextParameters(contexts(scope = null))
            .getter(getter)
            .build()
    }

    // context(provider: Provider, scope: ExpressionScope<*>)
    // fun Fault(fields, cause = null): FaultReference<Model.Reference>
    // or, without fields, in a BlockScope<*>:
    // fun Throw(fault: Catchable<Model, Model.Reference>, cause = null): Nothing
    private fun throwable(fault: ServiceFault, index: Int): FunSpec? {
        if (fault.abstract) {
            return null
        }

        val twin = ServiceType.Model(fault.model).twin
        val fields = fields(twin) ?: return null

        val throwable = Remex.Client.Dsl.Reference.throwable.className()
        val faultReference = Remex.Client.Dsl.Reference.fault.className()

        val cause = ParameterSpec.builder(
            ClientServiceNames.cause.asString(),
            throwable.copy(nullable = true)
        ).defaultValue("null")
            .build()

        // The twin is named in full, the fault property would shadow its class.
        val twinName = twin.asSingleFqName().asString()

        val call = CodeBlock.of(
            "%L.%N(%L(%L), %N)",
            implementation(),
            ClientServiceNames.property(fault.name, index.toString()).asString(),
            twinName,
            fields.map { CodeBlock.of("%N", it) }.joinToCode(),
            cause
        )

        val scope = ClientServiceNames.scopeContext.asString()

        // Without fields, Fault() would call the model constructor, so Throw takes the fault.
        // The JVM name tells apart the overloads of one service.
        if (fields.isEmpty()) {
            val jvmName = AnnotationSpec.builder(JvmName::class)
                .addMember("%S", "${ClientServiceNames.throwFunction}${fault.model.shortClassName}")
                .build()

            val summary = "Throws the `${fault.model.shortClassName}` fault, which has no fields."

            return FunSpec.builder(ClientServiceNames.throwFunction.asString())
                .addKdoc("%L", faultKDoc(fault, summary, listOf(cause)))
                .addAnnotation(jvmName)
                .contextParameters(contexts(blockScope))
                .addParameter(ClientServiceNames.fault.asString(), catchable(fault))
                .addParameter(cause)
                .returns(NOTHING)
                .addCode(
                    "with(%N) { %N(%N(%L(), %N)) }\n",
                    scope,
                    ClientServiceNames.throwFunction.asString(),
                    ClientServiceNames.fault.asString(),
                    twinName,
                    cause
                )
                .build()
        }

        val summary = "Creates the `${fault.model.shortClassName}` fault, which `Throw` throws."

        return FunSpec.builder(fault.model.shortClassName.asString())
            .addKdoc("%L", faultKDoc(fault, summary, fields + cause))
            .contextParameters(contexts(expressionScope))
            .addParameters(fields)
            .addParameter(cause)
            .returns(faultReference.parameterizedBy(twin.className()))
            .addCode("return with(%N) { %L }\n", scope, call)
            .build()
    }

    // What a declaration of the fault does, then the description of the fault class, and the
    // fields and the cause that it takes.
    private fun faultKDoc(
        fault: ServiceFault,
        summary: String,
        parameters: List<ParameterSpec> = emptyList()
    ): String {
        val model = ModelKDoc(kdoc(ServiceNames.documentedFault(fault.name)))

        val tags = parameters.mapNotNull { parameter ->
            val text = when (parameter.name) {
                ClientServiceNames.cause.asString() -> CAUSE_KDOC
                else -> model.fields[parameter.name]
            }

            text?.let { "@param ${parameter.name} $it" }
        }

        return listOf(summary, model.description, tags.joinToString("\n"))
            .filter { it.isNotEmpty() }
            .joinToString("\n\n")
    }

    ///////////////////////////////////////////////////////////////////////////
    // Composites
    ///////////////////////////////////////////////////////////////////////////

    // typealias StatusReference = CompositeReference<Status, StatusMapper>, which tells how its
    // values cross: through their mapper, or as a position for a sealed hierarchy of objects.
    private fun compositeAlias(
        reference: ClassName,
        aliased: TypeName,
        type: ClassId,
        mapper: ClassId
    ): TypeAliasSpec {
        val name = type.relativeClassName.asString()

        val kdoc = if (mapper == Remex.Adapter.SealedObjectMapper.classId) {
            "A reference to an object of the sealed hierarchy `$name`, which crosses as its " +
                    "position."
        } else {
            "A reference to a value of `$name`, which crosses through `${mapper.shortClassName}`."
        }

        return TypeAliasSpec.builder(reference.simpleName, aliased).addKdoc("%L", kdoc).build()
    }

    // StatusReference, the reference of a composite in programs.
    private fun compositeReference(type: ClassId): ClassName = ClassName(
        ClientServiceNames.dsl(clientService).asString(),
        "${type.shortClassName}Reference"
    )

    // CompositeAdapter<Type, Mapper, Transfer, Reference>(mapper, transfer adapter). The type
    // arguments are written, since the mapper of a subtype is the one of its composite.
    private fun compositeAdapter(type: ClassId, mapper: ClassId): CodeBlock? {
        val transfer = mapper.mapperTransfer(session) ?: return null
        val mapped = session.automaticMapped(type, mapper)
        val reference = ServiceType.Composite(type, mapper, mapped).programOutput()
        val mapperType = (reference as? ParameterizedTypeName)?.typeArguments?.get(1) ?: return null
        val builtin = KotlinBuiltins.indexOf(transfer)

        val transferReference = if (builtin >= 0) {
            Remex.Reference.builtins[builtin].className()
        } else {
            transfer.createNestedClassId(Remex.Adapter.referenceName).className()
        }

        return CodeBlock.of(
            "%T<%T, %T, %T, %T>(%L, %L)",
            Remex.Adapter.CompositeAdapter.classId.className(),
            type.className(),
            mapperType,
            transfer.className(),
            transferReference,
            mapperCode(type, mapper),
            transferAdapter(transfer)
        )
    }

    // The mapper object, EnumMapper(Type.entries), RootObjects, or SubtypeMapper(mapper,
    // Type::class) for a subtype of what the mapper maps.
    private fun mapperCode(type: ClassId, mapper: ClassId): CodeBlock {
        val [code, own] = when (mapper) {
            Remex.Adapter.EnumMapper.classId -> {
                return CodeBlock.of("%T(%T.entries)", mapper.className(), type.className())
            }

            Remex.Adapter.SealedObjectMapper.classId -> {
                val root = session.sealedObjectRoot(type)
                CodeBlock.of("%M", sealedObjectsName(root)) to (root == type)
            }

            else -> CodeBlock.of("%T", mapper.className()) to (service.composites[type] == mapper)
        }

        if (own) {
            return code
        }

        return CodeBlock.of(
            "%T(%L, %T::class)",
            Remex.Adapter.SubtypeMapper.classId.className(),
            code,
            type.className()
        )
    }

    // The mapper a subtype crosses through: the one of its closest declared composite, or the
    // one of the root of its sealed hierarchy of objects. Null for any other type.
    private fun subtypeMapper(classId: ClassId): ClassId? {
        if (classId in service.composites) {
            return null
        }

        session.ancestorMapper(classId, service.composites)?.let { return it }

        val sealed = Remex.Adapter.SealedObjectMapper.classId
        val automatic = session.automaticMapper(classId) == sealed

        return sealed.takeIf { automatic && session.sealedObjectRoot(classId) != classId }
    }

    // BuiltinAdapters.Int for a builtin transfer, the companion of a model otherwise.
    private fun transferAdapter(transfer: ClassId): CodeBlock {
        val adapters = Remex.Adapter.BuiltinAdapters.classId.className()

        return if (transfer in KotlinBuiltins) {
            CodeBlock.of("%T.%N", adapters, transfer.shortClassName.asString())
        } else {
            CodeBlock.of("%T", transfer.className())
        }
    }

    // context(scope: LiteralScope) fun Literal(value: Type): TypeReference
    // context(scope: LiteralScope) fun Literal(value: Type?): OptionalReference<TypeReference>
    // The JVM name tells the nullable one apart.
    private fun literals(
        type: ClassId,
        mapper: CodeBlock,
        transfer: ClassId,
        reference: ClassName
    ): List<FunSpec> {
        val adapter = transferAdapter(transfer)
        val value = ClientServiceNames.value.asString()
        val scope = ClientServiceNames.scopeContext.asString()
        val literalScope = Remex.Client.LiteralScope.classId.className()

        fun literal(nullable: Boolean, returns: TypeName, factory: String) =
            FunSpec.builder("Literal")
                .addKdoc("%L", LITERAL_KDOC)
                .contextParameters(listOf(ContextParameter(scope, literalScope)))
                .addParameter(value, type.className().copy(nullable = nullable))
                .returns(returns)
                .addStatement(
                    "return %N.%N(%N, %L, %L)",
                    scope,
                    factory,
                    value,
                    mapper,
                    adapter
                )

        val optional = Remex.Reference.optional.className().parameterizedBy(reference)

        val jvmName = AnnotationSpec.builder(JvmName::class)
            .addMember("%S", "OptionalLiteral${type.shortClassName}")
            .build()

        val literals = listOf(
            literal(nullable = false, reference, "CompositeLiteral").build(),
            literal(nullable = true, optional, "OptionalCompositeLiteral")
                .addAnnotation(jvmName)
                .build()
        )

        return literals + typedNull(type, mapper, optional, adapter)
    }

    // The typed null of a composite: Null(Duration) with its companion, like Null(Int), or
    // Null(Status::class) for a type without one. Their JVM names differ by type.
    private fun typedNull(
        type: ClassId,
        mapper: CodeBlock,
        optional: TypeName,
        adapter: CodeBlock
    ): FunSpec {
        val symbol = session.symbolProvider.getClassLikeSymbolByClassId(type)
        val companion = (symbol as? FirRegularClassSymbol)?.resolvedCompanionObjectSymbol?.classId
        val scope = ClientServiceNames.scopeContext.asString()
        val literalScope = Remex.Client.LiteralScope.classId.className()

        val parameter = companion?.className()
            ?: KClass::class.asClassName().parameterizedBy(type.className())

        val jvmName = AnnotationSpec.builder(JvmName::class)
            .addMember("%S", "Null${type.shortClassName}")
            .build()

        val name = type.relativeClassName.asString()

        val kdoc = if (companion == null) {
            "Returns a typed `null`, called with the class `$name`, like `Null($name::class)`."
        } else {
            "Returns a typed `null`, called with the companion of `$name`, like `Null($name)`."
        }

        return FunSpec.builder("Null")
            .addKdoc("%L", kdoc)
            .contextParameters(listOf(ContextParameter(scope, literalScope)))
            .apply {
                if (companion == null) {
                    addAnnotation(jvmName)
                }
            }
            .addParameter("type", parameter)
            .returns(optional)
            .addStatement(
                "return %N.OptionalCompositeLiteral(null, %L, %L)",
                scope,
                mapper,
                adapter
            )
            .build()
    }

    ///////////////////////////////////////////////////////////////////////////
    // Sealed hierarchies of objects
    ///////////////////////////////////////////////////////////////////////////

    // The sealed hierarchies of objects no composite maps that the service passes, its models
    // and faults included. Each gets its objects, literals and branches, since only the plugin
    // can list them.
    private val sealedObjectTypes: Set<ClassId> by lazy {
        val found = linkedSetOf<ClassId>()

        walkClasses { classId ->
            val automatic = classId !in service.composites &&
                    session.ancestorMapper(classId, service.composites) == null

            // A subtype crosses as the objects of its root, which gets them.
            val objects = automatic &&
                    session.automaticMapper(classId) == Remex.Adapter.SealedObjectMapper.classId

            if (objects) {
                found += session.sealedObjectRoot(classId)
            }

            !objects
        }

        found
    }

    // The subtypes of composites that the service passes, its models and faults included, which
    // cross through the mapper of their composite.
    private val compositeSubtypes: Set<ClassId> by lazy {
        val found = linkedSetOf<ClassId>()

        walkClasses { classId ->
            when {
                classId in service.composites -> false

                subtypeMapper(classId) != null -> {
                    found += classId
                    false
                }

                else -> true
            }
        }

        found
    }

    // Visits each class the service passes once, its models and faults included. The classes the
    // fields of a class hold are visited too when the visit of that class returns true.
    private fun walkClasses(descends: (ClassId) -> Boolean) {
        val visited = mutableSetOf<ClassId>()

        fun visitClass(classId: ClassId) {
            if (!visited.add(classId) || !descends(classId)) {
                return
            }

            classId.heldFields(session).forEach { field ->
                visitType(field.resolvedReturnType.fullyExpandedType(session), ::visitClass)
            }
        }

        service.functions.forEach { function ->
            function.signature.passedTypes().forEach { visitClass(it.classId) }
        }

        service.faults.forEach { visitClass(it.model) }
    }

    private fun visitType(type: ConeKotlinType, visitClass: (ClassId) -> Unit) {
        val classLike = type as? ConeClassLikeType ?: return

        visitClass(classLike.lookupTag.classId)
        classLike.typeArguments.mapNotNull { it.type }.forEach { visitType(it, visitClass) }
    }

    // internal val TypeObjects = SealedObjectMapper(listOf(objects), listOf(sizes))
    // typealias TypeReference, its literals, infix Is and When. A hierarchy a composite maps has
    // its alias and literals already, its Is and When compare through its mapper.
    private fun sealedObjects(file: FileSpec.Builder, type: ClassId, mapped: Boolean) {
        val objects = session.sealedObjects(type) ?: return
        val mapperId = Remex.Adapter.SealedObjectMapper.classId
        val mapperType = mapperId.className().parameterizedBy(type.className())
        val reference = compositeReference(type)
        val name = sealedObjectsName(type)

        val list = objects.map { CodeBlock.of("%T", it.classId.className()) }.joinToCode()
        val sizes = objects.map { CodeBlock.of("%L", it.size) }.joinToCode()

        file.addProperty(
            PropertySpec.builder(name.simpleName, mapperType, KModifier.INTERNAL)
                .initializer("%T(listOf(%L), listOf(%L))", mapperId.className(), list, sizes)
                .build()
        )

        if (!mapped) {
            val composite = ServiceType.Composite(type, mapperId)
            file.addTypeAlias(compositeAlias(reference, composite.reference(), type, mapperId))

            val mapper = CodeBlock.of("%N", name.simpleName)
            literals(type, mapper, StandardClassIds.Int, reference).forEach(file::addFunction)
        }

        file.addFunction(sealedObjectIs(type, reference, name, mapped))
        file.addFunction(sealedObjectWhen(type, reference, name, mapped, nullable = false))
        file.addFunction(sealedObjectWhen(type, reference, name, mapped, nullable = true))
    }

    // context(scope: LiteralScope) infix fun TypeReference.Is(value: Type): BooleanReference,
    // like Kotlin's is: the object, or the whole class of a companion.
    private fun sealedObjectIs(
        type: ClassId,
        reference: ClassName,
        objects: MemberName,
        mapped: Boolean
    ): FunSpec {
        val value = ClientServiceNames.value.asString()
        val dsl = Remex.Client.Dsl.fqn.asString()
        val function = FunSpec.builder("Is")

        if (mapped) {
            val scope = ClientServiceNames.scopeContext.asString()
            val literalScope = Remex.Client.LiteralScope.classId.className()

            function.contextParameters(listOf(ContextParameter(scope, literalScope)))
                .addStatement(
                    "return %M(this, %N, %N) { Literal(it) }",
                    MemberName(dsl, "mappedObjectIs"),
                    objects.simpleName,
                    value
                )
        } else {
            function.addStatement(
                "return %M(this, %N, %N)",
                MemberName(dsl, "sealedObjectIs"),
                objects.simpleName,
                value
            )
        }

        return function
            .addKdoc("%L", SealedObjectIsKDoc)
            .addModifiers(KModifier.INFIX)
            .receiver(reference)
            .addParameter(value, type.className())
            .returns(Remex.Reference.boolean.className())
            .build()
    }

    // fun <R, T> BlockScope<R>.When(value: TypeReference, body): ExhaustiveWhen<R, T>, like
    // Kotlin's when on the object, in one jump. The nullable one takes a value that may be null,
    // and a branch for it.
    private fun sealedObjectWhen(
        type: ClassId,
        reference: ClassName,
        objects: MemberName,
        mapped: Boolean,
        nullable: Boolean
    ): FunSpec {
        val returnType = TypeVariableName("R")
        val result = TypeVariableName("T")
        val scope = Remex.Client.BlockScope.classId.className().parameterizedBy(returnType)
        val flow = Remex.Client.Dsl.Flow.fqn.asString()
        val scopeName = if (nullable) "NullableSealedObjectWhenScope" else "SealedObjectWhenScope"

        val whenScope = ClassName(flow, scopeName)
            .parameterizedBy(returnType, type.className(), reference, result)

        val exhaustive = ClassName(flow, "ExhaustiveWhen").parameterizedBy(returnType, result)
        val body = LambdaTypeName.get(receiver = whenScope, returnType = UNIT)
        val value = ClientServiceNames.value.asString()

        val subject = if (nullable) {
            Remex.Reference.optional.className().parameterizedBy(reference)
        } else {
            reference
        }

        // Every When erases to the same JVM signature, whatever its hierarchy.
        val suffix = if (nullable) "OrNull" else ""
        val name = objects.simpleName.removeSuffix("Objects")
        val jvmName = AnnotationSpec.builder(JvmName::class).addMember("%S", "When$name$suffix")

        return FunSpec.builder("When")
            .addKdoc("%L", if (nullable) NullableSealedObjectWhenKDoc else SealedObjectWhenKDoc)
            .addAnnotation(jvmName.build())
            .addAnnotation(ignorable)
            .addTypeVariables(listOf(returnType, result))
            .receiver(scope)
            .addParameter(value, subject)
            .addParameter("body", body)
            .returns(exhaustive)
            .apply {
                if (mapped) {
                    addStatement(
                        "return When(%N, %N, { Literal(it) }, body)",
                        value,
                        objects.simpleName
                    )
                } else {
                    addStatement("return When(%N, %N, body)", value, objects.simpleName)
                }
            }
            .build()
    }

    // fun <R, T> BlockScope<R>.When(value: TypeReference, body): Conditional<R, T>, like Kotlin's
    // when on the composite, its branches taking Kotlin values through the Literal of the type.
    // Those of a type comparable with itself also take ranges. An enum has entries that the
    // branches may cover, so its When gives its value without an Else like Kotlin's.
    private fun compositeWhen(type: ClassId, reference: ClassName): FunSpec {
        val returnType = TypeVariableName("R")
        val result = TypeVariableName("T")
        val scope = Remex.Client.BlockScope.classId.className().parameterizedBy(returnType)
        val flow = Remex.Client.Dsl.Flow.fqn.asString()
        val comparable = type.comparable()
        val entries = comparable && session.isEnum(type)
        val scopeName = if (comparable) "RangeWhenScope" else "SubjectWhenScope"

        val whenScope = ClassName(flow, scopeName)
            .parameterizedBy(returnType, reference, type.className(), result)

        val given = ClassName(flow, if (entries) "ExhaustiveWhen" else "Conditional")
        val body = LambdaTypeName.get(receiver = whenScope, returnType = UNIT)
        val value = ClientServiceNames.value.asString()
        val name = type.relativeClassName.pathSegments().joinToString("") { it.asString() }

        // Every When of a composite erases to the same JVM signature.
        val jvmName = AnnotationSpec.builder(JvmName::class)
            .addMember("%S", "When$name")
            .build()

        val kdoc = when {
            entries -> EnumWhenKDoc
            comparable -> RangeWhenKDoc
            else -> SubjectWhenKDoc
        }

        // The entries of the enum, which its branches cover or leave to an Else.
        val known = CodeBlock.of(if (entries) "%T.entries, " else "", type.className())

        return FunSpec.builder("When")
            .addKdoc("%L", kdoc)
            .addAnnotation(jvmName)
            .addAnnotation(ignorable)
            .addTypeVariables(listOf(returnType, result))
            .receiver(scope)
            .addParameter(value, reference)
            .addParameter("body", body)
            .returns(given.parameterizedBy(returnType, result))
            .addStatement(
                "return When(%N, { constant: %T -> Literal(constant) }, %Lbody)",
                value,
                type.className(),
                known
            )
            .build()
    }

    ///////////////////////////////////////////////////////////////////////////
    // Generic functions
    ///////////////////////////////////////////////////////////////////////////

    // A generic function takes the adapters of its type arguments as parameters, which a property
    // or an operator has no room for. A factory creates a composite, which has none.
    private val ServiceFunction.takesAdapters: Boolean
        get() = kind == FunctionKind.Regular || kind == FunctionKind.Extension

    // T, then its reference TReference, for each type parameter.
    private fun ServiceFunction.typeVariables(): List<TypeVariableName> =
        signature.typeParameters.flatMap { parameter ->
            val name = parameter.name
            listOf(TypeVariableName(name.asString()), ServiceType.Generic(name).reference())
        }

    // The adapter of each type argument, like @TypeArgumentAdapter t: Adapter<T, TReference>.
    // The marker makes the plugin check the type argument where the function is called.
    private fun ServiceFunction.adapterParameters(): List<ParameterSpec> =
        signature.typeParameters.map { parameter ->
            val name = parameter.name
            val value = TypeVariableName(name.asString())
            val reference = ServiceType.Generic(name).reference()
            val transfer = Remex.Adapter.adapter.className()

            ParameterSpec.builder(adapterName(name), transfer.parameterizedBy(value, reference))
                .addAnnotation(Remex.Annotation.typeArgumentAdapter.className())
                .build()
        }

    // Named like its type parameter, unless a parameter of the function already is.
    private fun ServiceFunction.adapterName(parameter: Name): String {
        val name = parameter.asString().replaceFirstChar(Char::lowercaseChar)
        val taken = signature.parameters.any { it.first.asString() == name }

        return if (taken) "${name}Adapter" else name
    }

    // The reference of a value of a type parameter and the adapter of its type argument, t. Null
    // for any other type, or for a nullable type parameter, which is no plain value.
    private fun ServiceFunction.typeArgument(type: SignatureType): Pair<TypeName, CodeBlock>? {
        val name = type.parameter?.takeIf { !type.nullable } ?: return null
        val adapter = CodeBlock.of("%N", adapterName(name))

        return ServiceType.Generic(name).reference() to adapter
    }

    // The adapters GenericFunction.invocable takes: those of the type arguments, then that of the
    // input, then that of the output. A function that takes or gives nothing has the unit adapter
    // there, like a flow function, which emits into the collector its input ends with.
    private fun ServiceFunction.invocableAdapters(): CodeBlock? {
        val typeArguments = signature.typeParameters.map { parameter ->
            CodeBlock.of("%N", adapterName(parameter.name))
        }

        val receiver = signature.receiver?.takeIf { objectReceiver == null }
        val plain = signature.values.singleOrNull()?.second ?: receiver
        val unit = CodeBlock.of("%T", Remex.Adapter.unitAdapter.className())

        val inputAdapter = when {
            input is ServiceArguments -> signatureAdapter(inputSignature)
            plain != null -> exportAdapter(plain, function = this) ?: return null
            else -> unit
        }

        val outputAdapter = when {
            flow || signature.output.classId == StandardClassIds.Unit -> unit
            output is ServiceValue -> signatureAdapter(outputSignature)
            else -> exportAdapter(signature.output, function = this) ?: return null
        }

        val adapters = CodeBlock.of("listOf(%L)", typeArguments.joinToCode())
        return listOf(adapters, inputAdapter, outputAdapter).joinToCode()
    }

    // The reference a program holds for a value of a generic function: TReference for a type
    // parameter, inside the collections and generic models holding one, the twin of any other.
    private fun ServiceFunction.programType(type: SignatureType): TypeName? {
        val reference = programReference(type) ?: return null
        val optional = Remex.Reference.optional.className()

        return if (type.nullable) optional.parameterizedBy(reference) else reference
    }

    private fun ServiceFunction.programReference(type: SignatureType): TypeName? {
        type.parameter?.let { return ServiceType.Generic(it).reference() }

        // A callback of the client keeps its Kotlin type, like suspend (T) -> Boolean.
        if (type.isLambda && type.holdsTypeParameter) {
            val callback = type.valueTypeName().copy(nullable = false)
            return Remex.Reference.clientCallback.className().parameterizedBy(callback)
        }

        if (!type.holdsTypeParameter) {
            val nonNull = SignatureType(type.classId, nullable = false, type.arguments)
            val field = ModelTwin.field(nonNull.wire(), session) as? TwinField.Mapped

            return field?.type?.typeName(session)
        }

        val arguments = type.arguments.map { programType(it) ?: return null }

        val container = when (type.classId) {
            StandardClassIds.List, StandardClassIds.Collection, StandardClassIds.Iterable -> {
                Remex.Reference.list
            }

            StandardClassIds.Set -> Remex.Reference.set
            StandardClassIds.Map -> Remex.Reference.map
            StandardClassIds.Array -> Remex.Reference.array
            Kotlinx.Coroutines.Flow.flow -> Remex.Reference.flow
            Kotlinx.Coroutines.Flow.flowCollector -> Remex.Reference.flowCollector
            in KotlinTuples -> KotlinTuples.getValue(type.classId)
            else -> null
        }

        if (container != null) {
            return container.className().parameterizedBy(arguments)
        }

        // The twin of a generic model has the Kotlin type of each type argument, then its twin.
        val model = ServiceType.Model(type.classId)
        val twin = model.twin

        val interleaved = type.arguments.zip(arguments) { argument, reference ->
            listOf(argument.valueTypeName(), reference)
        }

        return twin.className().parameterizedBy(interleaved.flatten())
    }

    // The Kotlin type a direct call takes or returns: T for a type parameter, as declared.
    private fun SignatureType.valueTypeName(): TypeName {
        parameter?.let { return TypeVariableName(it.asString()).copy(nullable = nullable) }

        if (!holdsTypeParameter) {
            return wire().typeName(session)
        }

        val arguments = arguments.map { it.valueTypeName() }

        // A callback of the client, like suspend (T) -> Boolean.
        if (isLambda) {
            val values = arguments.dropLast(1).map(ParameterSpec::unnamed)
            val lambda = LambdaTypeName.get(parameters = values, returnType = arguments.last())

            return lambda.copy(nullable = nullable, suspending = isSuspendLambda)
        }

        return classId.className().parameterizedBy(arguments).copy(nullable = nullable)
    }

    // Whether the type is comparable with itself, like Kotlin's Comparable<Type>.
    private fun ClassId.comparable(): Boolean {
        val type = constructClassLikeType()
        val comparable = StandardClassIds.Comparable.constructClassLikeType(arrayOf(type))

        return type.isSubtypeOf(comparable, session)
    }

    // TypeObjects, the objects of a hierarchy in the DSL package.
    private fun sealedObjectsName(type: ClassId): MemberName = MemberName(
        ClientServiceNames.dsl(clientService).asString(),
        type.relativeClassName.pathSegments().joinToString("") { it.asString() } + "Objects"
    )

    ///////////////////////////////////////////////////////////////////////////
    // Utilities
    ///////////////////////////////////////////////////////////////////////////

    private fun contexts(scope: TypeName?): List<ContextParameter> = listOfNotNull(
        ContextParameter(ClientServiceNames.providerContext.asString(), provider),
        scope?.let { ContextParameter(ClientServiceNames.scopeContext.asString(), it) }
    )

    // The scope of a program: a block for one giving nothing, an expression for any other, a
    // property included, whose setter writes its statement in a block of its own.
    private val ApiProgram.scope: TypeName
        get() = if (returns == UNIT && !property) blockScope else expressionScope

    // provider[Service], the stub of the client service
    private fun implementation(): CodeBlock =
        CodeBlock.of("%N[%T]", ClientServiceNames.providerContext.asString(), serviceName)

    // The constructor parameters of a twin, or null when they cannot be read.
    private fun fields(twin: ClassId): List<ParameterSpec>? {
        val symbol = session.symbolProvider.getClassLikeSymbolByClassId(twin) as? FirClassSymbol<*>
            ?: return null

        val constructor = symbol.primaryConstructorIfAny(session) ?: return null

        return constructor.valueParameterSymbols.map { parameter ->
            ParameterSpec(parameter.name.asString(), parameter.resolvedReturnType.typeName(session))
        }
    }

    // An argument that a program passes. A defaulted one left out is Null, a given one Optional.
    private fun argument(field: ParameterSpec): CodeBlock = if (field.defaultValue == null) {
        CodeBlock.of("%N", field)
    } else {
        CodeBlock.of("%N?.let { Optional(it) } ?: Null", field)
    }

    // A vararg also takes an array the program holds, like Kotlin's spread *array, which varargOf
    // passes on. A vararg of a type parameter is left out, an array being a value of it too.
    private fun ApiProgram.withArray(): ApiProgram? {
        val vararg = parameters.firstOrNull { KModifier.VARARG in it.modifiers } ?: return null

        if (vararg.type is LambdaTypeName || vararg.type is TypeVariableName) {
            return null
        }

        val type = Remex.Reference.array.className().parameterizedBy(vararg.type)
        val array = ParameterSpec(vararg.name, type)

        return copy(parameters = parameters.map { if (it === vararg) array else it })
    }

    // A vararg parameter takes the references of its elements, like Kotlin's, which become the
    // array its input holds. An empty one of builtins gets the type of its elements from their
    // adapter.
    private fun ServiceFunction.programParameter(
        field: ParameterSpec
    ): Pair<ParameterSpec, CodeBlock> {
        val element = varargElement(field).takeIf { signature.typeParameters.isEmpty() }
            ?: return field to argument(field)

        val array = signature.parameters.first { it.first.asString() == field.name }.second
        val type = array.varargElement ?: return field to argument(field)

        return varargParameter(field.name, element, builtinAdapter(type.classId, type.nullable))
    }

    // vararg name: Element, passed as scope.varargOf(name, adapter), the adapter giving the type of
    // the elements of an empty one.
    private fun varargParameter(
        name: String,
        element: TypeName,
        adapter: CodeBlock?
    ): Pair<ParameterSpec, CodeBlock> {
        val elements = ParameterSpec.builder(name, element, KModifier.VARARG).build()
        val scope = ClientServiceNames.scopeContext.asString()
        val varargOf = Remex.Client.Adapter.varargOf
        val member = MemberName(varargOf.packageName.asString(), varargOf.callableName.asString())

        val argument = when (adapter) {
            null -> CodeBlock.of("%N.%M(%N)", scope, member, elements)
            else -> CodeBlock.of("%N.%M(%N, %L)", scope, member, elements, adapter)
        }

        return elements to argument
    }

    // ConcreteCatchable<Model, Model.Reference>, or Catchable when abstract
    private fun catchable(fault: ServiceFault): TypeName {
        val model = ServiceType.Model(fault.model)

        return fault.catchable().className()
            .parameterizedBy(model.model.className(), model.twin.className())
    }
}

// A program called on its input, or on the first of its arguments.
private class ExtensionCall(
    val receiver: TypeName,
    val parameters: List<ParameterSpec>,
    val argument: CodeBlock
)

private val Comparisons = listOf("LessThan", "LessThanOrEqual", "GreaterThan", "GreaterThanOrEqual")

// The adapter of each type holding elements of one type, built from the adapter of an element.
private val ElementAdapters = mapOf(
    StandardClassIds.List to Remex.Adapter.listAdapter,
    StandardClassIds.Set to Remex.Adapter.setAdapter,
    Kotlinx.Coroutines.Flow.flow to Remex.Adapter.flowAdapter,
    Kotlinx.Coroutines.Flow.flowCollector to Remex.Adapter.collectorAdapter
)

///////////////////////////////////////////////////////////////////////////
// KDoc
///////////////////////////////////////////////////////////////////////////

// The KDoc of the generated declarations that no declaration of the service documents, worded
// like their hand-written counterparts.

private const val LITERAL_KDOC = "Returns [value] as a constant of the program."

private const val CAUSE_KDOC = "the throwable that caused the fault, if any"

private const val SubjectWhenKDoc = """
    Runs the first branch that [value] matches, like Kotlin's `when` with a subject, which is
    read once. A branch takes the values that it equals, and the collections that hold it.
    `Else` runs when none does.
""".trimIndent()

private const val RangeWhenKDoc = """
    Runs the first branch that [value] matches, like Kotlin's `when` with a subject, which is
    read once. A branch takes the values that it equals, and the collections or the ranges that
    hold it. `Else` runs when none does.
""".trimIndent()

private const val EnumWhenKDoc = """
    Runs the first branch that [value] matches, like Kotlin's `when` on an enum, which is read
    once. A branch takes the entries that it equals, and the collections or the ranges that hold
    it. Like Kotlin's, it covers every entry with `Equals` or takes an `Else`, and gives its
    value without one when it covers them all.
""".trimIndent()

private const val SealedObjectIsKDoc = """
    Tells whether it is [value], like Kotlin's `is`: the object itself, or any object of the
    class of a companion.
""".trimIndent()

private const val SealedObjectWhenKDoc = """
    Runs the first branch that [value] matches, like Kotlin's `when` on a sealed hierarchy of
    objects. Like Kotlin's, it covers every object or takes an `Else`, and gives its value
    without one when it covers them all.
""".trimIndent()

private const val NullableSealedObjectWhenKDoc = """
    Runs the first branch that [value] matches, like Kotlin's `when` on a nullable object of a
    sealed hierarchy. A null value runs the branch of `Is(Null)`, or the `Else`. Like Kotlin's,
    it covers every object and `Null`, or takes an `Else`.
""".trimIndent()
