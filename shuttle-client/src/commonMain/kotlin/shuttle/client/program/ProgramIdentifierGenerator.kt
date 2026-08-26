package shuttle.client.program

internal fun interface ProgramIdentifierGenerator {

    fun generate(): Short
}