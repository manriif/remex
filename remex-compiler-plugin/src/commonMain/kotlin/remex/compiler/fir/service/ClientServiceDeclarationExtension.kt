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
import org.jetbrains.kotlin.fir.extensions.FirDeclarationGenerationExtension
import org.jetbrains.kotlin.fir.extensions.FirDeclarationPredicateRegistrar
import org.jetbrains.kotlin.fir.extensions.MemberGenerationContext
import org.jetbrains.kotlin.fir.extensions.NestedClassGenerationContext
import org.jetbrains.kotlin.fir.extensions.predicateBasedProvider
import org.jetbrains.kotlin.fir.plugin.createCompanionObject
import org.jetbrains.kotlin.fir.plugin.createConstructor
import org.jetbrains.kotlin.fir.plugin.createDefaultPrivateConstructor
import org.jetbrains.kotlin.fir.plugin.createMemberFunction
import org.jetbrains.kotlin.fir.plugin.createMemberProperty
import org.jetbrains.kotlin.fir.plugin.createNestedClass
import org.jetbrains.kotlin.fir.symbols.impl.FirClassLikeSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirClassSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirConstructorSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirNamedFunctionSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirPropertySymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirRegularClassSymbol
import org.jetbrains.kotlin.fir.types.ConeClassLikeType
import org.jetbrains.kotlin.fir.types.ConeKotlinType
import org.jetbrains.kotlin.fir.types.constructClassLikeType
import org.jetbrains.kotlin.name.CallableId
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.Name
import org.jetbrains.kotlin.name.SpecialNames.DEFAULT_NAME_FOR_COMPANION_OBJECT
import org.jetbrains.kotlin.name.SpecialNames.INIT
import org.jetbrains.kotlin.name.StandardClassIds
import remex.compiler.Remex
import remex.compiler.Remex.Annotation.ClientService
import remex.compiler.Remex.Client.Service.ClientEntryRegistrars
import remex.compiler.Remex.Client.Service.ClientStubFactory
import remex.compiler.fir.adapter.ModelTwin
import remex.compiler.fir.adapter.TwinField
import remex.compiler.fir.getsCompanion
import remex.compiler.fir.isCompanion
import remex.compiler.fir.isGeneratedBy
import remex.compiler.fir.outerClass

