// RUN_PIPELINE_TILL: FRONTEND

package test

import shuttle.annotation.FunctionInput
import shuttle.annotation.Service

enum class Color { Red, Green }

enum class Empty

@FunctionInput
class Paint(val color: Color, val empty: Empty)

// An enum without entries never has a value, so no function can take or give one.
@Service(id = "test.EnumService")
interface EnumService {

    fun color(value: Color): Color

    <!ENUM_WITHOUT_ENTRIES!>fun empty(value: Empty): Int<!>

    <!ENUM_WITHOUT_ENTRIES!>fun repaint(paint: Paint): Int<!>
}
