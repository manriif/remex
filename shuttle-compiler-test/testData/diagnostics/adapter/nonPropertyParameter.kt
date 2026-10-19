// RUN_PIPELINE_TILL: FRONTEND

package test

import shuttle.annotation.Input

@Input
class Model(val value: Int, <!NON_PROPERTY_PARAMETER!>parameter: Int<!>)
