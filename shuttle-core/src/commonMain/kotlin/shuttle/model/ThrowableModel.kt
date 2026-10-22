package shuttle.model

import shuttle.annotation.FunctionOutput
import kotlin.jvm.JvmInline

@FunctionOutput
@JvmInline
public value class ThrowableModel(public val message: String?)
