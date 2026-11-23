// RUN_PIPELINE_TILL: FRONTEND

package test

import shuttle.annotation.FunctionOutput
import shuttle.annotation.ProgramOutput
import shuttle.handle.ServerHandle

interface Volume

// A handle never leaves the server: function models hold it, at any depth, programs never return
// it.
@FunctionOutput
class Found(val volume: ServerHandle<Volume>, val volumes: List<ServerHandle<Volume>?>)

@ProgramOutput
class Leaked(
    val volume: <!HANDLE_LEAVES_SERVER!>ServerHandle<Volume><!>,
    val found: <!HANDLE_LEAVES_SERVER!>Found<!>
)
