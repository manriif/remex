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
            val parentPredicate = parentPredicateFor(classId)
            val service = Name.identifier("service")
        }

        object ServerService {

            val classId = ClassId(fqn, Name.identifier("ServerService"))
            val predicate = predicateFor(classId)
            val parentPredicate = parentPredicateFor(classId)
            val service = Name.identifier("service")
        }

        object ClientEnvironment {

            val classId = ClassId(fqn, Name.identifier("ClientEnvironment"))
            val predicate = predicateFor(classId)
            val parentPredicate = parentPredicateFor(classId)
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

        object FunctionTransfer {

            val classId = ClassId(fqn, Name.identifier("FunctionTransfer"))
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

        object ProgramTransfer {

            val classId = ClassId(fqn, Name.identifier("ProgramTransfer"))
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
        val transferName = Name.identifier("Transfer")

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

        object TransferAdapter {

            val classId = ClassId(fqn, Name.identifier("TransferAdapter"))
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

        val builtins = listOf(
            boolean, byte, short, int, long, float, double, char, string, byteArray
        )

        val flow = ClassId(fqn, Name.identifier("FlowPrimitive"))
        val flowCollector = ClassId(fqn, Name.identifier("FlowCollectorPrimitive"))

        object BuiltinAdapters {

            val classId = ClassId(fqn, Name.identifier("BuiltinAdapters"))
        }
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

            object ReferenceTransferAdapter {

                val classId = ClassId(fqn, Name.identifier("ReferenceTransferAdapter"))
            }

            object ReferenceImporter {

                val classId = ClassId(fqn, Name.identifier("ReferenceImporter"))
                val import = CallableId(classId, Name.identifier("import"))
            }
        }

        object Primitive {

            val fqn = Client.fqn.child(Name.identifier("primitive"))

            object ReferenceBuiltinAdapter {

                val classId = ClassId(fqn, Name.identifier("ReferenceBuiltinAdapter"))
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

                val builtins = listOf(
                    boolean, byte, short, int, long, float, double, char, string, byteArray
                )

                val flow = ClassId(fqn, Name.identifier("FlowReference"))
                val flowCollector = ClassId(fqn, Name.identifier("FlowCollectorReference"))
                val throwable = ClassId(fqn, Name.identifier("ThrowableReference"))
            }
        }

        object ClientEnvironmentFactory {

            val classId = ClassId(fqn, Name.identifier("ClientEnvironmentFactory"))
            val create = Name.identifier("create")
        }

        object BlockScope {

            val classId = ClassId(Dsl.fqn, Name.identifier("BlockScope"))
        }

        object Invocable {

            val fqn = Client.fqn.child(Name.identifier("invocable"))

            val classId = ClassId(fqn, Name.identifier("Invocable"))
            val invocation = ClassId(fqn, Name.identifier("Invocation"))
            val invoke = Name.identifier("invoke")
        }

        object Service {

            val fqn = Client.fqn.child(Name.identifier("service"))

            object ServiceContainer {

                val classId = ClassId(fqn, Name.identifier("ServiceContainer"))
                val services = Name.identifier("services")
            }

            object ClientServiceFactory {

                val classId = ClassId(fqn, Name.identifier("ClientServiceFactory"))
                val create = Name.identifier("create")
            }

            object ClientServiceRegistrar {

                val classId = ClassId(fqn, Name.identifier("ClientServiceRegistrar"))
                val register = Name.identifier("register")
            }

            // Injected into every environment.
            val builtinClientServices = listOf(
                "CoreClientService",
                "IntClientService",
                "LongClientService",
                "FloatClientService",
                "DoubleClientService",
                "CharClientService",
                "StringClientService",
                "ByteArrayClientService"
            ).map { ClassId(fqn, Name.identifier(it)) }

            object ClientServiceRegistrars {

                val classId = ClassId(fqn, Name.identifier("ClientServiceRegistrars"))
                val functions = Name.identifier("functions")
                val faults = Name.identifier("faults")
            }
        }

        object FunctionRegistrar {

            val classId = ClassId(
                fqn.child(Name.identifier("function")),
                Name.identifier("FunctionRegistrar")
            )
            val create = Name.identifier("create")
        }

        object Fault {

            val fqn = Client.fqn.child(Name.identifier("fault"))

            object FaultRegistrar {

                val classId = ClassId(fqn, Name.identifier("FaultRegistrar"))
                val create = Name.identifier("create")
            }

            val reconstructor = ClassId(fqn, Name.identifier("FaultReconstructor"))
            val catchable = ClassId(fqn, Name.identifier("Catchable"))
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Server
    ///////////////////////////////////////////////////////////////////////////

    object Server {

        val fqn = Shuttle.fqn.child(Name.identifier("server"))

        object Adapter {

            val fqn = Server.fqn.child(Name.identifier("adapter"))

            val argumentReader = ClassId(fqn, Name.identifier("ArgumentReader"))
            val resultWriter = ClassId(fqn, Name.identifier("ResultWriter"))
        }

        object Service {

            val fqn = Server.fqn.child(Name.identifier("service"))

            val serverService = ClassId(fqn, Name.identifier("ServerService"))

            object ServerServiceFactory {

                val classId = ClassId(fqn, Name.identifier("ServerServiceFactory"))
                val create = Name.identifier("create")
            }
        }

        val serverEnvironment = ClassId(fqn, Name.identifier("ServerEnvironment"))

        val serverFunction = CallableId(
            fqn.child(Name.identifier("function")),
            Name.identifier("ServerFunction")
        )

        val serverFault = CallableId(
            fqn.child(Name.identifier("fault")),
            Name.identifier("ServerFault")
        )
    }
}