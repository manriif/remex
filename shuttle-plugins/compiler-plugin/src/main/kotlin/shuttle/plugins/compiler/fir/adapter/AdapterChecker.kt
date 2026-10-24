package shuttle.plugins.compiler.fir.adapter

import org.jetbrains.kotlin.descriptors.ClassKind
import org.jetbrains.kotlin.diagnostics.DiagnosticReporter
import org.jetbrains.kotlin.diagnostics.reportOn
import org.jetbrains.kotlin.fir.analysis.checkers.MppCheckerKind
import org.jetbrains.kotlin.fir.analysis.checkers.context.CheckerContext
import org.jetbrains.kotlin.fir.analysis.checkers.declaration.FirDeclarationChecker
import org.jetbrains.kotlin.fir.declarations.FirRegularClass
import org.jetbrains.kotlin.fir.declarations.getAnnotationByClassId
import org.jetbrains.kotlin.fir.declarations.hasAnnotation
import org.jetbrains.kotlin.fir.declarations.primaryConstructorIfAny
import org.jetbrains.kotlin.fir.declarations.processAllDeclarations
import org.jetbrains.kotlin.fir.declarations.utils.correspondingValueParameterFromPrimaryConstructor
import org.jetbrains.kotlin.fir.declarations.utils.isAbstract
import org.jetbrains.kotlin.fir.declarations.utils.isInner
import org.jetbrains.kotlin.fir.declarations.utils.isSealed
import org.jetbrains.kotlin.fir.symbols.impl.FirPropertySymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirValueParameterSymbol
import org.jetbrains.kotlin.fir.types.ConeErrorType

// Reports the model fields that Twin cannot map, so generation never sees them.
internal object AdapterChecker : FirDeclarationChecker<FirRegularClass>(MppCheckerKind.Common) {

    private val transfers = mapOf(
        FunctionTransferTwin to listOf(FunctionInputTwin, FunctionOutputTwin),
        ProgramTransferTwin to listOf(ProgramInputTwin, ProgramOutputTwin)
    )

    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(declaration: FirRegularClass) {
        val session = context.session
        val twins = Twin.All.filter { declaration.hasAnnotation(it.annotation, session) }

        if (twins.isEmpty()) {
            return
        }

        fun annotationSource(twin: Twin) =
            declaration.getAnnotationByClassId(twin.annotation, session)?.source

        // Twins sharing a name would generate the same nested class.
        twins.groupBy { it.name }.values.filter { it.size > 1 }.forEach { (first, second) ->
            reporter.reportOn(
                annotationSource(second),
                AdapterErrors.CONFLICTING_MODEL_ANNOTATIONS,
                first.annotation,
                second.annotation
            )
        }

        // A transfer replaces the input and output of its kind.
        transfers.forEach { (transfer, replaced) ->
            val present = replaced.filter { it in twins }

            if (transfer in twins) {
                present.forEach { twin ->
                    reporter.reportOn(
                        annotationSource(twin),
                        AdapterErrors.CONFLICTING_MODEL_ANNOTATIONS,
                        transfer.annotation,
                        twin.annotation
                    )
                }
            } else if (present.size == replaced.size) {
                reporter.reportOn(
                    annotationSource(present.last()),
                    AdapterErrors.TRANSFER_MODEL_EXPECTED,
                    present.first().annotation,
                    present.last().annotation,
                    transfer.annotation
                )
            }
        }

        val constructor = declaration.symbol.primaryConstructorIfAny(session)

        if (
            constructor == null ||
            declaration.classKind != ClassKind.CLASS ||
            declaration.isAbstract ||
            declaration.isSealed ||
            declaration.isInner ||
            declaration.typeParameters.isNotEmpty()
        ) {
            twins.forEach { twin ->
                reporter.reportOn(
                    annotationSource(twin),
                    AdapterErrors.INVALID_MODEL,
                    twin.annotation
                )
            }

            return
        }

        val properties = mutableSetOf<FirValueParameterSymbol>()

        declaration.processAllDeclarations(session) { symbol ->
            (symbol as? FirPropertySymbol)?.correspondingValueParameterFromPrimaryConstructor?.let(
                properties::add
            )
        }

        for (parameter in constructor.valueParameterSymbols) {
            if (parameter !in properties) {
                reporter.reportOn(
                    parameter.source,
                    AdapterErrors.NON_PROPERTY_PARAMETER,
                    parameter.name,
                    twins.first().annotation
                )

                continue
            }

            val type = parameter.resolvedReturnType

            // The compiler already reports unresolved types.
            if (type is ConeErrorType) {
                continue
            }

            val source = parameter.resolvedReturnTypeRef.source
            val fields = twins.map { it to it.field(type, session) }

            val unsupported = fields.any { (_, field) ->
                field == TwinField.Unsupported
            }

            if (unsupported) {
                reporter.reportOn(source, AdapterErrors.UNSUPPORTED_TYPE, type)
            }

            fields.forEach { (twin, field) ->
                when (field) {
                    TwinField.Stream -> reporter.reportOn(
                        source,
                        AdapterErrors.STREAM_IN_OUTPUT,
                        twin.annotation
                    )

                    is TwinField.Unannotated -> reporter.reportOn(
                        source,
                        AdapterErrors.MISSING_MODEL_ANNOTATION,
                        field.model,
                        field.allowed.map { it.annotation }
                    )

                    is TwinField.Mapped, TwinField.Unsupported -> Unit
                }
            }
        }
    }
}
