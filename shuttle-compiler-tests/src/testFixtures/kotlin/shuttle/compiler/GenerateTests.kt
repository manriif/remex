package shuttle.compiler

import org.jetbrains.kotlin.generators.dsl.junit5.generateTestGroupSuiteWithJUnit5
import shuttle.compiler.runners.AbstractJvmApiTest
import shuttle.compiler.runners.AbstractJvmDiagnosticTest
import shuttle.compiler.runners.AbstractJvmIrTextTest
import shuttle.compiler.runners.AbstractJvmSourcePositionTest

fun main(args: Array<String>) {
    generateTestGroupSuiteWithJUnit5 {
        testGroup(testsRoot = args[0], testDataRoot = args[1]) {
            testClass<AbstractJvmDiagnosticTest> {
                model("diagnostics")
            }

            testClass<AbstractJvmIrTextTest> {
                model("ir")
            }

            testClass<AbstractJvmApiTest> {
                model("api")
            }

            testClass<AbstractJvmSourcePositionTest> {
                model("positions")
            }
        }
    }
}
