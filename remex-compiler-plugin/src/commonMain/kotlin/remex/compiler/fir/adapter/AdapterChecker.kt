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

import org.jetbrains.kotlin.KtSourceElement
import org.jetbrains.kotlin.descriptors.ClassKind.OBJECT
import org.jetbrains.kotlin.diagnostics.DiagnosticReporter
import org.jetbrains.kotlin.diagnostics.KtDiagnosticFactory1
import org.jetbrains.kotlin.diagnostics.reportOn
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.analysis.checkers.context.CheckerContext
import org.jetbrains.kotlin.fir.analysis.checkers.declaration.FirDeclarationChecker
import org.jetbrains.kotlin.fir.declarations.FirRegularClass
import org.jetbrains.kotlin.fir.declarations.getAnnotationByClassId
import org.jetbrains.kotlin.fir.declarations.getSealedClassInheritors
import org.jetbrains.kotlin.fir.declarations.hasAnnotation
import org.jetbrains.kotlin.fir.declarations.primaryConstructorIfAny
import org.jetbrains.kotlin.fir.declarations.processAllDeclarations
import org.jetbrains.kotlin.fir.declarations.processAllDeclaredCallables
import org.jetbrains.kotlin.fir.declarations.utils.correspondingValueParameterFromPrimaryConstructor
import org.jetbrains.kotlin.fir.declarations.utils.isAbstract
import org.jetbrains.kotlin.fir.declarations.utils.isInner
import org.jetbrains.kotlin.fir.declarations.utils.isSealed
import org.jetbrains.kotlin.fir.expressions.FirPropertyAccessExpression
import org.jetbrains.kotlin.fir.expressions.resolvedArgumentMapping
import org.jetbrains.kotlin.fir.expressions.unwrapArgument
import org.jetbrains.kotlin.fir.references.FirResolvedNamedReference
import org.jetbrains.kotlin.fir.resolve.defaultType
import org.jetbrains.kotlin.fir.resolve.fullyExpandedType
import org.jetbrains.kotlin.fir.resolve.providers.symbolProvider
import org.jetbrains.kotlin.fir.resolve.toRegularClassSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirClassSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirConstructorSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirPropertySymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirRegularClassSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirValueParameterSymbol
import org.jetbrains.kotlin.fir.types.ConeClassLikeType
import org.jetbrains.kotlin.fir.types.ConeErrorType
import org.jetbrains.kotlin.fir.types.ConeKotlinType
import org.jetbrains.kotlin.fir.types.classId
import org.jetbrains.kotlin.fir.types.isNullableAny
import org.jetbrains.kotlin.fir.types.isSubtypeOf
import org.jetbrains.kotlin.fir.types.type
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.Name
import remex.compiler.KotlinBuiltins
import remex.compiler.KotlinCollections
import remex.compiler.Kotlinx
import remex.compiler.Remex
import remex.compiler.fir.Crossing
import remex.compiler.fir.RemexErrors
import remex.compiler.fir.faultParent
import remex.compiler.fir.flattens
import remex.compiler.fir.heldTypes
import remex.compiler.fir.isSealedCase
import remex.compiler.fir.isSealedModel
import remex.compiler.fir.reinstantiates
import remex.compiler.fir.service.declaredMapper
import remex.compiler.fir.superClass

/**
 * Reports the model fields that Twin cannot map, so generation never sees them.
 */
internal object AdapterChecker : FirDeclarationChecker<FirRegularClass>(Common) {

    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(declaration: FirRegularClass) {
        val session = context.session
        val twins = Twin.All.filter { declaration.hasAnnotation(it.annotation, session) }

        if (twins.isEmpty()) {
            return
        }

        checkAnnotations(declaration, twins, session)

        val fault = FaultTwin in twins
        val sealed = declaration.symbol.isSealedModel(session)

        // A generic model is adapted by an instance its type arguments build, from the adapter
        // of each. Its type parameters stand for any type.
        if (declaration.unsupportedGeneric(sealed, fault)) {
            reportOnTwins(declaration, twins, RemexErrors.UNSUPPORTED_GENERIC_MODEL, session)
            return
        }

        val firstSource = declaration.annotationSource(twins.first(), session)

        // A sealed model is checked through its cases.
        if (sealed && !declaration.isInner) {
            checkSealed(declaration, firstSource, twins, session)
            return
        }

        if (declaration.symbol.isSealedCase(session)) {
            checkCase(declaration, firstSource, session)
        }

        val constructor = declaration.symbol.primaryConstructorIfAny(session)

        if (declaration.invalidKind(constructor, fault)) {
            reportOnTwins(declaration, twins, RemexErrors.INVALID_MODEL, session)
            return
        }

        // Every fault descends from the builtin Throwable fault, through faults only.
        if (fault && declaration.symbol.classId != Remex.Stdlib.throwable) {
            checkFaultParent(declaration, session)
        }

        checkParameters(declaration, constructor, twins, fault, session)
    }

