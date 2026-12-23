// RUN_PIPELINE_TILL: FRONTEND

package test

import remex.annotation.Model

// A collection travels whole, in inputs, outputs and in-out models.
@Model
class Numbers(val values: List<Int>, val tags: Set<String>, val words: Array<String>)

// A collection may hold collections, nullable ones behind their presence, like models.
@Model
class Grid(val rows: List<List<Int>>, val maybe: List<List<Int>?>)

@Model
class Listed(val values: List<Int>, val tags: Set<String>, val rows: Array<Set<Int>>)

// An in-out model also travels out of a program.
@Model
class Shared(val values: List<Int>, val words: Array<String>)

// A function receives it collected, the server owner chooses to buffer it.
@Model
class Values(val values: List<Int>, val tags: Set<String>, val words: Array<String>)

@Model
class Table(val rows: List<List<Int>>)

// A nullable collection travels behind its presence, in both kinds of inputs.
@Model
class MaybeValues(val values: List<Int>?, val tags: Set<String>?, val words: Array<String>?)

@Model
class MaybeNumbers(val values: List<Int>?)

@Model
class MaybeListed(val values: List<Int>?)
