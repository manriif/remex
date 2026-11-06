// RUN_PIPELINE_TILL: FRONTEND

package test

import shuttle.annotation.FunctionInput
import shuttle.annotation.ProgramInput
import shuttle.annotation.ProgramOutput
import shuttle.annotation.ProgramTransfer

// Collections are imported as flows, so only program inputs hold them.
@ProgramInput
class Numbers(val values: List<Int>, val tags: Set<String>, val words: Array<String>)

@ProgramInput
class Grid(val rows: <!UNSUPPORTED_TYPE!>List<List<Int>><!>)

@ProgramOutput
class Listed(val values: <!UNSUPPORTED_TYPE!>List<Int><!>)

// A transfer model also travels out of a program.
@ProgramTransfer
class Shared(val values: <!UNSUPPORTED_TYPE!>List<Int><!>)

// The server would have to buffer the whole collection. Functions take flows instead.
@FunctionInput
class Values(val values: <!UNSUPPORTED_TYPE!>List<Int><!>)
