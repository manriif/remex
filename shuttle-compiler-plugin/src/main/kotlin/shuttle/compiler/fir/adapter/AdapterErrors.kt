package shuttle.compiler.fir.adapter

import org.jetbrains.kotlin.diagnostics.KtDiagnosticFactoryToRendererMap
import org.jetbrains.kotlin.diagnostics.KtDiagnosticsContainer
import org.jetbrains.kotlin.diagnostics.SourceElementPositioningStrategies
import org.jetbrains.kotlin.diagnostics.error0
import org.jetbrains.kotlin.diagnostics.error1
import org.jetbrains.kotlin.diagnostics.error2
import org.jetbrains.kotlin.diagnostics.error3
import org.jetbrains.kotlin.diagnostics.rendering.BaseDiagnosticRendererFactory
import org.jetbrains.kotlin.diagnostics.rendering.CommonRenderers
import org.jetbrains.kotlin.diagnostics.rendering.ContextIndependentParameterRenderer
import org.jetbrains.kotlin.fir.analysis.diagnostics.FirDiagnosticRenderers
import org.jetbrains.kotlin.fir.types.ConeKotlinType
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.Name
import org.jetbrains.kotlin.psi.KtElement

internal object AdapterErrors : KtDiagnosticsContainer() {

    val INVALID_MODEL by error1<KtElement, ClassId>()
    val UNSUPPORTED_GENERIC_MODEL by error1<KtElement, ClassId>()
    val CONFLICTING_MODEL_ANNOTATIONS by error2<KtElement, ClassId, ClassId>()
    val TRANSFER_MODEL_EXPECTED by error3<KtElement, ClassId, ClassId, ClassId>()
    val NON_PROPERTY_PARAMETER by error2<KtElement, Name, ClassId>()
    val UNSUPPORTED_TYPE by error1<KtElement, ConeKotlinType>()
    val MISSING_MODEL_ANNOTATION by error2<KtElement, ClassId, List<ClassId>>()
    val STREAM_IN_OUTPUT by error1<KtElement, ClassId>()
    val HOT_FLOW by error0<KtElement>()
    val SEALED_CASE_FIELD by error1<KtElement, ClassId>()
    val MISSING_CASE_ANNOTATION by error2<KtElement, ClassId, List<ClassId>>()
    val SEALED_CASE_OF_MANY by error1<KtElement, List<ClassId>>()
    val SEALED_IN_FAULT by error0<KtElement>()

    val HANDLE_LEAVES_SERVER by error1<KtElement, ClassId>()

    val MISSING_FAULT_PARENT by error0<KtElement>(
        SourceElementPositioningStrategies.DECLARATION_NAME
    )

    val COLLECTOR_IN_FLOW_ELEMENT by error1<KtElement, ClassId>()
    val RESOURCE_IN_FAULT by error0<KtElement>()

    val UNANNOTATED_FAULT_SUPERCLASS by error1<KtElement, ClassId>(
        SourceElementPositioningStrategies.DECLARATION_NAME
    )

    override fun getRendererFactory(): BaseDiagnosticRendererFactory = AdapterErrorMessages
}

private object AdapterErrorMessages : BaseDiagnosticRendererFactory() {

    private val ANNOTATION = object : ContextIndependentParameterRenderer<ClassId> {
        override fun render(obj: ClassId): String = "@${obj.shortClassName}"
    }

    private val ANNOTATIONS = object : ContextIndependentParameterRenderer<List<ClassId>> {
        override fun render(obj: List<ClassId>): String =
            obj.joinToString(" or ", transform = ANNOTATION::render)
    }

    private val REQUIRED_ANNOTATIONS = object : ContextIndependentParameterRenderer<List<ClassId>> {
        override fun render(obj: List<ClassId>): String =
            obj.joinToString(" and ", transform = ANNOTATION::render)
    }

    private val CLASS = object : ContextIndependentParameterRenderer<ClassId> {
        override fun render(obj: ClassId): String = obj.relativeClassName.asString()
    }

    private val CLASSES = object : ContextIndependentParameterRenderer<List<ClassId>> {
        override fun render(obj: List<ClassId>): String =
            obj.joinToString(" and ") { it.relativeClassName.asString() }
    }

