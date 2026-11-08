// RUN_PIPELINE_TILL: FRONTEND

package test

import shuttle.annotation.FunctionInput
import shuttle.annotation.ProgramInput
import shuttle.annotation.ProgramOutput
import shuttle.annotation.ProgramTransfer

// A collection travels whole, in inputs, outputs and transfers.
@ProgramInput
class Numbers(val values: List<Int>, val tags: Set<String>, val words: Array<String>)

// A collection may hold collections, never nullable ones, like models.
@ProgramInput
class Grid(val rows: List<List<Int>>, val maybe: <!UNSUPPORTED_TYPE!>List<List<Int>?><!>)

@ProgramOutput
class Listed(val values: List<Int>, val tags: Set<String>, val rows: Array<Set<Int>>)

// A transfer model also travels out of a program.
@ProgramTransfer
class Shared(val values: List<Int>, val words: Array<String>)

// A function receives it collected, the server owner chooses to buffer it.
@FunctionInput
class Values(val values: List<Int>, val tags: Set<String>, val words: Array<String>)

@FunctionInput
class Table(val rows: List<List<Int>>)

// A nullable collection travels behind its presence, in both kinds of inputs.
@FunctionInput
class MaybeValues(val values: List<Int>?, val tags: Set<String>?, val words: Array<String>?)

@ProgramInput
class MaybeNumbers(val values: List<Int>?)

@ProgramOutput
class MaybeListed(val values: List<Int>?)
