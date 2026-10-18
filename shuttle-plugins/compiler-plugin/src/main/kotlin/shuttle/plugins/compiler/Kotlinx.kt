package shuttle.plugins.compiler

import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.FqName
import org.jetbrains.kotlin.name.Name

internal object Kotlinx {

    val fqn = FqName("kotlinx")

    object Coroutines {

        val fqn = Kotlinx.fqn.child(Name.identifier("coroutines"))

        object Flow {

            val fqn = Coroutines.fqn.child(Name.identifier("flow"))

            val flow = ClassId(fqn, Name.identifier("Flow"))
            val flowCollector = ClassId(fqn, Name.identifier("FlowCollector"))
        }
    }
}
