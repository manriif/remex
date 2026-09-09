package shuttle.client.compiler.block

internal interface BlockMarker {

    val isMarked: Boolean

    fun mark()
}