// RUN_PIPELINE_TILL: FRONTEND

package test

import remex.annotation.Model

// Every class of a sealed model carries its annotations.
<!MISSING_CASE_ANNOTATION!>@Model<!>
sealed interface Value {

    class Unannotated(val value: Int) : Value

    @Model
    class Annotated(val value: Int) : Value

    @Model
    data object Empty : Value
}

// A case travels only as a value of its sealed class. A sealed element may be null.
@Model
class Holder(
    val case: <!SEALED_CASE_FIELD!>Value.Annotated<!>,
    val value: Value,
    val maybe: Value?,
    val values: List<Value?>
)

// A case belongs to a single sealed model.
@Model
sealed interface Left

@Model
sealed interface Right

<!SEALED_CASE_OF_MANY!>@Model<!>
class Both(val value: Int) : Left, Right

// An open hierarchy has no fixed cases.
<!INVALID_MODEL!>@Model<!>
abstract class Open(val value: Int)
