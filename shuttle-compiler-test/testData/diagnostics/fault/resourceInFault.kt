// RUN_PIPELINE_TILL: FRONTEND

package test

import shuttle.annotation.Fault
import shuttle.annotation.FunctionTransfer
import shuttle.fault.Exception
import shuttle.resource.ResourceHandle

interface Connection

@FunctionTransfer
class Opened(val connection: ResourceHandle<Connection>)

// A fault is mostly caught or rethrown, so it holds no resource, nested ones included.
<!RESOURCE_IN_FAULT!>@Fault<!>
class Leaked(val connection: ResourceHandle<Connection>) : Exception("leaked")

<!RESOURCE_IN_FAULT!>@Fault<!>
class NestedLeak(val opened: Opened) : Exception("nested")
