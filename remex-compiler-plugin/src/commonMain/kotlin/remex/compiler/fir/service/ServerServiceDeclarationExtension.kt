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
package remex.compiler.fir.service

import org.jetbrains.kotlin.GeneratedDeclarationKey
import org.jetbrains.kotlin.descriptors.Visibilities
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.declarations.FirTypeParameterRef
import org.jetbrains.kotlin.fir.extensions.ExperimentalTopLevelDeclarationsGenerationApi
import org.jetbrains.kotlin.fir.extensions.FirDeclarationGenerationExtension
import org.jetbrains.kotlin.fir.extensions.FirDeclarationPredicateRegistrar
import org.jetbrains.kotlin.fir.extensions.MemberGenerationContext
import org.jetbrains.kotlin.fir.extensions.NestedClassGenerationContext
import org.jetbrains.kotlin.fir.extensions.predicateBasedProvider
import org.jetbrains.kotlin.fir.plugin.createCompanionObject
import org.jetbrains.kotlin.fir.plugin.createDefaultPrivateConstructor
import org.jetbrains.kotlin.fir.plugin.createMemberFunction
import org.jetbrains.kotlin.fir.plugin.createMemberProperty
import org.jetbrains.kotlin.fir.plugin.createNestedClass
import org.jetbrains.kotlin.fir.plugin.createTopLevelClass
import org.jetbrains.kotlin.fir.symbols.impl.FirClassLikeSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirClassSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirConstructorSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirNamedFunctionSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirPropertySymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirRegularClassSymbol
import org.jetbrains.kotlin.fir.types.ConeKotlinType
import org.jetbrains.kotlin.fir.types.constructClassLikeType
import org.jetbrains.kotlin.name.CallableId
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.JvmStandardClassIds
import org.jetbrains.kotlin.name.Name
import org.jetbrains.kotlin.name.SpecialNames.DEFAULT_NAME_FOR_COMPANION_OBJECT
import org.jetbrains.kotlin.name.SpecialNames.INIT
import org.jetbrains.kotlin.name.StandardClassIds
import remex.compiler.Remex
import remex.compiler.Remex.Annotation.ServerService
import remex.compiler.Remex.Server.Service.ServerEntryRegistrars
import remex.compiler.Remex.Server.Service.ServerServiceDefinition
import remex.compiler.fir.getsCompanion
import remex.compiler.fir.isCompanion
import remex.compiler.fir.isGeneratedBy
import remex.compiler.fir.outerClass

/**
 * Declares the interfaces a server service implements: its functions, those of each marker, and
 * its handle helpers. Also its definition companion, which registers the entries of an instance.
 */
