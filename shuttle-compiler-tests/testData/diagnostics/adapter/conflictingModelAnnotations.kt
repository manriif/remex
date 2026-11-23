// RUN_PIPELINE_TILL: FRONTEND

package test

import shuttle.annotation.FunctionInput
import shuttle.annotation.FunctionOutput
import shuttle.annotation.ProgramInput
import shuttle.annotation.ProgramOutput

@FunctionInput
<!CONFLICTING_MODEL_ANNOTATIONS!>@ProgramInput<!>
class Import(val value: Int)

@FunctionOutput
<!CONFLICTING_MODEL_ANNOTATIONS!>@ProgramOutput<!>
class Export(val value: Int)
