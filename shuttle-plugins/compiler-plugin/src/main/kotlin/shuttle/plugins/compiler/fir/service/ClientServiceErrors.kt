package shuttle.plugins.compiler.fir.service

import org.jetbrains.kotlin.diagnostics.KtDiagnosticFactoryToRendererMap
import org.jetbrains.kotlin.diagnostics.KtDiagnosticsContainer
import org.jetbrains.kotlin.diagnostics.SourceElementPositioningStrategies
import org.jetbrains.kotlin.diagnostics.error2
import org.jetbrains.kotlin.diagnostics.rendering.BaseDiagnosticRendererFactory
import org.jetbrains.kotlin.diagnostics.rendering.CommonRenderers
import org.jetbrains.kotlin.diagnostics.rendering.ContextIndependentParameterRenderer
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.Name
import org.jetbrains.kotlin.psi.KtElement

internal object ClientServiceErrors : KtDiagnosticsContainer() {

    val MISSING_FAULT_RECONSTRUCTION by error2<KtElement, Name, ClassId>(
        SourceElementPositioningStrategies.DECLARATION_NAME
    )

    override fun getRendererFactory(): BaseDiagnosticRendererFactory = ClientServiceErrorMessages
}

private object ClientServiceErrorMessages : BaseDiagnosticRendererFactory() {

    private val CLASS = object : ContextIndependentParameterRenderer<ClassId> {
        override fun render(obj: ClassId): String = obj.relativeClassName.asString()
    }

    override val MAP by KtDiagnosticFactoryToRendererMap("ShuttleClientService") { map ->
        map.put(
            ClientServiceErrors.MISSING_FAULT_RECONSTRUCTION,
            "Missing reconstruction of fault ''{0}''. " +
                    "Declare fun {0}(model: {1}, cause: Throwable?): Throwable.",
            CommonRenderers.NAME,
            CLASS
        )
    }
}