internal class ServerServiceDeclarationExtension(session: FirSession) :
    FirDeclarationGenerationExtension(session) {

    override fun FirDeclarationPredicateRegistrar.registerPredicates() {
        register(ServerService.predicate)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Interfaces
    ///////////////////////////////////////////////////////////////////////////

    @OptIn(ExperimentalTopLevelDeclarationsGenerationApi::class)
    override fun getTopLevelClassIds(): Set<ClassId> = serverServices().flatMapTo(mutableSetOf()) {
        listOf(it.functions, it.handles)
    }

    // Internal like an internal server service, public otherwise.
    @OptIn(ExperimentalTopLevelDeclarationsGenerationApi::class)
    override fun generateTopLevelClassLikeDeclaration(classId: ClassId): FirClassLikeSymbol<*>? {
        val serverService = serverServices().firstOrNull {
            it.functions == classId || it.handles == classId
        } ?: return null

        val internal = serverService.rawStatus.visibility == Visibilities.Internal

        return createTopLevelClass(classId, Key, INTERFACE) {
            modality = ABSTRACT
            visibility = if (internal) Visibilities.Internal else Visibilities.Public
        }.symbol
    }

    ///////////////////////////////////////////////////////////////////////////
    // Nested classes
    ///////////////////////////////////////////////////////////////////////////

    // The companion of a server service, or the marker interfaces of its functions interface.
    override fun getNestedClassifiersNames(
        classSymbol: FirClassSymbol<*>,
        context: NestedClassGenerationContext
    ): Set<Name> {
        classSymbol.functionsOf?.let { serverService ->
            val names = serverService.implementedServiceNames(session) ?: return emptySet()
            return names.markers.mapTo(mutableSetOf()) { it.shortClassName }
        }

        val needsCompanion = classSymbol is FirRegularClassSymbol &&
                classSymbol.isServerService &&
                classSymbol.getsCompanion(Key)

        return if (needsCompanion) setOf(DEFAULT_NAME_FOR_COMPANION_OBJECT) else emptySet()
    }

    override fun generateNestedClassLikeDeclaration(
        owner: FirClassSymbol<*>,
        name: Name,
        context: NestedClassGenerationContext
    ): FirClassLikeSymbol<*>? {
        if (owner.functionsOf != null) {
            return createNestedClass(owner, name, Key, INTERFACE) {
                modality = ABSTRACT
            }.symbol
        }

        if (owner !is FirRegularClassSymbol || !owner.isServerService) {
            return null
        }

        if (name != DEFAULT_NAME_FOR_COMPANION_OBJECT) {
            return null
        }

        val serverService = owner.classId.constructClassLikeType()

        return createCompanionObject(owner, Key) {
            val definition = ServerServiceDefinition.classId
            superType(definition.constructClassLikeType(arrayOf(serverService)))
        }.symbol
    }

    override fun generateConstructors(
        context: MemberGenerationContext
    ): List<FirConstructorSymbol> {
        val owner = context.owner

        if (!owner.isGenerated || owner.serverService == null) {
            return emptyList()
        }

        return listOf(createDefaultPrivateConstructor(owner, Key).symbol)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Members
    ///////////////////////////////////////////////////////////////////////////

    // The interfaces take names only, so a service from source needs no resolved arguments.
    // The functions interface holds the functions of the service body, each marker interface
    // those its marker declares, and the handles interface the helpers.
    override fun getCallableNamesForClass(
        classSymbol: FirClassSymbol<*>,
        context: MemberGenerationContext
    ): Set<Name> {
        classSymbol.declaring?.let { [serverService, marker] ->
            val names = serverService.implementedServiceNames(session) ?: return emptySet()
            return names.members[marker].orEmpty()
        }

        classSymbol.handlesOf?.let { serverService ->
            val resources = serverService.resourceBindings(session).isNotEmpty()
            val handles = serverService.handleBindings(session).isNotEmpty()

            return setOfNotNull(
                ServerServiceNames.asHandle.takeIf { resources || handles },
                ServerServiceNames.resource.takeIf { resources },
                ServerServiceNames.value.takeIf { handles }
            )
        }

        if (!classSymbol.isCompanion || classSymbol.serverService == null) {
            return emptySet()
        }

        return setOfNotNull(
            INIT.takeIf { classSymbol.isGenerated },
            ServerServiceDefinition.register
        )
    }

    // The interface functions of this name, the helpers, or the register function of the companion.
    override fun generateFunctions(
        callableId: CallableId,
        context: MemberGenerationContext?
    ): List<FirNamedFunctionSymbol> {
        val owner = context?.owner ?: return emptyList()
        val name = callableId.callableName

        owner.declaring?.let { [serverService, marker] ->
            val service = serverService.implementedService(session) ?: return emptyList()
            val bindings = serverService.bindings()

            val functions = service.functions.filter {
                it.name == name && it.signature.marker == marker && !it.signature.serverProperty
            }

            return functions.map { signature(owner, it.signature, bindings, service) }
        }

        owner.handlesOf?.let { serverService ->
            if (name != ServerServiceNames.asHandle) {
                return emptyList()
            }

            val resourceHandles = serverService.resourceBindings(session)
                .map { [marker, resource] ->
                    asHandle(owner, marker, resource, Remex.Handle.resourceHandle)
                }

            val serverHandles = serverService.handleBindings(session).map { [marker, type] ->
                asHandle(owner, marker, type, Remex.Handle.serverHandle)
            }

            return resourceHandles + serverHandles
        }

        return listOfNotNull(register(owner, callableId))
    }

    // The resource of each handle the server service may hold, read by bound marker, and the
    // properties of the service body.
    override fun generateProperties(
        callableId: CallableId,
        context: MemberGenerationContext?
    ): List<FirPropertySymbol> {
        val owner = context?.owner ?: return emptyList()

        owner.handlesOf?.let { serverService ->
            return when (callableId.callableName) {
                ServerServiceNames.resource -> serverService.resourceBindings(session)
                    .map { [marker, resource] ->
                        held(owner, marker, resource, Remex.Handle.resourceHandle)
                    }

                ServerServiceNames.value -> serverService.handleBindings(session)
                    .map { [marker, type] ->
                        held(owner, marker, type, Remex.Handle.serverHandle)
                    }

                else -> emptyList()
            }
        }

        val [serverService, marker] = owner.declaring ?: return emptyList()

        if (marker != null) {
            return emptyList()
        }

        val service = serverService.implementedService(session) ?: return emptyList()
        val bindings = serverService.bindings()

        val accessors = service.functions.map { it.signature }.filter {
            it.serverProperty && it.name == callableId.callableName
        }

        return accessors.filter { !it.setter }.map { getter ->
            val variable = accessors.any { it.setter }
            property(owner, getter, variable, bindings, service)
        }
    }

    // val name: Output, abstract, from a property of the service body without a receiver, or a
    // var when the service declares it so.
    private fun property(
        owner: FirClassSymbol<*>,
        property: SignatureFunction,
        variable: Boolean,
        bindings: Map<ClassId, ClassId>,
        service: ServiceDescription
    ): FirPropertySymbol {
        fun SignatureType.bound() = server(bindings, service.resources, service.handles)

        return createMemberProperty(
            owner = owner,
            key = Key,
            name = property.name,
            returnType = property.output.bound(),
            isVal = !variable,
            hasBackingField = false
        ) {
            modality = ABSTRACT
        }.symbol
    }

    // fun Resource.asHandle(): ResourceHandle<Marker>, for an output or an emitted model.
    private fun asHandle(
        owner: FirClassSymbol<*>,
        marker: ClassId,
        resource: ClassId,
        handleType: ClassId
    ): FirNamedFunctionSymbol {
        val handle = handleType.constructClassLikeType(arrayOf(marker.type()))

        return createMemberFunction(owner, Key, ServerServiceNames.asHandle, handle) {
            modality = OPEN
            extensionReceiverType(resource.type())
        }.symbol
    }

    // val ResourceHandle<Marker>.resource: Resource, or val ServerHandle<Marker>.value: Concrete,
    // for a nested input. Each getter has its own JVM name, the handles of every marker erase to
    // the same type.
    private fun held(
        owner: FirClassSymbol<*>,
        marker: ClassId,
        resource: ClassId,
        handleType: ClassId
    ): FirPropertySymbol {
        val handle = handleType.constructClassLikeType(arrayOf(marker.type()))
        val server = handleType == Remex.Handle.serverHandle
        val name = if (server) ServerServiceNames.value else ServerServiceNames.resource

        val property = createMemberProperty(
            owner = owner,
            key = Key,
            name = name,
            returnType = resource.type(),
            hasBackingField = false
        ) {
            modality = OPEN
            extensionReceiverType(handle)
        }

        val prefix = if (server) "getValueOf" else "getResourceOf"

        val jvmName = stringAnnotation(
            classId = JvmStandardClassIds.Annotations.JvmName,
            argument = Name.identifier("name"),
            value = "$prefix${marker.shortClassName}"
        )

        property.getter?.replaceAnnotations(listOf(jvmName))

        return property.symbol
    }

    // override fun register(registrars: ServerEntryRegistrars<ServerService>)
    private fun register(
        owner: FirClassSymbol<*>,
        callableId: CallableId
    ): FirNamedFunctionSymbol? {
        val serverService = owner.serverService ?: return null

        if (!owner.isCompanion || callableId.callableName != ServerServiceDefinition.register) {
            return null
        }

        val returnType = StandardClassIds.Unit.constructClassLikeType()
        val registrars = ServerEntryRegistrars.classId.type(serverService.classId.type())

        return createMemberFunction(owner, Key, callableId.callableName, returnType) {
            status { isOverride = true }
            valueParameter(ServerServiceNames.registrars, registrars)
        }.symbol
    }

    // fun name(receiver: Receiver, parameters): Output, abstract, from a function of the service
    // body or a property with a receiver. Taking the receiver as a parameter keeps the
    // implementation from shadowing the function it mirrors, like String.trim(). A marker is
    // bound to its concrete type, in the collections, tuples, maps, flows and lambdas it is part
    // of too. A model keeps its handles. A flow function returns its flow, which the server
    // collects into the caller.
    private fun signature(
        owner: FirClassSymbol<*>,
        function: SignatureFunction,
        bindings: Map<ClassId, ClassId>,
        service: ServiceDescription
    ): FirNamedFunctionSymbol {
        // A generic function keeps its type parameters, the server holding their values as they
        // are.
        fun SignatureType.bound(parameters: List<FirTypeParameterRef>): ConeKotlinType =
            server(bindings, service.resources, service.handles, parameters.byName(session))

        val output = function.output

        return createMemberFunction(owner, Key, function.name, { output.bound(it) }) {
            modality = ABSTRACT

            status { isSuspend = function.suspend }
            function.typeParameters.forEach { typeParameter(it.name) }

            function.receiver?.let { receiver ->
                valueParameter(ServiceNames.receiver, { receiver.bound(it) })
            }

            function.parameters.forEach { [name, type] ->
                valueParameter(name, { type.bound(it) }, isVararg = name == function.vararg)
            }
        }.symbol
    }

    ///////////////////////////////////////////////////////////////////////////
    // Utilities
    ///////////////////////////////////////////////////////////////////////////

    private fun serverServices(): List<FirRegularClassSymbol> = session.predicateBasedProvider
        .getSymbolsByPredicate(ServerService.predicate)
        .filterIsInstance<FirRegularClassSymbol>()

    private val FirRegularClassSymbol.functions: ClassId
        get() = ServerServiceNames.functions(classId)

    private val FirRegularClassSymbol.handles: ClassId
        get() = ServerServiceNames.handles(classId)

    private fun FirRegularClassSymbol.bindings(): Map<ClassId, ClassId> =
        resourceBindings(session) + handleBindings(session)

    // The server service of this generated functions interface.
    private val FirClassSymbol<*>.functionsOf: FirRegularClassSymbol?
        get() {
            if (!isGenerated || classId.isNestedClass) {
                return null
            }

            return serverServices().firstOrNull { it.functions == classId }
        }

    // The server service of this generated handles interface.
    private val FirClassSymbol<*>.handlesOf: FirRegularClassSymbol?
        get() {
            if (!isGenerated || classId.isNestedClass) {
                return null
            }

            return serverServices().firstOrNull { it.handles == classId }
        }

    // The server service of this generated functions or marker interface, and the marker, null
    // for the functions interface.
    private val FirClassSymbol<*>.declaring: Pair<FirRegularClassSymbol, ClassId?>?
        get() {
            if (!isGenerated) {
                return null
            }

            val outer = classId.outerClassId ?: return functionsOf?.let { it to null }
            val serverService = serverServices().firstOrNull { it.functions == outer }
                ?: return null

            val names = serverService.implementedServiceNames(session) ?: return null
            val marker = names.markers.firstOrNull { it.shortClassName == classId.shortClassName }
                ?: return null

            return serverService to marker
        }

    private val FirClassSymbol<*>.isServerService: Boolean
        get() = session.predicateBasedProvider.matches(ServerService.predicate, this)

    private val FirClassSymbol<*>.isGenerated: Boolean
        get() = isGeneratedBy(Key)

    // The server service owning this companion.
    private val FirClassSymbol<*>.serverService: FirRegularClassSymbol?
        get() = outerClass(session)?.takeIf { it.isServerService }

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    companion object Key : GeneratedDeclarationKey()
}

///////////////////////////////////////////////////////////////////////////
// Signatures
///////////////////////////////////////////////////////////////////////////

// A property with a receiver is implemented as a function taking it.
private val SignatureFunction.serverProperty: Boolean
    get() = property && receiver == null
