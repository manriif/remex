package shuttle.model

import shuttle.annotation.Input
import shuttle.annotation.Output
import shuttle.annotation.Receiver
import kotlin.jvm.JvmInline

@Input
@Output
@Receiver
@JvmInline
public value class IntModel(public val value: Int) {

    public companion object
}

@Input
@Output
@Receiver
@JvmInline
public value class StringModel(public val value: String)