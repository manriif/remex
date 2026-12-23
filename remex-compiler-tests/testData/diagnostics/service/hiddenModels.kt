// RUN_PIPELINE_TILL: FRONTEND

// FILE: limits.kt
package other

import remex.annotation.Model

// A model of another package, which the service reaches only as a nested field.
@Model
class Limit(val value: Int)

// FILE: hiddenModels.kt
package test

import other.Limit
import remex.annotation.Model
import remex.annotation.Service

@Model
class Page(val text: String, val number: Int)

@Model
class Summary(val text: String)

@Model
class Found(val text: String)

@Model
class Search(val text: String, val limit: Limit)

// A program builds a model through its companion invoke, as in Summary(text). A function called
// the same way hides it where a call fits both: it takes the fields of the model, and its other
// parameters have a default. Any other function hides nothing, since Kotlin then picks the model.
@Service(id = "test.HiddenService")
interface HiddenService {

    <!HIDDEN_MODEL!>fun summary(value: String): Int<!>

    <!HIDDEN_MODEL!>fun page(text: String, number: Int, size: Int = 10): Page<!>

    <!HIDDEN_MODEL!>fun limit(value: Int): Int<!>

    fun found(count: Int): Found

    fun search(search: Search): String

    fun paged(page: Page): String
}
