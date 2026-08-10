package shuttle.client.function

import kotlin.jvm.JvmInline

/**
 * Default implementation of [FunctionIdentifier].
 */
@JvmInline
internal value class DefaultFunctionIdentifier(override val identifier: Short) : FunctionIdentifier