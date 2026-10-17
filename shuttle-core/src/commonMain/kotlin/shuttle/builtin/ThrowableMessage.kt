package shuttle.builtin

import shuttle.annotation.Exportable
import shuttle.annotation.Importable
import kotlin.jvm.JvmInline

@Importable
@Exportable
@JvmInline
public value class ThrowableMessage(public val message: String?)