    override val MAP by KtDiagnosticFactoryToRendererMap("Shuttle") { map ->
        map.put(
            AdapterErrors.INVALID_MODEL,
            "{0} can only annotate a concrete, non-inner class with a primary constructor.",
            ANNOTATION
        )

        map.put(
            AdapterErrors.UNSUPPORTED_GENERIC_MODEL,
            "{0} cannot annotate a generic class. A generic model has a single annotation, " +
                    "neither @FunctionInput nor @Fault, is not sealed, and its type parameters " +
                    "have no bounds.",
            ANNOTATION
        )

        map.put(
            AdapterErrors.CONFLICTING_MODEL_ANNOTATIONS,
            "{0} and {1} cannot annotate the same class.",
            ANNOTATION,
            ANNOTATION
        )

        map.put(
            AdapterErrors.TRANSFER_MODEL_EXPECTED,
            "{0} and {1} cannot annotate the same class. Use {2} instead.",
            ANNOTATION,
            ANNOTATION,
            ANNOTATION
        )

        map.put(
            AdapterErrors.NON_PROPERTY_PARAMETER,
            "Constructor parameter ''{0}'' of a {1} model must be a property. A fault parameter " +
                    "may instead be passed unchanged to the parent parameter of the same name.",
            CommonRenderers.NAME,
            ANNOTATION
        )

        map.put(
            AdapterErrors.UNSUPPORTED_TYPE,
            "Type ''{0}'' cannot be transferred.",
            FirDiagnosticRenderers.RENDER_TYPE
        )

        map.put(
            AdapterErrors.MISSING_MODEL_ANNOTATION,
            "''{0}'' must be annotated with {1}.",
            CLASS,
            ANNOTATIONS
        )

        map.put(
            AdapterErrors.MISSING_FAULT_PARENT,
            "A fault must extend another fault, like shuttle.fault.Exception."
        )

        map.put(
            AdapterErrors.COLLECTOR_IN_FLOW_ELEMENT,
            "The elements of a flow or a collection cannot hold a FlowCollector, but ''{0}'' does.",
            CLASS
        )

        map.put(
            AdapterErrors.RESOURCE_IN_FAULT,
            "A fault cannot hold a resource. A fault is mostly caught or rethrown, so the " +
                    "resource would close with its invocation or reach the client by surprise."
        )

        map.put(
            AdapterErrors.UNANNOTATED_FAULT_SUPERCLASS,
            "''{0}'' must be annotated with @Fault, since every superclass of a fault is a fault.",
            CLASS
        )

        map.put(
            AdapterErrors.STREAM_IN_OUTPUT,
            "{0} models cannot hold this stream. Only @ProgramOutput models hold flows, and no " +
                    "output holds a FlowCollector. To return a model with a flow, write a " +
                    "program whose @ProgramOutput model holds the flow of a flow function.",
            ANNOTATION
        )

        map.put(
            AdapterErrors.HOT_FLOW,
            "Shuttle flows are cold. Declare a Flow, then make it hot on the client with stateIn " +
                    "or shareIn."
        )

        map.put(
            AdapterErrors.SEALED_CASE_FIELD,
            "''{0}'' is a case of a sealed model, which travels only as a value of its sealed " +
                    "class. Declare the field with the sealed class, and narrow it with As.",
            CLASS
        )

        map.put(
            AdapterErrors.MISSING_CASE_ANNOTATION,
            "''{0}'' must be annotated with {1}, like every class of its sealed model.",
            CLASS,
            REQUIRED_ANNOTATIONS
        )

        map.put(
            AdapterErrors.SEALED_CASE_OF_MANY,
            "A case belongs to a single sealed model, which numbers it. It is below {0}.",
            CLASSES
        )

        map.put(
            AdapterErrors.SEALED_IN_FAULT,
            "A fault cannot hold a sealed value, it travels as plain values."
        )

        map.put(
            AdapterErrors.HANDLE_LEAVES_SERVER,
            "{0} models cannot hold server handles, which never leave the server.",
            ANNOTATION
        )
    }
}
