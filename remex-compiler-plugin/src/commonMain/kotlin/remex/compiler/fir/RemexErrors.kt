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

import org.jetbrains.kotlin.diagnostics.KtDiagnosticsContainer
import org.jetbrains.kotlin.diagnostics.SourceElementPositioningStrategies
import org.jetbrains.kotlin.diagnostics.error0
import org.jetbrains.kotlin.diagnostics.error1
import org.jetbrains.kotlin.diagnostics.error2
import org.jetbrains.kotlin.diagnostics.error3
import org.jetbrains.kotlin.diagnostics.rendering.BaseDiagnosticRendererFactory
import org.jetbrains.kotlin.diagnostics.warning1
import org.jetbrains.kotlin.diagnostics.warning2
import org.jetbrains.kotlin.fir.types.ConeKotlinType
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.Name
import org.jetbrains.kotlin.psi.KtElement

/**
 * The diagnostics of the plugin. A service diagnostic about a function names the function, since
 * one declared in another file than the service is reported on the service annotation.
 */
internal object RemexErrors : KtDiagnosticsContainer() {

    ///////////////////////////////////////////////////////////////////////////
    // Models
    ///////////////////////////////////////////////////////////////////////////

    val INVALID_MODEL by error1<KtElement, ClassId>()
    val UNSUPPORTED_GENERIC_MODEL by error1<KtElement, ClassId>()
    val CONFLICTING_MODEL_ANNOTATIONS by error2<KtElement, ClassId, ClassId>()
    val COMPOSITE_MODEL by error2<KtElement, ClassId, ClassId>()
    val NON_PROPERTY_PARAMETER by error2<KtElement, Name, ClassId>()
    val CLASHING_FIELDS by error3<KtElement, Name, Name, Name>()
    val UNSUPPORTED_TYPE by error1<KtElement, ConeKotlinType>()
    val MISSING_MODEL_ANNOTATION by error2<KtElement, ClassId, List<ClassId>>()
    val HOT_FLOW by error0<KtElement>()
    val COLLECTOR_IN_FLOW_ELEMENT by error1<KtElement, ClassId>()
    val SEALED_CASE_FIELD by error1<KtElement, ClassId>()
    val RECURSIVE_MODEL_FIELD by error1<KtElement, ClassId>()
    val OTHER_SELF_ARGUMENTS by error1<KtElement, ClassId>()
    val MISSING_CASE_ANNOTATION by error2<KtElement, ClassId, List<ClassId>>()
    val SEALED_CASE_OF_MANY by error1<KtElement, List<ClassId>>()

    ///////////////////////////////////////////////////////////////////////////
    // Faults
    ///////////////////////////////////////////////////////////////////////////

    val MISSING_FAULT_PARENT by error0<KtElement>(
        SourceElementPositioningStrategies.DECLARATION_NAME
    )

    val UNANNOTATED_FAULT_SUPERCLASS by error1<KtElement, ClassId>(
        SourceElementPositioningStrategies.DECLARATION_NAME
    )

    val RESOURCE_IN_FAULT by error0<KtElement>()
    val UNSUPPORTED_FAULT_FIELD by error1<KtElement, String>()
    val NOT_A_FAULT by error1<KtElement, ClassId>()
    val DUPLICATE_FAULT_NAME by error1<KtElement, Name>()
    val FAULT_PARENT_NOT_LISTED by error2<KtElement, ClassId, ClassId>()

    val FAULT_RECONSTRUCTION_OUTSIDE_PARENT by warning2<KtElement, Name, Name>(
        SourceElementPositioningStrategies.DECLARATION_RETURN_TYPE
    )

    ///////////////////////////////////////////////////////////////////////////
    // Service declarations
    ///////////////////////////////////////////////////////////////////////////

    val UNREADABLE_SIGNATURE by error1<KtElement, Name>()

    val INHERITED_MEMBERS by error1<KtElement, List<ClassId>>(
        SourceElementPositioningStrategies.DECLARATION_NAME_ONLY
    )

