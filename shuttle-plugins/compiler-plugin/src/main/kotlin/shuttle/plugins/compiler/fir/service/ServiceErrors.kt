package shuttle.plugins.compiler.fir.service

import org.jetbrains.kotlin.diagnostics.KtDiagnosticFactoryToRendererMap
import org.jetbrains.kotlin.diagnostics.KtDiagnosticsContainer
import org.jetbrains.kotlin.diagnostics.error1
import org.jetbrains.kotlin.diagnostics.error2
import org.jetbrains.kotlin.diagnostics.rendering.BaseDiagnosticRendererFactory
import org.jetbrains.kotlin.diagnostics.rendering.CommonRenderers
import org.jetbrains.kotlin.diagnostics.rendering.ContextIndependentParameterRenderer
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.Name
import org.jetbrains.kotlin.psi.KtElement

internal object ServiceErrors : KtDiagnosticsContainer() {

    val NOT_A_FAULT by error1<KtElement, ClassId>()
    val DUPLICATE_FAULT_NAME by error1<KtElement, Name>()
    val FAULT_PARENT_NOT_LISTED by error2<KtElement, ClassId, ClassId>()
    val STREAM_INPUT_NOT_SUSPEND by error1<KtElement, Name>()
    val NESTED_STREAM_INPUT by error1<KtElement, Name>()

    override fun getRendererFactory(): BaseDiagnosticRendererFactory = ServiceErrorMessages
}

private object ServiceErrorMessages : BaseDiagnosticRendererFactory() {

    private val CLASS = object : ContextIndependentParameterRenderer<ClassId> {
        override fun render(obj: ClassId): String = obj.relativeClassName.asString()
    }

    override val MAP by KtDiagnosticFactoryToRendererMap("ShuttleService") { map ->
        map.put(
            ServiceErrors.NOT_A_FAULT,
            "''{0}'' must be annotated with @Fault to be a fault.",
            CLASS
        )

        map.put(
            ServiceErrors.DUPLICATE_FAULT_NAME,
            "Two faults of the service are named ''{0}''. Fault names come from class names.",
            CommonRenderers.NAME
        )

        map.put(
            ServiceErrors.FAULT_PARENT_NOT_LISTED,
            "The parent ''{1}'' of fault ''{0}'' must be listed in the same service or be a " +
                    "builtin fault of shuttle.fault.",
            CLASS,
            CLASS
        )

        map.put(
            ServiceErrors.STREAM_INPUT_NOT_SUSPEND,
            "Function ''{0}'' takes a Flow or FlowCollector, so it must be declared with " +
                    "suspend = true.",
            CommonRenderers.NAME
        )

        map.put(
            ServiceErrors.NESTED_STREAM_INPUT,
            "Function ''{0}'' takes a stream whose elements hold streams, which is not " +
                    "supported yet.",
            CommonRenderers.NAME
        )
    }
}
