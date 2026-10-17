package shuttle.builtin

import shuttle.annotation.Exportable
import shuttle.annotation.Importable
import shuttle.annotation.Receiver
import kotlin.jvm.JvmInline

@Importable
@Exportable
@Receiver
@JvmInline
public value class IntPrimitive(public val value: Int)

@Importable
@Exportable
@Receiver
@JvmInline
public value class StringPrimitive(public val value: String)