// RUN_PIPELINE_TILL: FRONTEND

package test

import kotlinx.coroutines.flow.Flow
import shuttle.annotation.AnyValue
import shuttle.annotation.Function
import shuttle.annotation.Inline
import shuttle.annotation.Lambda
import shuttle.annotation.Service

class Indexed(val index: Int, val value: Char?)

class Streaming(val values: Flow<Int>)

class Nullable(val value: AnyValue?)

@Service(
    id = "test.ValidInlines",
    inlines = [
        Inline("ensure", Boolean::class, Unit::class),
        Inline("orFail", Nullable::class, AnyValue::class),
        Inline(
            "visit",
            String::class,
            Unit::class,
            [Lambda("action", Indexed::class)],
            extension = true
        )
    ]
)
interface ValidInlines

<!MISSING_RECEIVER!>@Service(id = "test.NoReceiver", inlines = [Inline("run", Unit::class, Unit::class, extension = true)])<!>
interface NoReceiver

<!UNSUPPORTED_INLINE_TYPE!>@Service(id = "test.StreamInput", inlines = [Inline("sum", Streaming::class, Int::class)])<!>
interface StreamInput

<!UNSUPPORTED_INLINE_TYPE!>@Service(id = "test.ModelOutput", inlines = [Inline("index", Int::class, Indexed::class)])<!>
interface ModelOutput

<!UNSUPPORTED_INLINE_TYPE!>@Service(id = "test.LambdaModelOutput", inlines = [Inline("each", String::class, Unit::class, [Lambda("action", output = Indexed::class)])])<!>
interface LambdaModelOutput

<!GENERIC_OUTSIDE_INLINE!>@Service(id = "test.GenericFunction", functions = [Function("echo", AnyValue::class, Unit::class)])<!>
interface GenericFunction
