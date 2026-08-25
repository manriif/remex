package shuttle.client.program.compile

import shuttle.closeable.UnsafeCloseableScope

internal class Frame :
    CompilerElement,
    UnsafeCloseableScope() {

    val elements: List<CompilerElement>
        field = mutableListOf<CompilerElement>()

    fun add(element: CompilerElement): Unit = notClosed {
        elements.add(element)
    }
}