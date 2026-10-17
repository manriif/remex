package shuttle.builtin

import shuttle.annotation.Exportable
import shuttle.annotation.Importable
import shuttle.annotation.Receiver
import kotlin.jvm.JvmInline

@Importable
@Exportable
@JvmInline
public value class IntPrimitive(@Receiver public val value: Int)

@Importable
@Exportable
@JvmInline
public value class StringPrimitive(@Receiver public val value: String)