package shuttle.compiler.runners

import org.jetbrains.kotlin.test.builders.TestConfigurationBuilder
import shuttle.compiler.services.configureApi

open class AbstractJvmApiTest : AbstractJvmDiagnosticTest() {

    override fun configure(builder: TestConfigurationBuilder) {
        super.configure(builder)
        builder.configureApi()
    }
}
