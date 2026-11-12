// RUN_PIPELINE_TILL: FRONTEND

package test

import shuttle.annotation.FunctionOutput

// Every class of a sealed model carries its annotations.
<!MISSING_CASE_ANNOTATION!>@FunctionOutput<!>
sealed interface Value {

    class Unannotated(val value: Int) : Value

    @FunctionOutput
    class Annotated(val value: Int) : Value

    @FunctionOutput
    data object Empty : Value
}

// A case travels only as a value of its sealed class, and a sealed element is never null.
@FunctionOutput
class Holder(
    val case: <!SEALED_CASE_FIELD!>Value.Annotated<!>,
    val value: Value,
    val maybe: Value?,
    val values: <!UNSUPPORTED_TYPE!>List<Value?><!>
)

// A case belongs to a single sealed model.
@FunctionOutput
sealed interface Left

@FunctionOutput
sealed interface Right

<!SEALED_CASE_OF_MANY!>@FunctionOutput<!>
class Both(val value: Int) : Left, Right

// An open hierarchy has no fixed cases.
<!INVALID_MODEL!>@FunctionOutput<!>
abstract class Open(val value: Int)
