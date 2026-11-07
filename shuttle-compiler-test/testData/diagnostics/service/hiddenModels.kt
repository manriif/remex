// RUN_PIPELINE_TILL: FRONTEND

// FILE: limits.kt
package other

import shuttle.annotation.FunctionInput

// A model of another package, which the service reaches only as a nested field.
@FunctionInput
class Limit(val value: Int)

// FILE: hiddenModels.kt
package test

import other.Limit
import shuttle.annotation.Function
import shuttle.annotation.FunctionInput
import shuttle.annotation.FunctionOutput
import shuttle.annotation.ProgramOutput
import shuttle.annotation.Service

@FunctionInput
class Page(val text: String, val number: Int = 1)

@ProgramOutput
class Summary(val text: String)

@FunctionOutput
class Found(val text: String)

@FunctionInput
class Search(val text: String, val limit: Limit)

// A program builds Page, Summary and Limit through their companion invoke, which Page(...),
// Summary(...) and Limit(...) would hide. Found is never built by a program, and paged does not
// clash.
<!HIDDEN_MODEL, HIDDEN_MODEL, HIDDEN_MODEL!>@Service(
    id = "test.HiddenService",
    functions = [
        Function("page", Page::class, String::class),
        Function("summary", String::class, Int::class),
        Function("found", String::class, Found::class),
        Function("paged", Page::class, String::class),
        Function("lookup", Search::class, String::class),
        Function("limit", Int::class, Int::class)
    ]
)<!>
interface HiddenService
