package shuttle.client.compiler.block

internal interface Label {

    val task: Task
    val isPlaced: Boolean

    fun place()
}