    context(context: CheckerContext, reporter: DiagnosticReporter)
    private fun checkAnnotations(
        declaration: FirRegularClass,
        twins: List<Twin>,
        session: FirSession
    ) {
        // A model and a fault would generate the same nested class.
        if (twins.size > 1) {
            val [first, second] = twins

            reporter.reportOn(
                declaration.annotationSource(second, session),
                RemexErrors.CONFLICTING_MODEL_ANNOTATIONS,
                first.annotation,
                second.annotation
            )
        }

        // A composite of the module would map the class too, itself or through a supertype.
        val mapper = session.declaredMapper(declaration.symbol.classId) ?: return

        twins.forEach { twin ->
            reporter.reportOn(
                declaration.annotationSource(twin, session),
                RemexErrors.COMPOSITE_MODEL,
                twin.annotation,
                mapper
            )
        }
    }

    private fun FirRegularClass.unsupportedGeneric(sealed: Boolean, fault: Boolean): Boolean {
        if (typeParameters.isEmpty()) {
            return false
        }

        val bounded = typeParameters.any { parameter ->
            parameter.symbol.resolvedBounds.any { !it.coneType.isNullableAny }
        }

        return bounded || sealed || fault
    }

    // A fault may be abstract, as a group of faults. An object is a model without fields.
    private fun FirRegularClass.invalidKind(
        constructor: FirConstructorSymbol?,
        fault: Boolean
    ): Boolean {
        val objectModel = classKind == OBJECT

        return constructor == null && !objectModel ||
                classKind != CLASS && !objectModel ||
                (isAbstract || isSealed) && !fault ||
                isInner
    }

    // Each constructor parameter must be a property, of a type every twin maps.
    context(context: CheckerContext, reporter: DiagnosticReporter)
    private fun checkParameters(
        declaration: FirRegularClass,
        constructor: FirConstructorSymbol?,
        twins: List<Twin>,
        fault: Boolean,
        session: FirSession
    ) {
        val properties = mutableSetOf<FirValueParameterSymbol>()

        declaration.processAllDeclarations(session) { symbol ->
            (symbol as? FirPropertySymbol)?.correspondingValueParameterFromPrimaryConstructor?.let(
                properties::add
            )
        }

        // A fault parameter may be passed unchanged to the parent parameter of its name, which
        // the parent holds as a property. It is read back through it, so its type may be wider.
        val inherited = if (fault) declaration.symbol.inheritedProperties(session) else emptyMap()
        val passed = constructor?.passedToParent().orEmpty()

        // Programs read each field through a capitalized property, which two fields may share.
        constructor?.valueParameterSymbols.orEmpty()
            .groupBy { Remex.Adapter.twinProperty(it.name) }
            .forEach { [property, fields] ->
                fields.drop(1).forEach { field ->
                    reporter.reportOn(
                        field.source,
                        RemexErrors.CLASHING_FIELDS,
                        fields.first().name,
                        field.name,
                        property
                    )
                }
            }

        for (parameter in constructor?.valueParameterSymbols.orEmpty()) {
            val inheritedType = inherited[parameter.name]

            val property = parameter in properties ||
                    passed[parameter] == parameter.name &&
                    inheritedType != null &&
                    parameter.resolvedReturnType.isSubtypeOf(inheritedType, session)

            if (!property) {
                reporter.reportOn(
                    parameter.source,
                    RemexErrors.NON_PROPERTY_PARAMETER,
                    parameter.name,
                    twins.first().annotation
                )

                continue
            }

            // The compiler already reports unresolved types.
            if (parameter.resolvedReturnType !is ConeErrorType) {
                checkField(declaration, parameter, twins, fault, session)
            }
        }
    }

