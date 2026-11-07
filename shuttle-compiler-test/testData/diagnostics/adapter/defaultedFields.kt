// RUN_PIPELINE_TILL: FRONTEND

package test

import shuttle.annotation.FunctionInput

// A defaulted field may be left out by a program, the server then applies the default.
@FunctionInput
class Search(val text: String, val limit: Int = 10, val ignoreCase: Boolean = false)

// A nullable one may be given as null, a presence tells it apart from a left out one.
@FunctionInput
class Paged(val text: String, val page: Int? = 1)

// Only the server codec calls the generated defaults.
fun limit(): Int = Search.<!OPT_IN_USAGE_ERROR!>limitDefault<!>("text")
