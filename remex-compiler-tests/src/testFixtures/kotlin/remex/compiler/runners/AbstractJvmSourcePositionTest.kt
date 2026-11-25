package remex.compiler.runners

import org.jetbrains.kotlin.test.builders.TestConfigurationBuilder
import remex.compiler.services.configureSourcePositions

open class AbstractJvmSourcePositionTest : AbstractJvmIrTextTest() {

    override fun configure(builder: TestConfigurationBuilder) {
        super.configure(builder)
        builder.configureSourcePositions()
    }
}
