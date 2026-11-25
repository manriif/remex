// RUN_PIPELINE_TILL: FRONTEND

package test

import remex.annotation.FunctionInput
import remex.annotation.FunctionOutput
import remex.annotation.FunctionTransfer
import remex.annotation.ProgramInput
import remex.annotation.ProgramOutput
import remex.annotation.ProgramTransfer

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