    context(context: CheckerContext, reporter: DiagnosticReporter)
    private fun checkField(
        declaration: FirRegularClass,
        parameter: FirValueParameterSymbol,
        twins: List<Twin>,
        fault: Boolean,
        session: FirSession
    ) {
        val type = parameter.resolvedReturnType
        val source = parameter.resolvedReturnTypeRef.source

        // A type parameter stands for itself, any type its uses give it.
        val itself = declaration.symbol.typeParameterSymbols.associateWith { it.defaultType }
        val typeParameters = TypeParameters(twins = itself, types = itself)

        val fields = twins.map { it.field(type, session, typeParameters) }

        // Nothing more is known of a type that no twin maps.
        if (fields.any { it == Unsupported }) {
            reporter.reportOn(source, RemexErrors.UNSUPPORTED_TYPE, type)
            return
        }

        fields.forEach { field ->
            when (field) {
                HotFlow -> reporter.reportOn(source, RemexErrors.HOT_FLOW)
                is Case -> reporter.reportOn(source, RemexErrors.SEALED_CASE_FIELD, field.model)

                is Unannotated -> reporter.reportOn(
                    source,
                    RemexErrors.MISSING_MODEL_ANNOTATION,
                    field.model,
                    listOf(Remex.Annotation.Model.classId)
                )

                // The held types of a fault report its streams.
                is Mapped, Unsupported, Stream -> Unit
            }
        }

        // A model crosses as the leaves of all its fields, so one holding itself through them
        // never ends.
        if (type.flattens(declaration.symbol.classId, session)) {
            reporter.reportOn(
                source,
                RemexErrors.RECURSIVE_MODEL_FIELD,
                declaration.symbol.classId
            )
        }

        // A generic model that holds itself with other type arguments is another model at each
        // level, which its adapter does not follow.
        if (type.reinstantiates(declaration.symbol, session)) {
            reporter.reportOn(source, RemexErrors.OTHER_SELF_ARGUMENTS, declaration.symbol.classId)
        }

        checkHeldTypes(type, source, fault, session)
    }

    context(context: CheckerContext, reporter: DiagnosticReporter)
    private fun reportOnTwins(
        declaration: FirRegularClass,
        twins: List<Twin>,
        error: KtDiagnosticFactory1<ClassId>,
        session: FirSession
    ) {
        twins.forEach { twin ->
            reporter.reportOn(declaration.annotationSource(twin, session), error, twin.annotation)
        }
    }

    private fun FirRegularClass.annotationSource(twin: Twin, session: FirSession) =
        getAnnotationByClassId(twin.annotation, session)?.source

    // What a field holds through its type arguments and nested models, at any depth.
    context(context: CheckerContext, reporter: DiagnosticReporter)
    private fun checkHeldTypes(
        type: ConeKotlinType,
        source: KtSourceElement?,
        fault: Boolean,
        session: FirSession
    ) {
        // A flow element is read from the flow, it has nothing to emit into.
        val element = flowElement(type, session)

        val emitting = element?.heldTypes(session).orEmpty().any { held ->
            held.holders.isNotEmpty() && held.classId == Kotlinx.Coroutines.Flow.flowCollector
        }

        if (element != null && emitting) {
            reporter.reportOn(source, RemexErrors.COLLECTOR_IN_FLOW_ELEMENT, element.classId)
        }

        if (!fault) {
            return
        }

        val held = type.heldTypes(session)

        // A fault outlives the call raising it, so neither it nor its nested models hold a
        // resource.
        if (held.any { it.classId == Remex.Handle.resourceHandle }) {
            reporter.reportOn(source, RemexErrors.RESOURCE_IN_FAULT)
        }

        Crossing.Data.refuses(held)?.let { refused ->
            reporter.reportOn(source, RemexErrors.UNSUPPORTED_FAULT_FIELD, refused.text)
        }
    }

