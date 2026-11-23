// RUN_PIPELINE_TILL: FRONTEND

package test

import shuttle.annotation.FunctionInput
import shuttle.annotation.FunctionOutput
import shuttle.annotation.FunctionTransfer
import shuttle.annotation.ProgramInput
import shuttle.annotation.ProgramOutput
import shuttle.annotation.ProgramTransfer

@FunctionInput
<!TRANSFER_MODEL_EXPECTED!>@FunctionOutput<!>
class Function(val value: Int)

@ProgramInput
<!TRANSFER_MODEL_EXPECTED!>@ProgramOutput<!>
class Program(val value: Int)

@FunctionTransfer
<!CONFLICTING_MODEL_ANNOTATIONS!>@FunctionInput<!>
class FunctionTransferInput(val value: Int)

@ProgramTransfer
<!CONFLICTING_MODEL_ANNOTATIONS!>@ProgramOutput<!>
class ProgramTransferOutput(val value: Int)

@FunctionTransfer
<!CONFLICTING_MODEL_ANNOTATIONS!>@ProgramTransfer<!>
class BothTransfers(val value: Int)

@FunctionInput
@ProgramOutput
class CrossKinds(val value: Int)
