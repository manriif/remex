// RUN_PIPELINE_TILL: FRONTEND

package test

import remex.annotation.FunctionInput
import remex.annotation.FunctionOutput
import remex.annotation.ProgramInput
import remex.annotation.ProgramOutput

@FunctionInput
<!CONFLICTING_MODEL_ANNOTATIONS!>@ProgramInput<!>
class Import(val value: Int)

@FunctionOutput
<!CONFLICTING_MODEL_ANNOTATIONS!>@ProgramOutput<!>
class Export(val value: Int)
