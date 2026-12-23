package remex.compiler

import org.jetbrains.kotlin.generators.dsl.junit5.generateTestGroupSuiteWithJUnit5
import remex.compiler.runners.AbstractJvmApiTest
import remex.compiler.runners.AbstractJvmDiagnosticTest
import remex.compiler.runners.AbstractJvmIrTextTest
import remex.compiler.runners.AbstractJvmSharedModuleTest
import remex.compiler.runners.AbstractJvmSourcePositionTest

fun main(args: Array<String>) {
    generateTestGroupSuiteWithJUnit5 {
        testGroup(testsRoot = args[0], testDataRoot = args[1]) {
            testClass<AbstractJvmDiagnosticTest> {
                model("diagnostics")
            }

            testClass<AbstractJvmIrTextTest> {
                model("ir")
            }

            testClass<AbstractJvmSharedModuleTest> {
                model("shared")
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
