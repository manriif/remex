// RUN_PIPELINE_TILL: FRONTEND

package test

import shuttle.annotation.FunctionInput

@FunctionInput
class Model(val value: Int, <!NON_PROPERTY_PARAMETER!>parameter: Int<!>)
