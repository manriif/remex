package shuttle.compiler.runners

import org.jetbrains.kotlin.test.builders.TestConfigurationBuilder
import shuttle.compiler.services.configureSourcePositions

open class AbstractJvmSourcePositionTest : AbstractJvmIrTextTest() {

    override fun configure(builder: TestConfigurationBuilder) {
        super.configure(builder)
        builder.configureSourcePositions()
    }
}
