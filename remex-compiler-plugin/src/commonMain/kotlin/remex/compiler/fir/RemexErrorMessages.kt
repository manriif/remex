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
package remex.compiler.fir

import org.jetbrains.kotlin.diagnostics.KtDiagnosticFactoryToRendererMap
import org.jetbrains.kotlin.diagnostics.rendering.BaseDiagnosticRendererFactory
import org.jetbrains.kotlin.diagnostics.rendering.CommonRenderers.NAME
import org.jetbrains.kotlin.diagnostics.rendering.CommonRenderers.STRING
import org.jetbrains.kotlin.diagnostics.rendering.ContextIndependentParameterRenderer
import org.jetbrains.kotlin.fir.analysis.diagnostics.FirDiagnosticRenderers.RENDER_TYPE
import org.jetbrains.kotlin.name.ClassId

internal object RemexErrorMessages : BaseDiagnosticRendererFactory() {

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

    override val MAP by KtDiagnosticFactoryToRendererMap("Remex") { map ->

        ///////////////////////////////////////////////////////////////////////////
        // Models
        ///////////////////////////////////////////////////////////////////////////

        map.put(
            RemexErrors.INVALID_MODEL,
            "{0} can only annotate an object or a non-inner class with a primary constructor. " +
                    "The class is concrete, unless it is a @Fault. @Model may also annotate a " +
                    "sealed class or interface.",
            ANNOTATION
        )

        map.put(
            RemexErrors.UNSUPPORTED_GENERIC_MODEL,
            "{0} cannot annotate this generic class. A generic model is neither a @Fault nor " +
                    "sealed, and its type parameters have no bounds.",
            ANNOTATION
        )

        map.put(
            RemexErrors.CONFLICTING_MODEL_ANNOTATIONS,
            "{0} and {1} cannot annotate the same class.",
            ANNOTATION,
            ANNOTATION
        )

        map.put(
            RemexErrors.COMPOSITE_MODEL,
            "{0} cannot annotate a class that ''{1}'' maps, as a composite or as a subtype of " +
                    "one. A class crosses as a model or as a composite, not both. Remove one " +
                    "of them.",
            ANNOTATION,
            CLASS
        )

        map.put(
            RemexErrors.NON_PROPERTY_PARAMETER,
            "Constructor parameter ''{0}'' of a {1} model must be a property. A fault parameter " +
                    "may instead be passed unchanged to the parent parameter of the same name.",
            NAME,
            ANNOTATION
        )

        map.put(
            RemexErrors.CLASHING_FIELDS,
            "Fields ''{0}'' and ''{1}'' are both read as ''{2}'' in programs, which capitalize " +
                    "the fields of models. Rename one of them.",
            NAME,
            NAME,
            NAME
        )

        map.put(
            RemexErrors.UNSUPPORTED_TYPE,
            "Type ''{0}'' cannot be transferred.",
            RENDER_TYPE
        )

        map.put(
            RemexErrors.MISSING_MODEL_ANNOTATION,
            "''{0}'' must be annotated with {1}, or be a composite of a service that this " +
                    "module declares, implements or lists in an environment.",
            CLASS,
            ANNOTATIONS
        )

        map.put(
            RemexErrors.HOT_FLOW,
            "Remex flows are cold. Declare a Flow, then make it hot on the client with stateIn " +
                    "or shareIn."
        )

        map.put(
            RemexErrors.COLLECTOR_IN_FLOW_ELEMENT,
            "The elements of a flow or a collection cannot hold a FlowCollector, but ''{0}'' does.",
            CLASS
        )

        map.put(
            RemexErrors.SEALED_CASE_FIELD,
            "''{0}'' is a case of a sealed model, which travels only as a value of its sealed " +
                    "class. Declare the field with the sealed class, and narrow it with As.",
            CLASS
        )

        map.put(
            RemexErrors.RECURSIVE_MODEL_FIELD,
            "''{0}'' would hold itself without end, since a model travels as the values of all " +
                    "its fields. Hold it in a collection, or make it a case of a sealed model.",
            CLASS
        )

        map.put(
            RemexErrors.OTHER_SELF_ARGUMENTS,
            "''{0}'' would hold itself with other type arguments, which makes another model at " +
                    "each level. Hold it with its own type parameters, in their order.",
            CLASS
        )

        map.put(
            RemexErrors.MISSING_CASE_ANNOTATION,
            "''{0}'' must be annotated with {1}, like every class of its sealed model.",
            CLASS,
            REQUIRED_ANNOTATIONS
        )

        map.put(
            RemexErrors.SEALED_CASE_OF_MANY,
            "A case belongs to a single sealed model, which numbers it. It is below {0}.",
            CLASSES
        )

        ///////////////////////////////////////////////////////////////////////////
        // Faults
        ///////////////////////////////////////////////////////////////////////////

        map.put(
            RemexErrors.MISSING_FAULT_PARENT,
            "A fault must extend another fault, like remex.stdlib.Exception."
        )

        map.put(
            RemexErrors.UNANNOTATED_FAULT_SUPERCLASS,
            "''{0}'' must be annotated with @Fault, since every superclass of a fault is a fault.",
            CLASS
        )

        map.put(
            RemexErrors.RESOURCE_IN_FAULT,
            "A fault outlives the call raising it, so it cannot hold a resource."
        )

        map.put(
            RemexErrors.UNSUPPORTED_FAULT_FIELD,
            "A fault crosses whole to the client, so it cannot hold {0}.",
            STRING
        )

        map.put(
            RemexErrors.NOT_A_FAULT,
            "''{0}'' must be annotated with @Fault to be a fault.",
            CLASS
        )

        map.put(
            RemexErrors.DUPLICATE_FAULT_NAME,
            "Two faults of the service are named ''{0}''. Fault names come from class names.",
            NAME
        )

        map.put(
            RemexErrors.FAULT_PARENT_NOT_LISTED,
            "The parent ''{1}'' of fault ''{0}'' must be listed in the same service or be a " +
                    "builtin fault of remex.stdlib.",
            CLASS,
            CLASS
        )

        map.put(
            RemexErrors.FAULT_RECONSTRUCTION_OUTSIDE_PARENT,
            "Fault ''{0}'' is rebuilt as a type that does not extend the type of its parent " +
                    "''{1}''. Programs would catch it as ''{1}'' but Kotlin code would not.",
            NAME,
            NAME
        )

        ///////////////////////////////////////////////////////////////////////////
        // Service declarations
        ///////////////////////////////////////////////////////////////////////////

        map.put(
            RemexErrors.UNREADABLE_SIGNATURE,
            "''{0}'' has a type Remex cannot read, like a star projection, so the service " +
                    "would leave it out.",
            NAME
        )

        map.put(
            RemexErrors.INHERITED_MEMBERS,
            "The service would leave out the abstract members that it inherits from {0}, since " +
                    "it offers those of its own body only. Declare them in its body, or list a " +
                    "service in dependencies instead of extending it.",
            CLASSES
        )

        map.put(
            RemexErrors.UNSUPPORTED_GENERIC_FUNCTION,
            "Generic function ''{0}'' {1}, which is not supported yet.",
            NAME,
            STRING
        )

        map.put(
            RemexErrors.NULLABILITY_OVERLOAD,
            "Function ''{0}'' differs from another only by nullability, which the JVM erases. " +
                    "Declare one taking the nullable type, it accepts both.",
            STRING
        )

        map.put(
            RemexErrors.SERVER_SIGNATURE_CLASH,
            "''{0}'' takes the same parameters as another declaration of its name once the " +
                    "server takes their receiver as the first one. Rename one of them.",
            STRING
        )

        map.put(
            RemexErrors.RECEIVER_PARAMETER,
            "Function ''{0}'' has a receiver, so it cannot have a parameter named receiver. The " +
                    "server takes the receiver under that name.",
            STRING
        )

        map.put(
            RemexErrors.RESOURCE_CLOSE_FUNCTION,
            "Resource ''{0}'' must not declare close. Remex closes resources and generates " +
                    "their Close().",
            CLASS
        )

        map.put(
            RemexErrors.HIDDEN_MODEL,
            "Function ''{0}'' is called like model ''{1}'' in programs, where it would hide the " +
                    "model. Rename the function.",
            STRING,
            CLASS
        )

        map.put(
            RemexErrors.DEFAULTED_HANDLE,
            "Parameter ''{1}'' of ''{0}'' holds a resource or handle, so it cannot have a " +
                    "default. Neither side holds it as declared.",
            STRING,
            NAME
        )

        map.put(
            RemexErrors.DEFAULT_READS_HANDLE,
            "The default of parameter ''{1}'' of ''{0}'' runs on the side leaving it out, so it " +
                    "cannot read the service, nor an input holding a resource or handle.",
            STRING,
            NAME
        )

        map.put(
            RemexErrors.INVALID_OPERATOR,
            "Operator ''{0}'' {1}.",
            STRING,
            STRING
        )

        map.put(
            RemexErrors.INVALID_FLOW,
            "Flow function ''{0}'' {1}.",
            STRING,
            STRING
        )

        map.put(
            RemexErrors.UNSUPPORTED_LAMBDA,
            "Function ''{0}'' {1}.",
            STRING,
            STRING
        )

        map.put(
            RemexErrors.UNSUPPORTED_CALLBACK,
            "Function ''{0}'' {1}.",
            STRING,
            STRING
        )

        map.put(
            RemexErrors.UNSUPPORTED_INLINE_TYPE,
            "Inline function ''{0}'' and its lambdas take and return Unit, builtins, models, " +
                    "composites, resources, handles, type parameters, and Kotlin collections, " +
                    "maps, pairs, triples, flows and comparators of them. A generic model is " +
                    "none, and a case of a sealed model is passed as its sealed class.",
            STRING
        )

        map.put(
            RemexErrors.STREAM_INPUT_NOT_SUSPEND,
            "Function ''{0}'' takes a Flow or FlowCollector, so it must be suspend.",
            STRING
        )

        map.put(
            RemexErrors.NESTED_STREAM_INPUT,
            "Function ''{0}'' takes a collection whose elements hold streams. A collection " +
                    "comes whole, so it cannot hold one.",
            STRING
        )

        map.put(
            RemexErrors.UNSUPPORTED_RESULT,
            "Function ''{0}'' returns a value that holds {1}. {2}",
            STRING,
            STRING,
            STRING
        )

        map.put(
            RemexErrors.UNDECLARED_COMPOSITE,
            "Function ''{0}'' holds the composite ''{1}'' mapped by ''{2}'', but neither the " +
                    "service nor its dependencies declare it with that mapper.",
            STRING,
            CLASS,
            CLASS
        )

        map.put(
            RemexErrors.REFERENCE_TO_STRING,
            "A reference has no Kotlin text while the program is built. Use ToString() inside " +
                    "the program."
        )

        map.put(
            RemexErrors.REFERENCE_EQUALITY,
            "A reference has no Kotlin value while the program is built, so this compares the " +
                    "references themselves. Use Equals, NotEquals or IsNull inside the program."
        )

        map.put(
            RemexErrors.REEVALUATED_REFERENCE,
            "''{0}'' is set with =, so it is read again at each use and follows the program " +
                    "variables and mutable collections it reads. Use by to read it once, or " +
                    "suppress this warning where the new value is wanted.",
            NAME
        )

        map.put(
            RemexErrors.OUTER_SCOPE,
            "The scope of an outer block cannot be used inside a nested block, since it would " +
                    "write the outer block in the middle of this one. Use the scope of this block."
        )

        map.put(
            RemexErrors.ASSIGNMENT_IN_EXPRESSION,
            "A program value is set by a statement, which only a block writes. The branches of " +
                    "a When hold expressions only, like those of Kotlin's when. Set the value " +
                    "before the When, or inside a branch."
        )

        map.put(
            RemexErrors.LOOP_CONTROL_IN_TASK,
            "Break and Continue cannot leave a task, like the body of Launch or Async or a " +
                    "server lambda, for the loop around it."
        )

        map.put(
            RemexErrors.FLOW_ELEMENT_IN_TASK,
            "An element of a flow cannot be read inside a task, like the body of Launch or " +
                    "Async, since the loop moves on while the task runs. Read its fields into " +
                    "vals with by before the task."
        )

        map.put(
            RemexErrors.INCOMPATIBLE_VALUES,
            "These values are of different kinds, like an Int and a String, so a program cannot " +
                    "compare or combine them."
        )

        map.put(
            RemexErrors.INCOMPATIBLE_CASES,
            "These values are different cases of {0}, and Kotlin gives them a type that none " +
                    "of them is. Name the sealed class as their type, with the type argument " +
                    "SealedReference<{0}>.",
            STRING
        )

        map.put(
            RemexErrors.INCOMPATIBLE_DEFERREDS,
            "These values to come are of different types, and each is read as its own type " +
                    "lays it out, so one place cannot hold them. Give their Async the same " +
                    "type, like Async<SealedReference<Shape>> { }."
        )

        map.put(
            RemexErrors.NON_EXHAUSTIVE_WHEN,
            "The When must cover every value of its subject, like Kotlin''s when. Add a branch " +
                    "for {0}, or an Else.",
            STRING
        )

        map.put(
            RemexErrors.BRANCH_WITHOUT_BODY,
            "This branch has no body, so the When does not take it. Give it one, or a guard " +
                    "and a body with If."
        )

        map.put(
            RemexErrors.SHAPELESS_NULL,
            "Null has no type here, and no value gives it a shape. Use a typed null, like " +
                    "Null(Int)."
        )

        map.put(
            RemexErrors.UNSUPPORTED_PROGRAM_INPUT,
            "The input of a program cannot hold {0}. {1}",
            STRING,
            STRING
        )

        map.put(
            RemexErrors.UNSUPPORTED_PROGRAM_OUTPUT,
            "The output of a program cannot hold {0}. {1}",
            STRING,
            STRING
        )

        map.put(
            RemexErrors.UNSUPPORTED_ELEMENT,
            "A collection or a map cannot hold {0} as an element, a key or a value.",
            STRING
        )

        map.put(
            RemexErrors.UNSUPPORTED_TYPE_ARGUMENT,
            "A value of a type parameter crosses as plain data, so its type argument cannot " +
                    "hold {0}.",
            STRING
        )

        map.put(
            RemexErrors.SUSPENDING_CALL_IN_LAMBDA,
            "''{0}'' suspends, but this server lambda is not suspend. A task it launches may " +
                    "suspend.",
            NAME
        )

        map.put(
            RemexErrors.ENUM_WITHOUT_ENTRIES,
            "Function ''{0}'' holds the enum ''{1}'', which has no entries, so none of its " +
                    "values can cross.",
            STRING,
            CLASS
        )

        map.put(
            RemexErrors.UNDECLARED_RESOURCE,
            "Function ''{0}'' holds a handle of ''{1}'', which is not a resource of the service " +
                    "or of its dependencies.",
            STRING,
            CLASS
        )

        map.put(
            RemexErrors.UNDECLARED_HANDLE,
            "Function ''{0}'' holds a server handle of ''{1}'', which is not a handle of the " +
                    "service or of its dependencies.",
            STRING,
            CLASS
        )

        map.put(
            RemexErrors.BLOCKING_SUSPEND,
            "Function ''{0}'' is suspend, so it chooses its own context and is never @Blocking.",
            NAME
        )

        map.put(
            RemexErrors.BLOCKING_FLOW,
            "Function ''{0}'' returns a Flow, which chooses its own context with flowOn, so " +
                    "it is never @Blocking.",
            NAME
        )

        map.put(
            RemexErrors.CALLBACK_NOT_BLOCKING,
            "Function ''{0}'' takes a callback that is not suspend, which waits for the client, " +
                    "so it is implemented @Blocking.",
            NAME
        )

        map.put(
            RemexErrors.CALLBACK_WITHOUT_THREADS,
            "Function ''{0}'' takes a callback that is not suspend, which waits for the client " +
                    "on a thread of its own. JS and Wasm have none, so implement this service in " +
                    "a source set of JVM or native targets only, like concurrentMain.",
            NAME
        )

        ///////////////////////////////////////////////////////////////////////////
        // Service annotations
        ///////////////////////////////////////////////////////////////////////////

        map.put(
            RemexErrors.INVALID_MAPPER,
            "The mapper of ''{0}'' must be an object implementing Mapper<{0}, Transfer>, where " +
                    "Transfer is a builtin or a @Model of plain data, which holds no stream, " +
                    "no callback and no server handle. ''{1}'' is not.",
            CLASS,
            CLASS
        )

        map.put(
            RemexErrors.COMPOSITE_SUBTYPE,
            "''{0}'' is a subtype of a composite mapped by ''{1}'', which maps it already, " +
                    "like Kotlin passes a subtype where its supertype is expected. " +
                    "Remove its composite.",
            CLASS,
            CLASS
        )

        map.put(
            RemexErrors.BUILTIN_COMPOSITE,
            "''{0}'' is a builtin, which crosses as it is. Remove its composite.",
            CLASS
        )

        map.put(
            RemexErrors.MARKER_INTERFACE_CLASH,
            "Several markers are named ''{0}'', and the server functions of each marker are " +
                    "an interface named like it. Rename one.",
            NAME
        )

        ///////////////////////////////////////////////////////////////////////////
        // Implementations
        ///////////////////////////////////////////////////////////////////////////

        map.put(
            RemexErrors.MISSING_DEPENDENCY,
            "The service depends on ''{0}'', so an implementation of it must be listed in " +
                    "the dependencies.",
            CLASS
        )

        map.put(
            RemexErrors.UNDECLARED_DEPENDENCY,
            "''{0}'' does not implement a service this service depends on.",
            CLASS
        )

        map.put(
            RemexErrors.CONFLICTING_IMPLEMENTATIONS,
            "''{0}'' is implemented by both ''{1}'' and ''{2}''.",
            CLASS,
            CLASS,
            CLASS
        )

        map.put(
            RemexErrors.MISSING_BINDING,
            "The {0} ''{1}'' of the service must be bound to the type the server keeps.",
            MARKER_KIND,
            CLASS
        )

        map.put(
            RemexErrors.UNKNOWN_BINDING,
            "''{1}'' is not a {0} of the service. The markers of a dependency are bound by its " +
                    "own server service.",
            MARKER_KIND,
            CLASS
        )

        map.put(
            RemexErrors.DUPLICATE_BINDING,
            "The {0} ''{1}'' is bound more than once.",
            MARKER_KIND,
            CLASS
        )

        map.put(
            RemexErrors.BINDING_INHERITANCE,
            "''{0}'' extends ''{1}'', so the type bound to it must extend the one bound to " +
                    "''{1}''.",
            CLASS,
            CLASS
        )

        map.put(
            RemexErrors.UNCLOSEABLE_BINDING,
            "''{0}'' is bound to a resource, which the server closes. It must implement " +
                    "AutoCloseable, or SuspendCloseable when its close suspends.",
            CLASS
        )
    }
}
