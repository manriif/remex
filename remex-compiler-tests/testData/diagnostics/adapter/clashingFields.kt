// RUN_PIPELINE_TILL: FRONTEND

package test

import remex.annotation.Model

// Programs read the field url as Url.
@Model
class Link(val url: String, <!CLASHING_FIELDS!>val Url: String<!>, val title: String)
