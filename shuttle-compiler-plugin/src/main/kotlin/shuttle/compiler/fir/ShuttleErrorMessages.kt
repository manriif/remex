package shuttle.compiler.fir

import org.jetbrains.kotlin.diagnostics.KtDiagnosticFactoryToRendererMap
import org.jetbrains.kotlin.diagnostics.rendering.BaseDiagnosticRendererFactory
import org.jetbrains.kotlin.diagnostics.rendering.CommonRenderers.NAME
import org.jetbrains.kotlin.diagnostics.rendering.CommonRenderers.STRING
import org.jetbrains.kotlin.diagnostics.rendering.ContextIndependentParameterRenderer
import org.jetbrains.kotlin.fir.analysis.diagnostics.FirDiagnosticRenderers.RENDER_TYPE
import org.jetbrains.kotlin.name.ClassId

internal object ShuttleErrorMessages : BaseDiagnosticRendererFactory() {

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

    private val MARKER_KIND = object : ContextIndependentParameterRenderer<MarkerKind> {
        override fun render(obj: MarkerKind): String = obj.description
    }

    override val MAP by KtDiagnosticFactoryToRendererMap("Shuttle") { map ->

        ///////////////////////////////////////////////////////////////////////////
        // Models
        ///////////////////////////////////////////////////////////////////////////

        map.put(
            ShuttleErrors.INVALID_MODEL,
            "{0} can only annotate a concrete, non-inner class with a primary constructor.",
            ANNOTATION
        )

        map.put(
            ShuttleErrors.UNSUPPORTED_GENERIC_MODEL,
            "{0} cannot annotate a generic class. A generic model has a single annotation, " +
                    "neither @FunctionInput nor @Fault, is not sealed, and its type parameters " +
                    "have no bounds.",
            ANNOTATION
        )

        map.put(
            ShuttleErrors.CONFLICTING_MODEL_ANNOTATIONS,
            "{0} and {1} cannot annotate the same class.",
            ANNOTATION,
            ANNOTATION
        )

        map.put(
            ShuttleErrors.TRANSFER_MODEL_EXPECTED,
            "{0} and {1} cannot annotate the same class. Use {2} instead.",
            ANNOTATION,
            ANNOTATION,
            ANNOTATION
        )

        map.put(
            ShuttleErrors.NON_PROPERTY_PARAMETER,
            "Constructor parameter ''{0}'' of a {1} model must be a property. A fault parameter " +
                    "may instead be passed unchanged to the parent parameter of the same name.",
            NAME,
            ANNOTATION
        )

        map.put(
            ShuttleErrors.UNSUPPORTED_TYPE,
            "Type ''{0}'' cannot be transferred.",
            RENDER_TYPE
        )

        map.put(
            ShuttleErrors.MISSING_MODEL_ANNOTATION,
            "''{0}'' must be annotated with {1}, or be a composite of a service that this " +
                    "module declares, implements or lists in an environment.",
            CLASS,
            ANNOTATIONS
        )

        map.put(
            ShuttleErrors.STREAM_IN_OUTPUT,
            "{0} models cannot hold this stream. Only @ProgramOutput models hold flows, and no " +
                    "output holds a FlowCollector. To return a model with a flow, write a " +
                    "program whose @ProgramOutput model holds the flow of a flow function.",
            ANNOTATION
        )

        map.put(
            ShuttleErrors.HOT_FLOW,
            "Shuttle flows are cold. Declare a Flow, then make it hot on the client with stateIn " +
                    "or shareIn."
        )

        map.put(
            ShuttleErrors.COLLECTOR_IN_FLOW_ELEMENT,
            "The elements of a flow or a collection cannot hold a FlowCollector, but ''{0}'' does.",
            CLASS
        )

        map.put(
            ShuttleErrors.HANDLE_LEAVES_SERVER,
            "{0} models cannot hold server handles, which never leave the server.",
            ANNOTATION
        )

        map.put(
            ShuttleErrors.SEALED_CASE_FIELD,
            "''{0}'' is a case of a sealed model, which travels only as a value of its sealed " +
                    "class. Declare the field with the sealed class, and narrow it with As.",
            CLASS
        )

        map.put(
            ShuttleErrors.RECURSIVE_MODEL_FIELD,
            "''{0}'' would hold itself without end, since a model travels as the values of all " +
                    "its fields. Hold it in a collection, or make it a case of a sealed model.",
            CLASS
        )

        map.put(
            ShuttleErrors.MISSING_CASE_ANNOTATION,
            "''{0}'' must be annotated with {1}, like every class of its sealed model.",
            CLASS,
            REQUIRED_ANNOTATIONS
        )

        map.put(
            ShuttleErrors.SEALED_CASE_OF_MANY,
            "A case belongs to a single sealed model, which numbers it. It is below {0}.",
            CLASSES
        )

        ///////////////////////////////////////////////////////////////////////////
        // Faults
        ///////////////////////////////////////////////////////////////////////////

        map.put(
            ShuttleErrors.MISSING_FAULT_PARENT,
            "A fault must extend another fault, like shuttle.stdlib.Exception."
        )

        map.put(
            ShuttleErrors.UNANNOTATED_FAULT_SUPERCLASS,
            "''{0}'' must be annotated with @Fault, since every superclass of a fault is a fault.",
            CLASS
        )

        map.put(
            ShuttleErrors.RESOURCE_IN_FAULT,
            "A fault outlives the call raising it, so it cannot hold a resource."
        )

        map.put(
            ShuttleErrors.NOT_A_FAULT,
            "''{0}'' must be annotated with @Fault to be a fault.",
            CLASS
        )

        map.put(
            ShuttleErrors.DUPLICATE_FAULT_NAME,
            "Two faults of the service are named ''{0}''. Fault names come from class names.",
            NAME
        )

        map.put(
            ShuttleErrors.FAULT_PARENT_NOT_LISTED,
            "The parent ''{1}'' of fault ''{0}'' must be listed in the same service or be a " +
                    "builtin fault of shuttle.stdlib.",
            CLASS,
            CLASS
        )

        map.put(
            ShuttleErrors.FAULT_RECONSTRUCTION_OUTSIDE_PARENT,
            "Fault ''{0}'' is rebuilt as a type that does not extend the type of its parent " +
                    "''{1}''. Programs would catch it as ''{1}'' but Kotlin code would not.",
            NAME,
            NAME
        )

        ///////////////////////////////////////////////////////////////////////////
        // Service declarations
        ///////////////////////////////////////////////////////////////////////////

        map.put(
            ShuttleErrors.UNREADABLE_SIGNATURE,
            "''{0}'' has a type Shuttle cannot read, like a star projection, so the service " +
                    "would leave it out.",
            NAME
        )

        map.put(
            ShuttleErrors.UNSUPPORTED_GENERIC_FUNCTION,
            "Generic function ''{0}'' {1}, which is not supported yet.",
            NAME,
            STRING
        )

        map.put(
            ShuttleErrors.NULLABILITY_OVERLOAD,
            "Function ''{0}'' differs from another only by nullability, which the JVM erases. " +
                    "Declare one taking the nullable type, it accepts both.",
            STRING
        )

        map.put(
            ShuttleErrors.SERVER_SIGNATURE_CLASH,
            "''{0}'' takes the same parameters as another declaration of its name once the " +
                    "server takes their receiver as the first one. Rename one of them.",
            STRING
        )

        map.put(
            ShuttleErrors.RECEIVER_PARAMETER,
            "Function ''{0}'' has a receiver, so it cannot have a parameter named receiver. The " +
                    "server takes the receiver under that name.",
            STRING
        )

        map.put(
            ShuttleErrors.RESOURCE_CLOSE_FUNCTION,
            "Resource ''{0}'' must not declare close. Shuttle closes resources and generates " +
                    "their Close().",
            CLASS
        )

        map.put(
            ShuttleErrors.HIDDEN_MODEL,
            "Function ''{0}'' is called like model ''{1}'' in programs, where it would hide the " +
                    "model. Rename the function.",
            STRING,
            CLASS
        )

        map.put(
            ShuttleErrors.DEFAULTED_HANDLE,
            "Parameter ''{1}'' of ''{0}'' holds a resource or handle, so it cannot have a " +
                    "default. Neither side holds it as declared.",
            STRING,
            NAME
        )

        map.put(
            ShuttleErrors.DEFAULT_READS_HANDLE,
            "The default of parameter ''{1}'' of ''{0}'' runs on the side leaving it out, so it " +
                    "cannot read the service, nor an input holding a resource or handle.",
            STRING,
            NAME
        )

        map.put(
            ShuttleErrors.INVALID_OPERATOR,
            "Operator ''{0}'' {1}.",
            STRING,
            STRING
        )

        map.put(
            ShuttleErrors.INVALID_FLOW,
            "Flow function ''{0}'' {1}.",
            STRING,
            STRING
        )

        map.put(
            ShuttleErrors.UNSUPPORTED_LAMBDA,
            "Function ''{0}'' {1}.",
            STRING,
            STRING
        )

        map.put(
            ShuttleErrors.UNSUPPORTED_CALLBACK,
            "Function ''{0}'' {1}.",
            STRING,
            STRING
        )

        map.put(
            ShuttleErrors.UNSUPPORTED_INLINE_TYPE,
            "Inline function ''{0}'' and its lambdas take and return Unit, builtins, " +
                    "composites, resources, handles, type parameters, and Kotlin collections, " +
                    "maps, pairs, triples, flows and comparators of them. Only a builtin, a " +
                    "type parameter or such a container may be nullable.",
            STRING
        )

        map.put(
            ShuttleErrors.STREAM_INPUT_NOT_SUSPEND,
            "Function ''{0}'' takes a Flow or FlowCollector, so it must be suspend.",
            STRING
        )

        map.put(
            ShuttleErrors.NESTED_STREAM_INPUT,
            "Function ''{0}'' takes a collection whose elements hold streams. A collection " +
                    "comes whole, so it cannot hold one.",
            STRING
        )

        map.put(
            ShuttleErrors.UNDECLARED_COMPOSITE,
            "Function ''{0}'' holds the composite ''{1}'' mapped by ''{2}'', but neither the " +
                    "service nor its dependencies declare it with that mapper.",
            STRING,
            CLASS,
            CLASS
        )

        map.put(
            ShuttleErrors.REFERENCE_TO_STRING,
            "A reference has no Kotlin text while the program is built. Use ToString() inside " +
                    "the program."
        )

        map.put(
            ShuttleErrors.REEVALUATED_REFERENCE,
            "''{0}'' is set with =, so it is read again at each use and follows the program " +
                    "variables and mutable collections it reads. Use by to read it once, or " +
                    "suppress this warning where the new value is wanted.",
            NAME
        )

        map.put(
            ShuttleErrors.OUTER_SCOPE,
            "The scope of an outer block cannot be used inside a nested block, since it would " +
                    "write the outer block in the middle of this one. Use the scope of this block."
        )

        map.put(
            ShuttleErrors.LOOP_CONTROL_IN_TASK,
            "Break and Continue cannot leave a task, like the body of Launch or Async or a " +
                    "server lambda, for the loop around it."
        )

        map.put(
            ShuttleErrors.FLOW_ELEMENT_IN_TASK,
            "An element of a flow cannot be read inside a task, like the body of Launch or " +
                    "Async, since the loop moves on while the task runs. Read its fields into " +
                    "vals with by before the task."
        )

        map.put(
            ShuttleErrors.INCOMPATIBLE_VALUES,
            "These values are of different kinds, like an Int and a String, so a program cannot " +
                    "compare or combine them."
        )

        map.put(
            ShuttleErrors.SHAPELESS_NULL,
            "Null has no type here, and no value gives it a shape. Use a typed null, like " +
                    "Null(Int)."
        )

        map.put(
            ShuttleErrors.SUSPENDING_CALL_IN_LAMBDA,
            "''{0}'' suspends, but this server lambda is not suspend. A task it launches may " +
                    "suspend.",
            NAME
        )

        map.put(
            ShuttleErrors.ENUM_WITHOUT_ENTRIES,
            "Function ''{0}'' holds the enum ''{1}'', which has no entries, so none of its " +
                    "values can cross.",
            STRING,
            CLASS
        )

        map.put(
            ShuttleErrors.UNDECLARED_RESOURCE,
            "Function ''{0}'' holds a handle of ''{1}'', which is not a resource of the service " +
                    "or of its dependencies.",
            STRING,
            CLASS
        )

        map.put(
            ShuttleErrors.UNDECLARED_HANDLE,
            "Function ''{0}'' holds a server handle of ''{1}'', which is not a handle of the " +
                    "service or of its dependencies.",
            STRING,
            CLASS
        )

        map.put(
            ShuttleErrors.BLOCKING_SUSPEND,
            "Function ''{0}'' is suspend, so it chooses its own context and is never @Blocking.",
            NAME
        )

        map.put(
            ShuttleErrors.BLOCKING_FLOW,
            "Function ''{0}'' returns a Flow, which chooses its own context with flowOn, so " +
                    "it is never @Blocking.",
            NAME
        )

        map.put(
            ShuttleErrors.CALLBACK_NOT_BLOCKING,
            "Function ''{0}'' takes a callback that is not suspend, which waits for the client, " +
                    "so it is implemented @Blocking.",
            NAME
        )

        map.put(
            ShuttleErrors.CALLBACK_WITHOUT_THREADS,
            "Function ''{0}'' takes a callback that is not suspend, which waits for the client " +
                    "on a thread of its own. JS and Wasm have none, so implement this service in " +
                    "a source set of JVM or native targets only, like concurrentMain.",
            NAME
        )

        ///////////////////////////////////////////////////////////////////////////
        // Service annotations
        ///////////////////////////////////////////////////////////////////////////

        map.put(
            ShuttleErrors.INVALID_MAPPER,
            "The mapper of ''{0}'' must be an object implementing Mapper<{0}, Transfer>, where " +
                    "Transfer is a builtin or a @FunctionTransfer model. ''{1}'' is not.",
            CLASS,
            CLASS
        )

        map.put(
            ShuttleErrors.COMPOSITE_SUBTYPE,
            "''{0}'' is a subtype of a composite mapped by ''{1}'', which maps it already, " +
                    "like Kotlin passes a subtype where its supertype is expected. " +
                    "Remove its composite.",
            CLASS,
            CLASS
        )

        map.put(
            ShuttleErrors.MARKER_INTERFACE_CLASH,
            "Several markers are named ''{0}'', and the server functions of each marker are " +
                    "an interface named like it. Rename one.",
            NAME
        )

        ///////////////////////////////////////////////////////////////////////////
        // Implementations
        ///////////////////////////////////////////////////////////////////////////

        map.put(
            ShuttleErrors.MISSING_DEPENDENCY,
            "The service depends on ''{0}'', so an implementation of it must be listed in " +
                    "the dependencies.",
            CLASS
        )

        map.put(
            ShuttleErrors.UNDECLARED_DEPENDENCY,
            "''{0}'' does not implement a service this service depends on.",
            CLASS
        )

        map.put(
            ShuttleErrors.CONFLICTING_IMPLEMENTATIONS,
            "''{0}'' is implemented by both ''{1}'' and ''{2}''.",
            CLASS,
            CLASS,
            CLASS
        )

        map.put(
            ShuttleErrors.MISSING_BINDING,
            "The {0} ''{1}'' of the service must be bound to the type the server keeps.",
            MARKER_KIND,
            CLASS
        )

        map.put(
            ShuttleErrors.UNKNOWN_BINDING,
            "''{1}'' is not a {0} of the service. The markers of a dependency are bound by its " +
                    "own server service.",
            MARKER_KIND,
            CLASS
        )

        map.put(
            ShuttleErrors.DUPLICATE_BINDING,
            "The {0} ''{1}'' is bound more than once.",
            MARKER_KIND,
            CLASS
        )

        map.put(
            ShuttleErrors.BINDING_INHERITANCE,
            "''{0}'' extends ''{1}'', so the type bound to it must extend the one bound to " +
                    "''{1}''.",
            CLASS,
            CLASS
        )
    }
}
