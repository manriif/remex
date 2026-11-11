package shuttle.compiler.fir.service

import org.jetbrains.kotlin.diagnostics.KtDiagnosticFactoryToRendererMap
import org.jetbrains.kotlin.diagnostics.KtDiagnosticsContainer
import org.jetbrains.kotlin.diagnostics.SourceElementPositioningStrategies
import org.jetbrains.kotlin.diagnostics.rendering.BaseDiagnosticRendererFactory
import org.jetbrains.kotlin.diagnostics.rendering.CommonRenderers
import org.jetbrains.kotlin.diagnostics.warning2
import org.jetbrains.kotlin.name.Name
import org.jetbrains.kotlin.psi.KtElement

internal object ServiceFaultsErrors : KtDiagnosticsContainer() {

    val FAULT_RECONSTRUCTION_OUTSIDE_PARENT by warning2<KtElement, Name, Name>(
        SourceElementPositioningStrategies.DECLARATION_RETURN_TYPE
    )

    override fun getRendererFactory(): BaseDiagnosticRendererFactory = ServiceFaultsErrorMessages
}

private object ServiceFaultsErrorMessages : BaseDiagnosticRendererFactory() {

    override val MAP by KtDiagnosticFactoryToRendererMap("ShuttleServiceFaults") { map ->
        map.put(
            ServiceFaultsErrors.FAULT_RECONSTRUCTION_OUTSIDE_PARENT,
            "Fault ''{0}'' is rebuilt as a type that does not extend the type of its parent " +
                    "''{1}''. Programs would catch it as ''{1}'' but Kotlin code would not.",
            CommonRenderers.NAME,
            CommonRenderers.NAME
        )
    }
}
