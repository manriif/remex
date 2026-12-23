package remex.compiler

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
            val streams = setOf(flow, flowCollector)
            val collect = Name.identifier("collect")

            /**
             * The hot flows, which live apart from their collectors.
             */
            val hot = setOf("StateFlow", "MutableStateFlow", "SharedFlow", "MutableSharedFlow")
                .mapTo(mutableSetOf()) { ClassId(fqn, Name.identifier(it)) }
        }
    }
}
