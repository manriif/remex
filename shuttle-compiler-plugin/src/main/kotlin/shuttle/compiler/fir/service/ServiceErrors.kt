package shuttle.compiler.fir.service

import org.jetbrains.kotlin.diagnostics.KtDiagnosticFactoryToRendererMap
import org.jetbrains.kotlin.diagnostics.KtDiagnosticsContainer
import org.jetbrains.kotlin.diagnostics.error1
import org.jetbrains.kotlin.diagnostics.error2
import org.jetbrains.kotlin.diagnostics.error3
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
    val RESOURCE_CLOSE_FUNCTION by error1<KtElement, ClassId>()
    val INVALID_MAPPER by error2<KtElement, ClassId, ClassId>()
    val MISSING_DEPENDENCY by error1<KtElement, ClassId>()
    val UNDECLARED_DEPENDENCY by error1<KtElement, ClassId>()
    val CONFLICTING_IMPLEMENTATIONS by error3<KtElement, ClassId, ClassId, ClassId>()
    val UNDECLARED_COMPOSITE by error3<KtElement, Name, ClassId, ClassId>()
    val UNDECLARED_RESOURCE by error2<KtElement, Name, ClassId>()
    val UNDECLARED_HANDLE by error2<KtElement, Name, ClassId>()
    val MISSING_RESOURCE_BINDING by error1<KtElement, ClassId>()
    val UNKNOWN_RESOURCE_BINDING by error1<KtElement, ClassId>()
    val DUPLICATE_RESOURCE_BINDING by error1<KtElement, ClassId>()
    val MISSING_HANDLE_BINDING by error1<KtElement, ClassId>()
    val UNKNOWN_HANDLE_BINDING by error1<KtElement, ClassId>()
    val DUPLICATE_HANDLE_BINDING by error1<KtElement, ClassId>()
    val BINDING_INHERITANCE by error2<KtElement, ClassId, ClassId>()
    val INVALID_OPERATOR by error2<KtElement, Name, String>()
    val INVALID_FLOW by error2<KtElement, Name, String>()
    val UNSUPPORTED_LAMBDA by error2<KtElement, Name, String>()
    val BLOCKING_SUSPEND by error1<KtElement, Name>()
    val HOT_FLOW by error1<KtElement, Name>()
    val UNSUPPORTED_INLINE_TYPE by error1<KtElement, Name>()
    val GENERIC_OUTSIDE_INLINE by error1<KtElement, Name>()
    val NULLABILITY_OVERLOAD by error1<KtElement, Name>()
    val HIDDEN_MODEL by error2<KtElement, Name, ClassId>()
    val DEFAULTED_HANDLE by error2<KtElement, Name, Name>()
    val DEFAULT_READS_HANDLE by error2<KtElement, Name, Name>()
    val RECEIVER_PARAMETER by error1<KtElement, Name>()
    val SERVER_SIGNATURE_CLASH by error1<KtElement, Name>()
    val MARKER_INTERFACE_CLASH by error1<KtElement, Name>()
    val COMPOSITE_SUBTYPE by error2<KtElement, ClassId, ClassId>()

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
            ServiceErrors.RESOURCE_CLOSE_FUNCTION,
            "Resource ''{0}'' must not declare close. Shuttle closes resources and generates " +
                    "their Close().",
            CLASS
        )

        map.put(
            ServiceErrors.INVALID_MAPPER,
            "The mapper of ''{0}'' must be an object implementing Mapper<{0}, Transfer>, where " +
                    "Transfer is a builtin or a @FunctionTransfer model. ''{1}'' is not.",
            CLASS,
            CLASS
        )

        map.put(
            ServiceErrors.MISSING_DEPENDENCY,
            "The service depends on ''{0}'', so an implementation of it must be listed in " +
                    "the dependencies.",
            CLASS
        )

        map.put(
            ServiceErrors.UNDECLARED_DEPENDENCY,
            "''{0}'' does not implement a service this service depends on.",
            CLASS
        )

        map.put(
            ServiceErrors.CONFLICTING_IMPLEMENTATIONS,
            "''{0}'' is implemented by both ''{1}'' and ''{2}''.",
            CLASS,
            CLASS,
            CLASS
        )

        map.put(
            ServiceErrors.UNDECLARED_COMPOSITE,
            "Function ''{0}'' holds the composite ''{1}'' mapped by ''{2}'', but neither the " +
                    "service nor its dependencies declare it with that mapper.",
            CommonRenderers.NAME,
            CLASS,
            CLASS
        )

        map.put(
            ServiceErrors.UNDECLARED_RESOURCE,
            "Function ''{0}'' holds a handle of ''{1}'', which is not a resource of the service " +
                    "or of its dependencies.",
            CommonRenderers.NAME,
            CLASS
        )

        map.put(
            ServiceErrors.UNDECLARED_HANDLE,
            "Function ''{0}'' holds a server handle of ''{1}'', which is not a handle of the " +
                    "service or of its dependencies.",
            CommonRenderers.NAME,
            CLASS
        )

        map.put(
            ServiceErrors.MISSING_RESOURCE_BINDING,
            "The resource ''{0}'' of the service must be bound to the type the server keeps.",
            CLASS
        )

        map.put(
            ServiceErrors.UNKNOWN_RESOURCE_BINDING,
            "''{0}'' is not a resource of the service. A dependency''s resources are bound by " +
                    "its own server service.",
            CLASS
        )

        map.put(
            ServiceErrors.DUPLICATE_RESOURCE_BINDING,
            "The resource ''{0}'' is bound more than once.",
            CLASS
        )

        map.put(
            ServiceErrors.MISSING_HANDLE_BINDING,
            "The handle ''{0}'' of the service must be bound to the type of its objects.",
            CLASS
        )

        map.put(
            ServiceErrors.UNKNOWN_HANDLE_BINDING,
            "''{0}'' is not a handle of the service. A dependency''s handles are bound by its " +
                    "own server service.",
            CLASS
        )

        map.put(
            ServiceErrors.DUPLICATE_HANDLE_BINDING,
            "The handle ''{0}'' is bound more than once.",
            CLASS
        )

        map.put(
            ServiceErrors.BINDING_INHERITANCE,
            "''{0}'' extends ''{1}'', so the type bound to it must extend the one bound to " +
                    "''{1}''.",
            CLASS,
            CLASS
        )

        map.put(
            ServiceErrors.INVALID_OPERATOR,
            "Operator ''{0}'' {1}.",
            CommonRenderers.NAME,
            CommonRenderers.STRING
        )

        map.put(
            ServiceErrors.INVALID_FLOW,
            "Flow function ''{0}'' {1}.",
            CommonRenderers.NAME,
            CommonRenderers.STRING
        )

        map.put(
            ServiceErrors.BLOCKING_SUSPEND,
            "Function ''{0}'' is suspend, so it chooses its own context and is never @Blocking.",
            CommonRenderers.NAME
        )

        map.put(
            ServiceErrors.UNSUPPORTED_LAMBDA,
            "Function ''{0}'' {1}.",
            CommonRenderers.NAME,
            CommonRenderers.STRING
        )

        map.put(
            ServiceErrors.HOT_FLOW,
            "Function ''{0}'' uses a hot flow. Shuttle flows are cold. Declare a Flow, then make " +
                    "it hot on the client with stateIn or shareIn.",
            CommonRenderers.NAME
        )

        map.put(
            ServiceErrors.UNSUPPORTED_INLINE_TYPE,
            "Inline function ''{0}'' and its lambdas take Unit, a builtin, a composite, a " +
                    "resource or a model of them, and return Unit, a builtin, a composite or a " +
                    "resource.",
            CommonRenderers.NAME
        )

        map.put(
            ServiceErrors.GENERIC_OUTSIDE_INLINE,
            "Function ''{0}'' crosses the wire, so it cannot have a type parameter. Only " +
                    "inline functions can.",
            CommonRenderers.NAME
        )

        map.put(
            ServiceErrors.NULLABILITY_OVERLOAD,
            "Function ''{0}'' differs from another only by nullability, which the JVM erases. " +
                    "Declare one taking the nullable type, it accepts both.",
            CommonRenderers.NAME
        )

        map.put(
            ServiceErrors.COMPOSITE_SUBTYPE,
            "''{0}'' is a subtype of a composite mapped by ''{1}'', which maps it already, " +
                    "like Kotlin passes a subtype where its supertype is expected. " +
                    "Remove its composite.",
            CLASS,
            CLASS
        )

        map.put(
            ServiceErrors.MARKER_INTERFACE_CLASH,
            "Several markers are named ''{0}'', and the server functions of each marker are " +
                    "an interface named like it. Rename one.",
            CommonRenderers.NAME
        )

        map.put(
            ServiceErrors.HIDDEN_MODEL,
            "Function ''{0}'' is called like model ''{1}'' in programs, where it would hide the " +
                    "model. Rename the function.",
            CommonRenderers.NAME,
            CLASS
        )

        map.put(
            ServiceErrors.DEFAULTED_HANDLE,
            "Parameter ''{1}'' of ''{0}'' holds a resource or handle, so it cannot have a " +
                    "default. Neither side holds it as declared.",
            CommonRenderers.NAME,
            CommonRenderers.NAME
        )

        map.put(
            ServiceErrors.DEFAULT_READS_HANDLE,
            "The default of parameter ''{1}'' of ''{0}'' runs on the side leaving it out, so it " +
                    "cannot read the service, nor an input holding a resource or handle.",
            CommonRenderers.NAME,
            CommonRenderers.NAME
        )

        map.put(
            ServiceErrors.RECEIVER_PARAMETER,
            "Function ''{0}'' has a receiver, so it cannot have a parameter named receiver. The " +
                    "server takes the receiver under that name.",
            CommonRenderers.NAME
        )

        map.put(
            ServiceErrors.SERVER_SIGNATURE_CLASH,
            "Several declarations named ''{0}'' take the same parameters once the server takes " +
                    "their receiver as the first one. Rename one of them.",
            CommonRenderers.NAME
        )

        map.put(
            ServiceErrors.NESTED_STREAM_INPUT,
            "Function ''{0}'' takes a collection whose elements hold streams. A collection " +
                    "comes whole, so it cannot hold one.",
            CommonRenderers.NAME
        )
    }
}
