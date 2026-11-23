package shuttle.compiler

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

        // The API reserved for generated code, which generated sources opt in to.
        object ShuttleGeneratedApi {

            val classId = ClassId(fqn, Name.identifier("ShuttleGeneratedApi"))
        }

        object Service {

            val classId = ClassId(fqn, Name.identifier("Service"))
            val predicate = predicateFor(classId)
            val id = Name.identifier("id")
            val resources = Name.identifier("resources")
            val composites = Name.identifier("composites")
            val faults = Name.identifier("faults")
            val dependencies = Name.identifier("dependencies")
            val handles = Name.identifier("handles")
        }

        object HandleBinding {

            val classId = ClassId(fqn, Name.identifier("HandleBinding"))
            val handle = Name.identifier("handle")
            val type = Name.identifier("type")
        }

        object Composite {

            val classId = ClassId(fqn, Name.identifier("Composite"))
            val type = Name.identifier("type")
            val mapper = Name.identifier("mapper")
        }

        object ResourceBinding {

            val classId = ClassId(fqn, Name.identifier("ResourceBinding"))
            val resource = Name.identifier("resource")
            val type = Name.identifier("type")
        }

        object Inline {

            val classId = ClassId(fqn, Name.identifier("Inline"))
        }

        object TaskBody {

            val classId = ClassId(fqn, Name.identifier("TaskBody"))
        }

        object KDoc {

            val classId = ClassId(fqn, Name.identifier("KDoc"))
            val text = Name.identifier("text")
        }

        object Suspending {

            val classId = ClassId(fqn, Name.identifier("Suspending"))
        }

        object Crossinline {

            val classId = ClassId(fqn, Name.identifier("Crossinline"))
        }

        object ClientCallback {

            val classId = ClassId(fqn, Name.identifier("ClientCallback"))
        }

        object Blocking {

            val classId = ClassId(fqn, Name.identifier("Blocking"))
        }

        object ProgramOnly {

            val classId = ClassId(fqn, Name.identifier("ProgramOnly"))
        }

        // Stands for the type parameter of an inline function. No such class exists.
        object TypeParameter {

            val classId = ClassId(fqn, Name.identifier("TypeParameter"))
        }

        object Fault {

            val classId = ClassId(fqn, Name.identifier("Fault"))
            val predicate = predicateFor(classId)
            val parentPredicate = parentPredicateFor(classId)
        }

        object ClientService {

            val classId = ClassId(fqn, Name.identifier("ClientService"))
            val predicate = predicateFor(classId)
            val parentPredicate = parentPredicateFor(classId)
            val service = Name.identifier("service")
            val dependencies = Name.identifier("dependencies")
        }

        object ServerService {

            val classId = ClassId(fqn, Name.identifier("ServerService"))
            val predicate = predicateFor(classId)
            val parentPredicate = parentPredicateFor(classId)
            val service = Name.identifier("service")
            val dependencies = Name.identifier("dependencies")
            val resources = Name.identifier("resources")
            val handles = Name.identifier("handles")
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
        val genericAdapter = ClassId(fqn, Name.identifier("GenericAdapter"))
        val importName = Name.identifier("Import")
        val exportName = Name.identifier("Export")
        val transferName = Name.identifier("Transfer")
        val adapterName = Name.identifier("Adapter")

        // The companion function computing the default of a function input field.
        fun defaultName(field: Name): Name = Name.identifier("${field}Default")

        val nullableTypeArgument = ClassId(fqn, Name.identifier("NullableTypeArgument"))
        val nullableSealedAdapter = ClassId(fqn, Name.identifier("NullableSealedAdapter"))
        val clientCallbackAdapter = ClassId(fqn, Name.identifier("ClientCallbackAdapter"))

        object ImportAdapter {

            val classId = ClassId(fqn, Name.identifier("ImportAdapter"))
            val create = CallableId(classId, Name.identifier("create"))
        }

        object Importer {

            val classId = ClassId(fqn, Name.identifier("Importer"))
        }

        object ExportDescriptor {

            val classId = ClassId(fqn, Name.identifier("ExportDescriptor"))
            val describe = CallableId(classId, Name.identifier("describe"))
        }

        object ExportAdapter {

            val classId = ClassId(fqn, Name.identifier("ExportAdapter"))
            val convert = CallableId(classId, Name.identifier("convert"))
            val export = Name.identifier("export")
        }

        object TransferAdapter {

            val classId = ClassId(fqn, Name.identifier("TransferAdapter"))
        }

        // Maps a composite to its transfer.
        object Mapper {

            val classId = ClassId(fqn, Name.identifier("Mapper"))
        }

        // The mapper of an enum no composite maps, built from its entries.
        object EnumMapper {

            val classId = ClassId(fqn, Name.identifier("EnumMapper"))
        }

        object SealedObjectMapper {

            val classId = ClassId(fqn, Name.identifier("SealedObjectMapper"))
        }

        object SubtypeMapper {

            val classId = ClassId(fqn, Name.identifier("SubtypeMapper"))
        }

        object Exporter {

            val classId = ClassId(fqn, Name.identifier("Exporter"))
        }

        object Converter {

            val classId = ClassId(fqn, Name.identifier("Converter"))
        }

        // A sealed model is one leaf of its case. Its classes are types programs narrow to.
        object Sealed {

            val twin = ClassId(fqn, Name.identifier("SealedTwin"))
            val type = ClassId(fqn, Name.identifier("SealedType"))
            val caseType = ClassId(fqn, Name.identifier("SealedCaseType"))
            val case = ClassId(fqn, Name.identifier("SealedCase"))
            val cases = Name.identifier("cases")
            val caseTypeFunction = Name.identifier("caseType")
            val describe = CallableId(fqn, Name.identifier("describeSealed"))
            val convert = CallableId(fqn, Name.identifier("convertSealed"))
            val create = CallableId(fqn, Name.identifier("createSealed"))
            val describeProperty = CallableId(fqn, Name.identifier("describeSealedProperty"))
        }

        // A twin lays itself out through a scope.
        object Twin {

            val classId = ClassId(fqn, Name.identifier("Twin"))
            val layout = Name.identifier("layout")
            val scope = Name.identifier("scope")
            val scopeClassId = ClassId(fqn, Name.identifier("TwinScope"))
            val model = Name.identifier("model")
            val field = Name.identifier("field")
            val sealedField = Name.identifier("sealedField")
            val optionalField = Name.identifier("optionalField")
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
    // Reference
    ///////////////////////////////////////////////////////////////////////////

    object Reference {

        val fqn = Shuttle.fqn.child(Name.identifier("reference"))

        val reference = ClassId(fqn, Name.identifier("Reference"))
        val optional = ClassId(fqn, Name.identifier("OptionalReference"))
        val sealed = ClassId(fqn, Name.identifier("SealedReference"))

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
        val clientCallback = ClassId(fqn, Name.identifier("ClientCallbackReference"))
        val resource = ClassId(fqn, Name.identifier("ResourceReference"))
        val handle = ClassId(fqn, Name.identifier("HandleReference"))
        val composite = ClassId(fqn, Name.identifier("CompositeReference"))
        val builtin = ClassId(fqn, Name.identifier("BuiltinReference"))
        val number = ClassId(fqn, Name.identifier("NumberReference"))
        val comparable = ClassId(fqn, Name.identifier("ComparableReference"))
        val typed = ClassId(fqn, Name.identifier("TypedReference"))
        val collection = ClassId(fqn, Name.identifier("CollectionReference"))
        val list = ClassId(fqn, Name.identifier("ListReference"))
        val set = ClassId(fqn, Name.identifier("SetReference"))
        val map = ClassId(fqn, Name.identifier("MapReference"))
        val array = ClassId(fqn, Name.identifier("ArrayReference"))
        val pair = ClassId(fqn, Name.identifier("PairReference"))
        val triple = ClassId(fqn, Name.identifier("TripleReference"))

        object CompositeAdapter {

            val classId = ClassId(fqn, Name.identifier("CompositeAdapter"))
        }

        object OptionalAdapter {

            val classId = ClassId(fqn, Name.identifier("OptionalAdapter"))
        }

        object ResourceAdapter {

            val classId = ClassId(fqn, Name.identifier("ResourceAdapter"))
            val of = Name.identifier("of")
        }

        object HandleAdapter {

            val classId = ClassId(fqn, Name.identifier("HandleAdapter"))
        }

        object BuiltinAdapters {

            val classId = ClassId(fqn, Name.identifier("BuiltinAdapters"))
        }

        object StreamAdapter {

            val classId = ClassId(fqn, Name.identifier("StreamAdapter"))
        }

        object ListExportAdapter {

            val classId = ClassId(fqn, Name.identifier("ListExportAdapter"))
        }

        object FlowExportAdapter {

            val classId = ClassId(fqn, Name.identifier("FlowExportAdapter"))
        }

        object SetExportAdapter {

            val classId = ClassId(fqn, Name.identifier("SetExportAdapter"))
        }

        object ArrayExportAdapter {

            val classId = ClassId(fqn, Name.identifier("ArrayExportAdapter"))
        }

        object MapExportAdapter {

            val classId = ClassId(fqn, Name.identifier("MapExportAdapter"))
        }

        object OptionalExportAdapter {

            val classId = ClassId(fqn, Name.identifier("OptionalExportAdapter"))
        }

        object PairInputAdapter {

            val classId = ClassId(fqn, Name.identifier("PairInputAdapter"))
        }

        object PairOutputAdapter {

            val classId = ClassId(fqn, Name.identifier("PairOutputAdapter"))
        }

        object TripleInputAdapter {

            val classId = ClassId(fqn, Name.identifier("TripleInputAdapter"))
        }

        object TripleOutputAdapter {

            val classId = ClassId(fqn, Name.identifier("TripleOutputAdapter"))
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Stdlib
    ///////////////////////////////////////////////////////////////////////////

    // The mirror of the Kotlin standard library: its service, its builtin types and its faults.
    object Stdlib {

        val fqn = Shuttle.fqn.child(Name.identifier("stdlib"))

        // The only service declaring builtin types.
        val service = ClassId(fqn, Name.identifier("StdlibService"))

        // The root of every fault.
        val throwable = ClassId(fqn, Name.identifier("Throwable"))
    }

    ///////////////////////////////////////////////////////////////////////////
    // Resource
    ///////////////////////////////////////////////////////////////////////////

    object Resource {

        val fqn = Shuttle.fqn.child(Name.identifier("resource"))

        // What clients hold of a resource the server keeps.
        val handle = ClassId(fqn, Name.identifier("ResourceHandle"))
    }

    object Handle {

        val fqn = Shuttle.fqn.child(Name.identifier("handle"))

        // What server models hold of an object the server owns.
        val serverHandle = ClassId(fqn, Name.identifier("ServerHandle"))
    }

    ///////////////////////////////////////////////////////////////////////////
    // Client
    ///////////////////////////////////////////////////////////////////////////

    object Client {

        val fqn = Shuttle.fqn.child(Name.identifier("client"))

        object Adapter {

            val fqn = Client.fqn.child(Name.identifier("adapter"))

            val referenceNullableSealedAdapter =
                ClassId(fqn, Name.identifier("ReferenceNullableSealedAdapter"))

            object ReferenceImportAdapter {

                val classId = ClassId(fqn, Name.identifier("ReferenceImportAdapter"))
                val create = CallableId(classId, Name.identifier("create"))
            }

            object ReferenceTransferAdapter {

                val classId = ClassId(fqn, Name.identifier("ReferenceTransferAdapter"))
            }

            object ValueExportAdapter {

                val classId = ClassId(fqn, Name.identifier("ValueExportAdapter"))
            }

            object ReferenceImporter {

                val classId = ClassId(fqn, Name.identifier("ReferenceImporter"))
            }

            val optionalField = CallableId(fqn, Name.identifier("optionalField"))
            val varargOf = CallableId(fqn, Name.identifier("varargOf"))

            object ReferenceBuiltinAdapter {

                val classId = ClassId(fqn, Name.identifier("ReferenceBuiltinAdapter"))
            }

            object ReferenceStreamAdapter {

                val classId = ClassId(fqn, Name.identifier("ReferenceStreamAdapter"))
            }

            object ReferenceFunctionAdapter {

                val classId = ClassId(fqn, Name.identifier("ReferenceFunctionAdapter"))
            }

            object ReferenceOptionalAdapter {

                val classId = ClassId(fqn, Name.identifier("ReferenceOptionalAdapter"))
            }

            object ReferencePairAdapter {

                val classId = ClassId(fqn, Name.identifier("ReferencePairAdapter"))
            }

            object ReferenceTripleAdapter {

                val classId = ClassId(fqn, Name.identifier("ReferenceTripleAdapter"))
            }
        }

        object Dsl {

            val fqn = Client.fqn.child(Name.identifier("dsl"))

            val serviceLambda = CallableId(fqn, Name.identifier("ServiceLambda"))

            object Reference {

                val fqn = Dsl.fqn.child(Name.identifier("reference"))

                val throwable = ClassId(fqn, Name.identifier("ThrowableReference"))
                val fault = ClassId(fqn, Name.identifier("FaultReference"))
                val mutableCollection = ClassId(fqn, Name.identifier("MutableCollectionReference"))
                val mutableList = ClassId(fqn, Name.identifier("MutableListReference"))
                val mutableSet = ClassId(fqn, Name.identifier("MutableSetReference"))
                val mutableMap = ClassId(fqn, Name.identifier("MutableMapReference"))
                val mutableEntry = ClassId(fqn, Name.identifier("MutableEntryReference"))
                val comparator = ClassId(fqn, Name.identifier("ComparatorReference"))
                val stringBuilder = ClassId(fqn, Name.identifier("StringBuilderReference"))
                val job = ClassId(fqn, Name.identifier("JobReference"))
                val mutex = ClassId(fqn, Name.identifier("MutexReference"))
                val asHandle = CallableId(fqn, Name.identifier("AsHandle"))
            }
        }

        object ClientEnvironmentFactory {

            val classId = ClassId(fqn, Name.identifier("ClientEnvironmentFactory"))
            val create = Name.identifier("create")
        }

        object BlockScope {

            val classId = ClassId(Dsl.fqn, Name.identifier("BlockScope"))
            val sourceEnter = Name.identifier("SourceEnter")
            val sourceCurrent = Name.identifier("SourceCurrent")
            val sourceLine = Name.identifier("SourceLine")
            val sourceExit = Name.identifier("SourceExit")
        }

        object BlockDsl {

            val classId = ClassId(Dsl.fqn, Name.identifier("BlockDsl"))
        }

        object LoopControl {

            val classId = ClassId(
                Dsl.fqn.child(Name.identifier("flow")),
                Name.identifier("LoopControl")
            )
        }

        object NullLiterals {

            val classId = ClassId(
                Dsl.fqn.child(Name.identifier("literal")),
                Name.identifier("NullLiterals")
            )
        }

        object LiteralScope {

            val classId = ClassId(
                Dsl.fqn.child(Name.identifier("literal")),
                Name.identifier("LiteralScope")
            )
        }

        object Invocable {

            val fqn = Client.fqn.child(Name.identifier("invocable"))

            val classId = ClassId(fqn, Name.identifier("Invocable"))
            val invoke = Name.identifier("invoke")
        }

        object Stream {

            val fqn = Client.fqn.child(Name.identifier("stream"))

            val invocationFlow = CallableId(fqn, Name.identifier("invocationFlow"))
        }

        object Stdlib {

            val fqn = Client.fqn.child(Name.identifier("stdlib"))

            val clientService = ClassId(fqn, Name.identifier("StdlibClientService"))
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
            val builtinClientServices = listOf(Stdlib.clientService)

            object ClientServiceRegistrars {

                val classId = ClassId(fqn, Name.identifier("ClientServiceRegistrars"))
                val functions = Name.identifier("functions")
                val faults = Name.identifier("faults")
                val composites = Name.identifier("composites")
            }
        }

        object FunctionRegistrar {

            val classId = ClassId(
                fqn.child(Name.identifier("function")),
                Name.identifier("FunctionRegistrar")
            )
            val create = Name.identifier("create")
            val createGeneric = Name.identifier("createGeneric")
        }

        object GenericFunction {

            val classId = ClassId(
                fqn.child(Name.identifier("function")),
                Name.identifier("GenericFunction")
            )
            val invocable = Name.identifier("invocable")
        }

        object CompositeRegistrar {

            val create = Name.identifier("create")
        }

        object Fault {

            val fqn = Client.fqn.child(Name.identifier("fault"))

            object FaultRegistrar {

                val create = Name.identifier("create")
                val createAbstract = Name.identifier("createAbstract")
            }

            val reconstructor = ClassId(fqn, Name.identifier("FaultReconstructor"))
            val catchable = ClassId(fqn, Name.identifier("Catchable"))
            val concreteCatchable = ClassId(fqn, Name.identifier("ConcreteCatchable"))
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
            val resourceArgumentReader = ClassId(fqn, Name.identifier("ResourceArgumentReader"))
            val functionArgumentReader = ClassId(fqn, Name.identifier("FunctionArgumentReader"))
            val callArgumentReader = ClassId(fqn, Name.identifier("CallArgumentReader"))
            val serviceLambdaCall = ClassId(fqn, Name.identifier("ServiceLambdaCall"))
            val resultWriter = ClassId(fqn, Name.identifier("ResultWriter"))
            val functionResultWriter = ClassId(fqn, Name.identifier("FunctionResultWriter"))
            val resourceHandle = CallableId(fqn, Name.identifier("resourceHandle"))
            val resource = CallableId(fqn, Name.identifier("resource"))
            val serverHandle = CallableId(fqn, Name.identifier("serverHandle"))
            val handleValue = CallableId(fqn, Name.identifier("handleValue"))
        }

        object ServerEnvironmentFactory {

            val classId = ClassId(fqn, Name.identifier("ServerEnvironmentFactory"))

            // The type of the connections a server environment takes, which bounds its own.
            val connection = ClassId(
                Shuttle.fqn.child(Name.identifier("transport")),
                Name.identifier("Connection")
            )
        }

        object Service {

            val fqn = Server.fqn.child(Name.identifier("service"))

            object ServerServiceFactory {

                val classId = ClassId(fqn, Name.identifier("ServerServiceFactory"))
                val install = Name.identifier("install")
            }

            object ServerServiceRegistrar {

                val classId = ClassId(fqn, Name.identifier("ServerServiceRegistrar"))
                val install = Name.identifier("install")
            }

            // The default of a service parameter of an environment.
            val sharedService = CallableId(fqn, Name.identifier("sharedService"))

            object ServerServiceRegistrars {

                val classId = ClassId(fqn, Name.identifier("ServerServiceRegistrars"))
                val functions = Name.identifier("functions")
                val faults = Name.identifier("faults")
                val composites = Name.identifier("composites")
            }
        }

        // The create function of ServerFunctionRegistrar, ServerFaultRegistrar and
        // ServerCompositeRegistrar.
        val create = Name.identifier("create")
        val createAbstract = Name.identifier("createAbstract")
        val createBlocking = Name.identifier("createBlocking")

        object Function {

            val fqn = Server.fqn.child(Name.identifier("function"))

            val blockingCall = ClassId(fqn, Name.identifier("BlockingCall"))
            val run = Name.identifier("run")
        }

        object Composite {

            val fqn = Server.fqn.child(Name.identifier("composite"))

            val order = ClassId(fqn, Name.identifier("CompositeOrder"))
        }
    }
}