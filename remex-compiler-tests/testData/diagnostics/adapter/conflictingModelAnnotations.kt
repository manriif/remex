// RUN_PIPELINE_TILL: FRONTEND

package test

import remex.annotation.Fault
import remex.annotation.Model
import remex.stdlib.Exception

// A model and a fault would both generate the nested Reference.
@Model
<!CONFLICTING_MODEL_ANNOTATIONS!>@Fault<!>
class Both(val value: Int) : Exception("both")
