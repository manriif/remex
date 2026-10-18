package shuttle.model

import shuttle.annotation.Input
import shuttle.annotation.Output
import kotlin.jvm.JvmInline

@Input
@Output
@JvmInline
public value class ThrowableModel(public val message: String?)