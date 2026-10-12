package shuttle.client.compiler.block

internal interface Label {

    val isPlaced: Boolean

    fun place()
}