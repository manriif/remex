// RUN_PIPELINE_TILL: FRONTEND

package test

import remex.annotation.Defaulted
import remex.annotation.Model
import remex.client.dsl.BlockScope
import remex.reference.IntReference
import remex.reference.StringReference

// A defaulted field of a @Defaulted model may be left out by a program, the server then applies
// the default.
@Model
@Defaulted
class Search(val text: String, val limit: Int = 10, val ignoreCase: Boolean = false)

// A nullable one may be given as null, a presence tells it apart from a left out one.
@Model
@Defaulted
class Paged(val text: String, val page: Int? = 1)

// Any other model takes every field, so a program reads each one as it is.
@Model
class Sized(val text: String, val size: Int = 1)

fun BlockScope<Unit>.build(text: StringReference, size: IntReference) {
    val search = Search(text, Null, Null)
    val paged = Paged(text, Optional(Null))
    val sized = Sized(text, size)
    val unsized = <!NONE_APPLICABLE!>Sized<!>(text, Null)
    val doubled: IntReference = sized.Size + size

    Echo(search.ToString() + paged.ToString() + unsized.ToString() + doubled.ToString())
}

// Only the server codec calls the generated defaults.
fun limit(): Int = Search.<!OPT_IN_USAGE_ERROR!>limitDefault<!>("text")