    // Every class below a sealed model holds the annotations of the model, so each twin has its
    // cases. A sealed class below it is checked like it.
    context(context: CheckerContext, reporter: DiagnosticReporter)
    private fun checkSealed(
        declaration: FirRegularClass,
        source: KtSourceElement?,
        twins: List<Twin>,
        session: FirSession
    ) {
        val inheritors = declaration.getSealedClassInheritors(session)

        inheritors.forEach { inheritor ->
            val symbol = session.symbolProvider.getClassLikeSymbolByClassId(inheritor)
                ?: return@forEach

            val missing = twins.filter { !symbol.hasAnnotation(it.annotation, session) }

            if (missing.isNotEmpty()) {
                reporter.reportOn(
                    source,
                    RemexErrors.MISSING_CASE_ANNOTATION,
                    inheritor,
                    missing.map { it.annotation }
                )
            }
        }
    }

    // A case belongs to a single sealed model, which numbers it among its cases.
    context(context: CheckerContext, reporter: DiagnosticReporter)
    private fun checkCase(
        declaration: FirRegularClass,
        source: KtSourceElement?,
        session: FirSession
    ) {
        val parents = declaration.symbol.resolvedSuperTypes.mapNotNull { supertype ->
            (supertype as? ConeClassLikeType)?.toRegularClassSymbol(session)
                ?.takeIf { it.isSealedModel(session) }
        }

        val roots = parents.map { it.sealedRoot(session) }.distinct()

        if (roots.size > 1) {
            reporter.reportOn(
                source,
                RemexErrors.SEALED_CASE_OF_MANY,
                roots.map { it.classId }
            )
        }
    }

    // The topmost sealed model above a sealed model, or itself.
    private fun FirRegularClassSymbol.sealedRoot(session: FirSession): FirRegularClassSymbol {
        val parent = resolvedSuperTypes.firstNotNullOfOrNull { supertype ->
            (supertype as? ConeClassLikeType)?.toRegularClassSymbol(session)
                ?.takeIf { it.isSealedModel(session) }
        }

        return parent?.sealedRoot(session) ?: this
    }

    // The element type of a flow or collection type, null for anything else or a builtin element.
    private fun flowElement(type: ConeKotlinType, session: FirSession): ConeClassLikeType? {
        val flow = type.fullyExpandedType(session) as? ConeClassLikeType ?: return null

        if (flow.classId != Kotlinx.Coroutines.Flow.flow && flow.classId !in KotlinCollections) {
            return null
        }

        val element = flow.typeArguments.singleOrNull()?.type as? ConeClassLikeType
        return element?.takeIf { it.classId !in KotlinBuiltins }
    }

    // A superclass that is not a fault, with a fault above it, would hide part of the tree.
    context(context: CheckerContext, reporter: DiagnosticReporter)
    private fun checkFaultParent(declaration: FirRegularClass, session: FirSession) {
        val superClass = declaration.symbol.superClass(session)

        if (superClass != null && declaration.symbol.faultParent(session) != null) {
            return
        }

        val unannotated = generateSequence(superClass) { it.superClass(session) }
            .any { it.hasAnnotation(Remex.Annotation.Fault.classId, session) }

        if (unannotated) {
            reporter.reportOn(
                declaration.source,
                RemexErrors.UNANNOTATED_FAULT_SUPERCLASS,
                superClass!!.classId
            )
        } else {
            reporter.reportOn(declaration.source, RemexErrors.MISSING_FAULT_PARENT)
        }
    }

    // The parameters passed unchanged to the superclass constructor, with the name of the parent
    // parameter each one fills.
    private fun FirConstructorSymbol.passedToParent(): Map<FirValueParameterSymbol, Name> {
        val mapping = resolvedDelegatedConstructorCall?.resolvedArgumentMapping
            ?: return emptyMap()

        return mapping.entries.mapNotNull { [argument, parent] ->
            val access = argument.unwrapArgument() as? FirPropertyAccessExpression
            val reference = access?.calleeReference as? FirResolvedNamedReference
            val parameter = reference?.resolvedSymbol as? FirValueParameterSymbol

            parameter?.let { it to parent.name }
        }.toMap()
    }

    // The properties of the superclasses, by name.
    private fun FirClassSymbol<*>.inheritedProperties(
        session: FirSession
    ): Map<Name, ConeKotlinType> = buildMap {
        var current = superClass(session)

        while (current != null) {
            current.processAllDeclaredCallables(session) { symbol ->
                if (symbol is FirPropertySymbol) {
                    putIfAbsent(symbol.name, symbol.resolvedReturnType)
                }
            }

            current = current.superClass(session)
        }
    }
}
