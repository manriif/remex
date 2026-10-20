package shuttle.model

import shuttle.annotation.FunctionInput
import shuttle.annotation.FunctionOutput
import kotlin.jvm.JvmInline

@FunctionInput
@FunctionOutput
@JvmInline
public value class ThrowableModel(public val message: String?)