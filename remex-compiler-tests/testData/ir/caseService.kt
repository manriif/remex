package test

import remex.adapter.Adapter
import remex.adapter.ArgumentsAdapter
import remex.annotation.ClientService
import remex.annotation.Model
import remex.annotation.RemexGeneratedApi
import remex.annotation.ServerService
import remex.annotation.Service
import remex.reference.SealedReference

enum class Level { Low, High }

@Model
sealed interface Shape {

    @Model
    class Circle(val radius: Double) : Shape

    @Model
    data object Empty : Shape
}

sealed class Signal {

    data object Hangup : Signal()

    data object Kill : Signal()
}

@Service(id = "test.CaseService")
interface CaseService {

    fun next(level: Level): Level

    fun scaled(shape: Shape): Shape

    fun signalOf(name: String): Signal
}

// Both sides register the cases of each hierarchy, which the server reads and writes by key.
@ServerService(CaseService::class)
class CaseServerService {

    override fun next(level: Level): Level = level

    override fun scaled(shape: Shape): Shape = shape

    override fun signalOf(name: String): Signal = Signal.Hangup
}

@ClientService(CaseService::class)
class CaseClientService

// What the API writer generates for the function that takes and gives a sealed value, which is
// no plain one.
@OptIn(RemexGeneratedApi::class)
internal object CaseClientServiceSignatures {

    val scaled13f30a36Input: ArgumentsAdapter = ArgumentsAdapter(Shape)

    val scaled13f30a36Output: Adapter<Shape, SealedReference<Shape>> = Shape
}
