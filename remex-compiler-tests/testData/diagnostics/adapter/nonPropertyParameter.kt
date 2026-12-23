// RUN_PIPELINE_TILL: FRONTEND

package test

import remex.annotation.Model

@Model
class Model(val value: Int, <!NON_PROPERTY_PARAMETER!>parameter: Int<!>)
