package shuttle.plugins.compiler

import org.jetbrains.kotlin.fir.extensions.predicate.DeclarationPredicate
import org.jetbrains.kotlin.fir.extensions.predicate.LookupPredicate
import org.jetbrains.kotlin.name.CallableId
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.FqName
import org.jetbrains.kotlin.name.Name

internal object Shuttle {

    val fqn = FqName("shuttle")

    ///////////////////////////////////////////////////////////////////////////
    // Annotation
    ///////////////////////////////////////////////////////////////////////////

    object Annotation {

        val fqn = Shuttle.fqn.child(Name.identifier("annotation"))

        private fun predicateFor(classId: ClassId) =
            LookupPredicate.create { annotated(classId.asSingleFqName()) }

        private fun parentPredicateFor(classId: ClassId) =
            DeclarationPredicate.create { parentAnnotated(classId.asSingleFqName()) }

        object Service {

            val classId = ClassId(fqn, Name.identifier("Service"))
            val predicate = predicateFor(classId)
            val id = Name.identifier("id")
            val functions = Name.identifier("functions")
            val faults = Name.identifier("faults")
        }

        object Function {

            val classId = ClassId(fqn, Name.identifier("Function"))
            val name = Name.identifier("name")
            val input = Name.identifier("input")
            val output = Name.identifier("output")
            val suspend = Name.identifier("suspend")
        }

        object Fault {

            val classId = ClassId(fqn, Name.identifier("Fault"))
            val id = Name.identifier("id")
            val model = Name.identifier("model")
        }

        object ClientService {

            val classId = ClassId(fqn, Name.identifier("ClientService"))
            val predicate = predicateFor(classId)
            val service = Name.identifier("service")
        }

        object ServerService {

            val classId = ClassId(fqn, Name.identifier("ServerService"))
            val predicate = predicateFor(classId)
            val service = Name.identifier("service")
        }

        object ClientEnvironment {

            val classId = ClassId(fqn, Name.identifier("ClientEnvironment"))
            val predicate = predicateFor(classId)
            val services = Name.identifier("services")
        }

        object ServerEnvironment {

            val classId = ClassId(fqn, Name.identifier("ServerEnvironment"))
            val predicate = predicateFor(classId)
            val services = Name.identifier("services")
        }

        object FunctionInput {

            val classId = ClassId(fqn, Name.identifier("FunctionInput"))
            val predicate = predicateFor(classId)
            val parentPredicate = parentPredicateFor(classId)
        }

        object FunctionOutput {

            val classId = ClassId(fqn, Name.identifier("FunctionOutput"))
            val predicate = predicateFor(classId)
            val parentPredicate = parentPredicateFor(classId)
        }

        object Receiver {

            val classId = ClassId(fqn, Name.identifier("Receiver"))
            val predicate = predicateFor(classId)
        }

        object ProgramInput {

            val classId = ClassId(fqn, Name.identifier("ProgramInput"))
            val predicate = predicateFor(classId)
            val parentPredicate = parentPredicateFor(classId)
        }

        object ProgramOutput {

            val classId = ClassId(fqn, Name.identifier("ProgramOutput"))
            val predicate = predicateFor(classId)
            val parentPredicate = parentPredicateFor(classId)
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Adapter
    ///////////////////////////////////////////////////////////////////////////

    object Adapter {

        val fqn = Shuttle.fqn.child(Name.identifier("adapter"))
        val importName = Name.identifier("Import")
        val exportName = Name.identifier("Export")

        object ImportAdapter {

            val classId = ClassId(fqn, Name.identifier("ImportAdapter"))
            val create = CallableId(classId, Name.identifier("create"))
        }

        object Importer {

            val classId = ClassId(fqn, Name.identifier("Importer"))
            val import = CallableId(classId, Name.identifier("import"))
        }

        object ExportAdapter {

            val classId = ClassId(fqn, Name.identifier("ExportAdapter"))
            val describe = CallableId(classId, Name.identifier("describe"))
            val convert = CallableId(classId, Name.identifier("convert"))
            val export = Name.identifier("export")
        }

        object Exporter {

            val classId = ClassId(fqn, Name.identifier("Exporter"))
            val export = CallableId(classId, Name.identifier("export"))
        }

        object Converter {

            val classId = ClassId(fqn, Name.identifier("Converter"))
            val value = CallableId(classId, Name.identifier("value"))
        }

        object Descriptor {

