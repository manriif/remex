// RUN_PIPELINE_TILL: FRONTEND

package test

import shuttle.annotation.Exportable
import shuttle.annotation.Importable
import shuttle.annotation.Input
import shuttle.annotation.Output

@Input
<!CONFLICTING_MODEL_ANNOTATIONS!>@Importable<!>
class Import(val value: Int)

@Output
<!CONFLICTING_MODEL_ANNOTATIONS!>@Exportable<!>
class Export(val value: Int)
