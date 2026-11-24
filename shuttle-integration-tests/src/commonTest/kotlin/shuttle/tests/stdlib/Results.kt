package shuttle.tests.stdlib

import shuttle.annotation.ProgramOutput

// What a program gives for the stdlib functions it calls, as strings, which a test compares with
// what Kotlin gives for the same calls on the same platform.
@ProgramOutput
class Results(val values: List<String>)