            val classId = ClassId(fqn, Name.identifier("Descriptor"))
            val describe = CallableId(classId, Name.identifier("describe"))
        }

        object DescriptorScope {

            val classId = ClassId(fqn, Name.identifier("DescriptorScope"))
            val property = CallableId(classId, Name.identifier("property"))
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Primitive
    ///////////////////////////////////////////////////////////////////////////

    object Primitive {

        val fqn = Shuttle.fqn.child(Name.identifier("primitive"))

        val primitive = ClassId(fqn, Name.identifier("Primitive"))
        val builtin = ClassId(fqn, Name.identifier("BuiltinPrimitive"))
        val optional = ClassId(fqn, Name.identifier("OptionalPrimitive"))

        val boolean = ClassId(fqn, Name.identifier("BooleanPrimitive"))
        val byte = ClassId(fqn, Name.identifier("BytePrimitive"))
        val short = ClassId(fqn, Name.identifier("ShortPrimitive"))
        val int = ClassId(fqn, Name.identifier("IntPrimitive"))
        val long = ClassId(fqn, Name.identifier("LongPrimitive"))
        val float = ClassId(fqn, Name.identifier("FloatPrimitive"))
        val double = ClassId(fqn, Name.identifier("DoublePrimitive"))
        val char = ClassId(fqn, Name.identifier("CharPrimitive"))
        val string = ClassId(fqn, Name.identifier("StringPrimitive"))
        val byteArray = ClassId(fqn, Name.identifier("ByteArrayPrimitive"))

        val builtins = listOf(boolean, byte, short, int, long, float, double, char, string, byteArray)

        val flow = ClassId(fqn, Name.identifier("FlowPrimitive"))
        val flowCollector = ClassId(fqn, Name.identifier("FlowCollectorPrimitive"))
    }

    ///////////////////////////////////////////////////////////////////////////
    // Client
    ///////////////////////////////////////////////////////////////////////////

    object Client {

        val fqn = Shuttle.fqn.child(Name.identifier("client"))

        object Adapter {

            val fqn = Client.fqn.child(Name.identifier("adapter"))

            object ReferenceImportAdapter {

                val classId = ClassId(fqn, Name.identifier("ReferenceImportAdapter"))
                val create = CallableId(classId, Name.identifier("create"))
            }

            object ReferenceImporter {

                val classId = ClassId(fqn, Name.identifier("ReferenceImporter"))
                val import = CallableId(classId, Name.identifier("import"))
            }
        }

        object Dsl {

            val fqn = Client.fqn.child(Name.identifier("dsl"))

            object Reference {

                val fqn = Dsl.fqn.child(Name.identifier("reference"))

                val optional = ClassId(fqn, Name.identifier("OptionalReference"))

                val boolean = ClassId(fqn, Name.identifier("BooleanReference"))
                val byte = ClassId(fqn, Name.identifier("ByteReference"))
                val short = ClassId(fqn, Name.identifier("ShortReference"))
                val int = ClassId(fqn, Name.identifier("IntReference"))
                val long = ClassId(fqn, Name.identifier("LongReference"))
                val float = ClassId(fqn, Name.identifier("FloatReference"))
                val double = ClassId(fqn, Name.identifier("DoubleReference"))
                val char = ClassId(fqn, Name.identifier("CharReference"))
                val string = ClassId(fqn, Name.identifier("StringReference"))
                val byteArray = ClassId(fqn, Name.identifier("ByteArrayReference"))

                val builtins = listOf(boolean, byte, short, int, long, float, double, char, string, byteArray)

                val flow = ClassId(fqn, Name.identifier("FlowReference"))
                val flowCollector = ClassId(fqn, Name.identifier("FlowCollectorReference"))
            }
        }

        object Function {

            val fqn = Client.fqn.child(Name.identifier("function"))

            object FunctionFactory {

                val classId = ClassId(fqn, Name.identifier("FunctionFactory"))
                val creating = CallableId(classId, Name.identifier("creating"))
            }
        }

        object Environment {

            val fqn = Client.fqn.child(Name.identifier("environment"))

            object ClientEnvironment {

                val classId = ClassId(fqn, Name.identifier("ClientEnvironment"))

                object Factory {

                    val classId =
                        ClientEnvironment.classId.createNestedClassId(Name.identifier("Factory"))
                    val create = CallableId(classId, Name.identifier("create"))
                }
            }
        }
    }
}