    val UNSUPPORTED_GENERIC_FUNCTION by error2<KtElement, Name, String>()
    val NULLABILITY_OVERLOAD by error1<KtElement, String>()
    val SERVER_SIGNATURE_CLASH by error1<KtElement, String>()
    val RECEIVER_PARAMETER by error1<KtElement, String>()
    val RESOURCE_CLOSE_FUNCTION by error1<KtElement, ClassId>()
    val HIDDEN_MODEL by error2<KtElement, String, ClassId>()
    val DEFAULTED_HANDLE by error2<KtElement, String, Name>()
    val DEFAULT_READS_HANDLE by error2<KtElement, String, Name>()
    val INVALID_OPERATOR by error2<KtElement, String, String>()
    val INVALID_FLOW by error2<KtElement, String, String>()
    val UNSUPPORTED_LAMBDA by error2<KtElement, String, String>()
    val UNSUPPORTED_CALLBACK by error2<KtElement, String, String>()
    val UNSUPPORTED_INLINE_TYPE by error1<KtElement, String>()
    val STREAM_INPUT_NOT_SUSPEND by error1<KtElement, String>()
    val NESTED_STREAM_INPUT by error1<KtElement, String>()
    val UNSUPPORTED_RESULT by error3<KtElement, String, String, String>()
    val UNDECLARED_COMPOSITE by error3<KtElement, String, ClassId, ClassId>()
    val UNDECLARED_RESOURCE by error2<KtElement, String, ClassId>()
    val UNDECLARED_HANDLE by error2<KtElement, String, ClassId>()
    val ENUM_WITHOUT_ENTRIES by error2<KtElement, String, ClassId>()
    val BLOCKING_SUSPEND by error1<KtElement, Name>()
    val BLOCKING_FLOW by error1<KtElement, Name>()

    val CALLBACK_NOT_BLOCKING by error1<KtElement, Name>(
        SourceElementPositioningStrategies.DECLARATION_NAME
    )

    val CALLBACK_WITHOUT_THREADS by error1<KtElement, Name>()

    ///////////////////////////////////////////////////////////////////////////
    // Programs
    ///////////////////////////////////////////////////////////////////////////

    val REFERENCE_TO_STRING by error0<KtElement>()
    val REFERENCE_EQUALITY by error0<KtElement>()
    val REEVALUATED_REFERENCE by warning1<KtElement, Name>(
        SourceElementPositioningStrategies.DECLARATION_NAME
    )
    val OUTER_SCOPE by error0<KtElement>()
    val ASSIGNMENT_IN_EXPRESSION by error0<KtElement>()
    val LOOP_CONTROL_IN_TASK by error0<KtElement>()
    val FLOW_ELEMENT_IN_TASK by error0<KtElement>()
    val SUSPENDING_CALL_IN_LAMBDA by error1<KtElement, Name>()
    val INCOMPATIBLE_VALUES by error0<KtElement>()
    val INCOMPATIBLE_CASES by error1<KtElement, String>()
    val INCOMPATIBLE_DEFERREDS by error0<KtElement>()
    val NON_EXHAUSTIVE_WHEN by error1<KtElement, String>()
    val BRANCH_WITHOUT_BODY by error0<KtElement>()
    val SHAPELESS_NULL by error0<KtElement>()
    val UNSUPPORTED_PROGRAM_INPUT by error2<KtElement, String, String>()
    val UNSUPPORTED_PROGRAM_OUTPUT by error2<KtElement, String, String>()
    val UNSUPPORTED_ELEMENT by error1<KtElement, String>()
    val UNSUPPORTED_TYPE_ARGUMENT by error1<KtElement, String>()

    ///////////////////////////////////////////////////////////////////////////
    // Service annotations
    ///////////////////////////////////////////////////////////////////////////

    val INVALID_MAPPER by error2<KtElement, ClassId, ClassId>()
    val COMPOSITE_SUBTYPE by error2<KtElement, ClassId, ClassId>()
    val BUILTIN_COMPOSITE by error1<KtElement, ClassId>()
    val MARKER_INTERFACE_CLASH by error1<KtElement, Name>()

    ///////////////////////////////////////////////////////////////////////////
    // Implementations
    ///////////////////////////////////////////////////////////////////////////

    val MISSING_DEPENDENCY by error1<KtElement, ClassId>()
    val UNDECLARED_DEPENDENCY by error1<KtElement, ClassId>()
    val CONFLICTING_IMPLEMENTATIONS by error3<KtElement, ClassId, ClassId, ClassId>()
    val MISSING_BINDING by error2<KtElement, MarkerKind, ClassId>()
    val UNKNOWN_BINDING by error2<KtElement, MarkerKind, ClassId>()
    val DUPLICATE_BINDING by error2<KtElement, MarkerKind, ClassId>()
    val BINDING_INHERITANCE by error2<KtElement, ClassId, ClassId>()
    val UNCLOSEABLE_BINDING by error1<KtElement, ClassId>()

    override fun getRendererFactory(): BaseDiagnosticRendererFactory = RemexErrorMessages
}

/**
 * The markers a server service binds to the types it keeps.
 */
internal enum class MarkerKind(val description: String) {
    Resource("resource"),
    Handle("handle")
}