internal class ClientServiceDeclarationExtension(session: FirSession) :
    FirDeclarationGenerationExtension(session) {

    override fun FirDeclarationPredicateRegistrar.registerPredicates() {
        register(ClientService.predicate)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Nested declarations
    ///////////////////////////////////////////////////////////////////////////

    override fun getNestedClassifiersNames(
        classSymbol: FirClassSymbol<*>,
        context: NestedClassGenerationContext
    ): Set<Name> {
        if (classSymbol !is FirRegularClassSymbol || !classSymbol.isClientService) {
            return emptySet()
        }

        val names = mutableSetOf(ClientServiceNames.provider, ClientServiceNames.stub)

        if (classSymbol.getsCompanion(Key)) {
            names += DEFAULT_NAME_FOR_COMPANION_OBJECT
        }

        return names
    }

    override fun generateNestedClassLikeDeclaration(
        owner: FirClassSymbol<*>,
        name: Name,
        context: NestedClassGenerationContext
    ): FirClassLikeSymbol<*>? {
        if (owner !is FirRegularClassSymbol || !owner.isClientService) {
            return null
        }

        val service = owner.classId.constructClassLikeType()
        val stub = owner.classId.createNestedClassId(ClientServiceNames.stub)
            .constructClassLikeType()

        val classLike = when (name) {
            // Every environment holds the stdlib, so the inline functions of a client service call
            // its functions, like Kotlin code calls the standard library.
            ClientServiceNames.provider -> {
                createNestedClass(owner, name, Key, INTERFACE) {
                    modality = ABSTRACT

                    if (owner.classId != Remex.Client.Stdlib.clientService) {
                        superType(StdlibProvider)
                    }
                }
            }

            ClientServiceNames.stub -> createNestedClass(owner, name, Key)

            DEFAULT_NAME_FOR_COMPANION_OBJECT -> createCompanionObject(owner, Key) {
                val factory = ClientStubFactory.classId
                superType(factory.constructClassLikeType(arrayOf(service, stub)))
            }

            else -> return null
        }

        return classLike.symbol
    }

    // The stub takes names only, so a service from source needs no resolved arguments.
    override fun getCallableNamesForClass(
        classSymbol: FirClassSymbol<*>,
        context: MemberGenerationContext
    ): Set<Name> {
        val service = classSymbol.clientService ?: return emptySet()

        return when {
            classSymbol.isCompanion -> {
                setOfNotNull(INIT.takeIf { classSymbol.isGenerated }, ClientStubFactory.create)
            }

            !classSymbol.isGenerated -> emptySet()
            classSymbol.name == ClientServiceNames.provider -> setOf(ClientServiceNames.get)

            classSymbol.name == ClientServiceNames.stub -> {
                setOf(INIT, ClientServiceNames.service) + service.implementationNames()
            }

            else -> emptySet()
        }
    }

    override fun generateConstructors(
        context: MemberGenerationContext
    ): List<FirConstructorSymbol> {
        val owner = context.owner.takeIf { it.isGenerated && it.clientService != null }
            ?: return emptyList()

        val constructor = when {
            owner.isCompanion -> createDefaultPrivateConstructor(owner, Key)

            owner.name == ClientServiceNames.stub -> createConstructor(
                owner = owner,
                key = Key,
                isPrimary = true,
                generateDelegatedNoArgConstructorCall = true
            ) {
                visibility = Visibilities.Internal
                valueParameter(ClientServiceNames.service, owner.clientService!!.classId.type())

                valueParameter(
                    ClientServiceNames.registrars,
                    ClientEntryRegistrars.classId.type()
                )
            }

            else -> return emptyList()
        }

        return listOf(constructor.symbol)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Functions
    ///////////////////////////////////////////////////////////////////////////

    override fun generateFunctions(
        callableId: CallableId,
        context: MemberGenerationContext?
    ): List<FirNamedFunctionSymbol> {
        val owner = context?.owner ?: return emptyList()

        val service = owner.clientService ?: return emptyList()
        val serviceType = service.classId.constructClassLikeType()
        val stubType = service.classId.createNestedClassId(ClientServiceNames.stub).type()

        val isCreate = callableId.callableName == ClientStubFactory.create

        val function = when {
            // override fun create(service: Service, registrars: ClientEntryRegistrars): Stub
            owner.isCompanion && isCreate -> {
                createMemberFunction(owner, Key, callableId.callableName, stubType) {
                    status { isOverride = true }
                    valueParameter(ClientServiceNames.service, serviceType)

                    valueParameter(
                        ClientServiceNames.registrars,
                        ClientEntryRegistrars.classId.type()
                    )
                }
            }

            !owner.isGenerated -> return emptyList()

            owner.name == ClientServiceNames.provider -> {
                createMemberFunction(owner, Key, ClientServiceNames.get, stubType) {
                    modality = ABSTRACT
                    status { isOperator = true }
                    valueParameter(ClientServiceNames.key, service.companion.type())
                }
            }

            else -> return emptyList()
        }

        return listOf(function.symbol)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Properties
    ///////////////////////////////////////////////////////////////////////////

    // val service: Service, the instance the stub calls for faults and inline functions
    // internal val name$key: Invocable<Input, Import, Export, Output>, or GenericFunction for a
    // function with type parameters, whose invocable each call makes
    // internal val fault$index: ConcreteCatchable<Model, Model.Reference>, or Catchable when
    // abstract
    override fun generateProperties(
        callableId: CallableId,
        context: MemberGenerationContext?
    ): List<FirPropertySymbol> {
        val owner = context?.owner?.takeIf { it.isGenerated && it.name == ClientServiceNames.stub }
            ?: return emptyList()

        val clientService = owner.clientService ?: return emptyList()

        if (callableId.callableName == ClientServiceNames.service) {
            val type = clientService.classId.type()
            return listOf(createMemberProperty(owner, Key, ClientServiceNames.service, type).symbol)
        }

        val service = clientService.implementedService(session) ?: return emptyList()

        val functions = service.functions.filter { function ->
            ClientServiceNames.property(function.name, function.key) == callableId.callableName
        }.map { function ->
            if (function.signature.typeParameters.isNotEmpty()) {
                return@map Remex.Client.GenericFunction.classId.type()
            }

            val [input, import] = when (val input = function.input) {
                is ServiceArguments -> ArgumentValues to Remex.Adapter.arguments.type()
                is ServiceType -> input.value() to input.reference()
            }

            val [output, export] = when (val output = function.output) {
                is ServiceValue -> output.type to output.reference(session)
                is ServiceType -> output.value() to output.reference()
            }

            val types = arrayOf(input, import, export, output)
            Remex.Client.Invocable.classId.constructClassLikeType(types)
        }

        val faults = service.faults.filterIndexed { index, fault ->
            ClientServiceNames.property(fault.name, index.toString()) == callableId.callableName
        }.map { fault ->
            val model = ServiceType.Model(fault.model)
            fault.catchable().type(model.model.type(), model.twin.type())
        }

        return (functions + faults).map { type ->
            createMemberProperty(owner, Key, callableId.callableName, type) {
                visibility = Visibilities.Internal
            }.symbol
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Utilities
    ///////////////////////////////////////////////////////////////////////////

    // Names only, so a service from source does not need its annotation arguments resolved.
    private fun FirRegularClassSymbol.implementationNames(): List<Name> {
        val names = implementedServiceNames(session) ?: return emptyList()

        val functions = names.functions.map { [name, key] ->
            ClientServiceNames.property(name, key)
        }

        val faults = names.faults.mapIndexed { index, name ->
            ClientServiceNames.property(name, index.toString())
        }

        return functions + faults
    }

    private val FirClassSymbol<*>.isClientService: Boolean
        get() = session.predicateBasedProvider.matches(ClientService.predicate, this)

    private val FirClassSymbol<*>.isGenerated: Boolean
        get() = isGeneratedBy(Key)

    // The client service owning this generated declaration or companion.
    private val FirClassSymbol<*>.clientService: FirRegularClassSymbol?
        get() = outerClass(session)?.takeIf { it.isClientService }

    private val FirClassSymbol<*>.companion: ClassId
        get() = classId.createNestedClassId(DEFAULT_NAME_FOR_COMPANION_OBJECT)

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    companion object Key : GeneratedDeclarationKey()
}

///////////////////////////////////////////////////////////////////////////
// Types
///////////////////////////////////////////////////////////////////////////

private val StdlibProvider = Remex.Client.Stdlib.clientService
    .createNestedClassId(ClientServiceNames.provider)
    .constructClassLikeType()

// Array<Any?>, the arguments of a direct call in the order of the parameters.
private val ArgumentValues: ConeClassLikeType = StandardClassIds.Array.type(
    StandardClassIds.Any.constructClassLikeType(emptyArray(), isMarkedNullable = true)
)

/**
 * The reference that a program holds a value of the type as. A generic function has no
 * invocable of its own, so no type of a type parameter.
 */
internal fun ServiceType.reference(): ConeClassLikeType = when (this) {
    None -> StandardClassIds.Unit.type()
    is ServiceType.Generic -> error("A generic function has no invocable of its own")
    is Builtin -> reference.type()
    is Model -> twin.type()
    is Resource -> Remex.Reference.resource.type(type.type())
    is Handle -> Remex.Reference.handle.type(type.type())
    is Composite -> Remex.Reference.composite.type(type.type(), mapperType())
}

// A value that has no reference is reported where it is declared.
private fun ServiceValue.reference(session: FirSession): ConeKotlinType =
    (ModelTwin.field(type, session) as? TwinField.Mapped)?.type ?: StandardClassIds.Any.type()

// The mapper of an enum or of a sealed hierarchy of objects is generic, like EnumMapper<Status>.
private fun ServiceType.Composite.mapperType(): ConeClassLikeType =
    if (mapper.isAutomaticMapper) mapper.type(mapped.type()) else mapper.type()
