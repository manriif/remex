/**
 * Copyright (C) 2026 Maanrifa Bacar Ali
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
package remex.compiler

import org.jetbrains.kotlin.fir.extensions.predicate.DeclarationPredicate
import org.jetbrains.kotlin.fir.extensions.predicate.LookupPredicate
import org.jetbrains.kotlin.name.CallableId
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.FqName
import org.jetbrains.kotlin.name.Name

internal object Remex {

    val fqn = FqName("remex")

    ///////////////////////////////////////////////////////////////////////////
    // Annotation
    ///////////////////////////////////////////////////////////////////////////

    object Annotation {

        val fqn = Remex.fqn.child(Name.identifier("annotation"))

        private fun predicateFor(classId: ClassId) =
            LookupPredicate.create { annotated(classId.asSingleFqName()) }

        private fun parentPredicateFor(classId: ClassId) =
            DeclarationPredicate.create { parentAnnotated(classId.asSingleFqName()) }

        /**
         * The API reserved for generated code, which generated sources opt in to.
         */
        object RemexGeneratedApi {

            val classId = ClassId(fqn, Name.identifier("RemexGeneratedApi"))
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

            val handle = Name.identifier("handle")
            val type = Name.identifier("type")
        }

        object Composite {

            val type = Name.identifier("type")
            val mapper = Name.identifier("mapper")
        }

        object ResourceBinding {

            val resource = Name.identifier("resource")
            val type = Name.identifier("type")
        }

        object Inline {

            val classId = ClassId(fqn, Name.identifier("Inline"))
            val predicate = predicateFor(classId)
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

        object Reevaluated {

            val classId = ClassId(fqn, Name.identifier("Reevaluated"))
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

        /**
         * Stands for a type parameter in a signature. No such class exists.
         */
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
            val services = Name.identifier("services")
        }

        object ServerEnvironment {

            val classId = ClassId(fqn, Name.identifier("ServerEnvironment"))
            val predicate = predicateFor(classId)
        }

        object Model {

            val classId = ClassId(fqn, Name.identifier("Model"))
            val predicate = predicateFor(classId)
            val parentPredicate = parentPredicateFor(classId)
        }

        /**
         * A model whose defaulted fields a program may leave out. The twins read it early, so it
         * is registered like a model.
         */
        object Defaulted {

            val classId = ClassId(fqn, Name.identifier("Defaulted"))
            val predicate = predicateFor(classId)
        }

        /**
         * The parameters that take an adapter whose adapted type is checked: the one of the
         * elements of a collection, and the one of a type argument of a generic function.
         */
        val elementAdapter = ClassId(fqn, Name.identifier("ElementAdapter"))
        val typeArgumentAdapter = ClassId(fqn, Name.identifier("TypeArgumentAdapter"))
    }

    ///////////////////////////////////////////////////////////////////////////
    // Adapter
    ///////////////////////////////////////////////////////////////////////////

    object Adapter {

        val fqn = Remex.fqn.child(Name.identifier("adapter"))
        val leafReader = ClassId(fqn, Name.identifier("LeafReader"))
        val leafWriter = ClassId(fqn, Name.identifier("LeafWriter"))
        val leaves = ClassId(fqn, Name.identifier("Leaves"))
        val lambdaCall = ClassId(fqn, Name.identifier("LambdaCall"))

        /**
         * Reads and writes the leaves of the values of a model, on both sides of the wire.
         */
        object LeafCodec {

            val classId = ClassId(fqn, Name.identifier("LeafCodec"))
            val read = Name.identifier("read")
            val write = Name.identifier("write")
            val absent = Name.identifier("absent")
            val readNullable = Name.identifier("readNullable")
            val writeNullable = Name.identifier("writeNullable")
            val absentNullable = Name.identifier("absentNullable")
            val value = Name.identifier("value")
        }

        val referenceName = Name.identifier("Reference")
        val adapterName = Name.identifier("Adapter")

        /**
         * The companion function computing the default of a function input field.
         */
        fun defaultName(field: Name): Name = Name.identifier("${field}Default")

        /**
         * The property of a twin for a field of its model, capitalized like every member that
         * programs read.
         */
        fun twinProperty(field: Name): Name =
            Name.identifier(field.asString().replaceFirstChar(Char::uppercaseChar))

        val nullableSealedAdapter = ClassId(fqn, Name.identifier("NullableSealedAdapter"))
        val clientCallbackAdapter = ClassId(fqn, Name.identifier("ClientCallbackAdapter"))

        /**
         * The adapter of a type, which every kind and every generated companion implements.
         */
        val adapter = ClassId(fqn, Name.identifier("Adapter"))

        /**
         * The adapter of a model, which its companion implements, or the adapter of a generic one.
         */
        val modelAdapter = ClassId(fqn, Name.identifier("ModelAdapter"))

        /**
         * The adapter of what an invocable takes or gives when that is nothing.
         */
        val unitAdapter = ClassId(fqn, Name.identifier("UnitAdapter"))

        /**
         * The adapter of the arguments of a function that takes more than one plain value, the
         * one of a nullable argument that a program may leave out, and what a program holds the
         * arguments as.
         */
        val argumentsAdapter = ClassId(fqn, Name.identifier("ArgumentsAdapter"))
        val defaultedAdapter = ClassId(fqn, Name.identifier("DefaultedAdapter"))
        val arguments = ClassId(fqn, Name.identifier("Arguments"))

        /**
         * Maps a composite to its transfer.
         */
        object Mapper {

            val classId = ClassId(fqn, Name.identifier("Mapper"))
        }

        /**
         * The mapper of an enum no composite maps, built from its entries.
         */
        object EnumMapper {

            val classId = ClassId(fqn, Name.identifier("EnumMapper"))
        }

        object SealedObjectMapper {

            val classId = ClassId(fqn, Name.identifier("SealedObjectMapper"))
        }

        object SubtypeMapper {

            val classId = ClassId(fqn, Name.identifier("SubtypeMapper"))
        }

        object CompositeAdapter {

            val classId = ClassId(fqn, Name.identifier("CompositeAdapter"))
        }

        object OptionalAdapter {

            val classId = ClassId(fqn, Name.identifier("OptionalAdapter"))
        }

        object ResourceAdapter {

            val classId = ClassId(fqn, Name.identifier("ResourceAdapter"))
        }

        object HandleAdapter {

            val classId = ClassId(fqn, Name.identifier("HandleAdapter"))
        }

        object BuiltinAdapters {

            val classId = ClassId(fqn, Name.identifier("BuiltinAdapters"))
        }

        val listAdapter = ClassId(fqn, Name.identifier("ListAdapter"))
        val setAdapter = ClassId(fqn, Name.identifier("SetAdapter"))
        val arrayAdapter = ClassId(fqn, Name.identifier("ArrayAdapter"))
        val mapAdapter = ClassId(fqn, Name.identifier("MapAdapter"))
        val flowAdapter = ClassId(fqn, Name.identifier("FlowAdapter"))
        val collectorAdapter = ClassId(fqn, Name.identifier("CollectorAdapter"))

        val pairAdapter = ClassId(fqn, Name.identifier("PairAdapter"))
        val tripleAdapter = ClassId(fqn, Name.identifier("TripleAdapter"))

        /**
         * A sealed model is one leaf of its case. Its classes are types programs narrow to.
         */
        object Sealed {

            val twin = ClassId(fqn, Name.identifier("SealedTwin"))
            val caseType = ClassId(fqn, Name.identifier("SealedCaseType"))
            val case = ClassId(fqn, Name.identifier("SealedCase"))
            val adapter = ClassId(fqn, Name.identifier("SealedAdapter"))
            val cases = Name.identifier("cases")
            val caseTypeFunction = Name.identifier("caseType")
        }

        /**
         * What describes a twin: its single walk, and the scope that receives its fields.
         */
        object TwinDescriptor {

            val classId = ClassId(fqn, Name.identifier("TwinDescriptor"))
            val fieldScope = ClassId(fqn, Name.identifier("FieldScope"))
            val fields = Name.identifier("fields")
            val scope = Name.identifier("scope")
            val twin = Name.identifier("twin")
            val model = Name.identifier("model")
            val field = Name.identifier("field")
        }

        object Twin {

            val classId = ClassId(fqn, Name.identifier("Twin"))
            val descriptor = Name.identifier("descriptor")
        }

    }

    ///////////////////////////////////////////////////////////////////////////
    // Reference
    ///////////////////////////////////////////////////////////////////////////

    object Reference {

        val fqn = Remex.fqn.child(Name.identifier("reference"))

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
    }

    ///////////////////////////////////////////////////////////////////////////
    // Stdlib
    ///////////////////////////////////////////////////////////////////////////

    /**
     * The mirror of the Kotlin standard library: its service, its builtin types and its faults.
     */
    object Stdlib {

        val fqn = Remex.fqn.child(Name.identifier("stdlib"))

        /**
         * The only service declaring builtin types.
         */
        val service = ClassId(fqn, Name.identifier("StdlibService"))

        /**
         * The root of every fault.
         */
        val throwable = ClassId(fqn, Name.identifier("Throwable"))
    }

    ///////////////////////////////////////////////////////////////////////////
    // Handle
    ///////////////////////////////////////////////////////////////////////////

    object Handle {

        val fqn = Remex.fqn.child(Name.identifier("handle"))

        /**
         * What clients hold of a resource the server keeps.
         */
        val resourceHandle = ClassId(fqn, Name.identifier("ResourceHandle"))

        /**
         * What server models hold of an object the server owns.
         */
        val serverHandle = ClassId(fqn, Name.identifier("ServerHandle"))
    }

    ///////////////////////////////////////////////////////////////////////////
    // Client
    ///////////////////////////////////////////////////////////////////////////

    object Client {

        val fqn = Remex.fqn.child(Name.identifier("client"))

        object Adapter {

            val fqn = Client.fqn.child(Name.identifier("adapter"))

            val shaped = CallableId(fqn, Name.identifier("shaped"))
            val typed = CallableId(fqn, Name.identifier("typed"))
            val varargOf = CallableId(fqn, Name.identifier("varargOf"))
            val widened = CallableId(fqn, Name.identifier("widened"))
            val widenedElements = CallableId(fqn, Name.identifier("widenedElements"))

            /**
             * The layout of a place, which a value that Kotlin widens takes.
             */
            object Shape {

                val classId = ClassId(fqn, Name.identifier("Shape"))
                val opaque = classId.createNestedClassId(Name.identifier("Opaque"))
                val value = classId.createNestedClassId(Name.identifier("Value"))
                val nullable = classId.createNestedClassId(Name.identifier("Nullable"))
                val elements = classId.createNestedClassId(Name.identifier("Elements"))
                val kind = elements.createNestedClassId(Name.identifier("Kind"))
                val entries = classId.createNestedClassId(Name.identifier("Entries"))
                val parts = classId.createNestedClassId(Name.identifier("Parts"))
                val job = classId.createNestedClassId(Name.identifier("Job"))
                val deferred = classId.createNestedClassId(Name.identifier("Deferred"))
                val mutex = classId.createNestedClassId(Name.identifier("Mutex"))
            }
        }

        /**
         * The factory of the programs of a client, whose adapters tell what a program takes
         * from the client and gives it.
         */
        object ProgramFactory {

            val classId = ClassId(
                fqn.child(Name.identifier("program")),
                Name.identifier("ProgramFactory")
            )

            val creating = CallableId(classId, Name.identifier("creating"))
            val input = Name.identifier("Input")
            val output = Name.identifier("Output")
        }

        object Dsl {

            val fqn = Client.fqn.child(Name.identifier("dsl"))

            val serviceLambda = CallableId(fqn, Name.identifier("ServiceLambda"))

            object Flow {

                val fqn = Dsl.fqn.child(Name.identifier("flow"))

                val exhaustiveWhen = ClassId(fqn, Name.identifier("ExhaustiveWhen"))
                val whenBranch = ClassId(fqn, Name.identifier("WhenBranch"))
                val whenCaseBranch = ClassId(fqn, Name.identifier("WhenCaseBranch"))

                // The scopes of the branches of a When with a subject, below the first one. Those
                // of a subject that may be null take a branch for it.
                val guardedWhenScope = ClassId(fqn, Name.identifier("GuardedWhenScope"))
                val enumWhenScope = ClassId(fqn, Name.identifier("EnumWhenScope"))
                val nullableEnumWhenScope = ClassId(fqn, Name.identifier("NullableEnumWhenScope"))
                val sealedWhenScope = ClassId(fqn, Name.identifier("SealedWhenScope"))

                val nullableSealedWhenScope =
                    ClassId(fqn, Name.identifier("NullableSealedWhenScope"))

                val sealedObjectWhenScope = ClassId(fqn, Name.identifier("SealedObjectWhenScope"))

                val nullableSealedObjectWhenScope =
                    ClassId(fqn, Name.identifier("NullableSealedObjectWhenScope"))

                val referenceWhenScope = ClassId(fqn, Name.identifier("ReferenceWhenScope"))
                val subjectWhenScope = ClassId(fqn, Name.identifier("SubjectWhenScope"))
                val rangeWhenScope = ClassId(fqn, Name.identifier("RangeWhenScope"))
                val nullableWhenScope = ClassId(fqn, Name.identifier("NullableWhenScope"))

                val whenScopes = setOf(
                    guardedWhenScope,
                    enumWhenScope,
                    nullableEnumWhenScope,
                    sealedWhenScope,
                    nullableSealedWhenScope,
                    sealedObjectWhenScope,
                    nullableSealedObjectWhenScope,
                    referenceWhenScope,
                    subjectWhenScope,
                    rangeWhenScope,
                    nullableWhenScope
                )

                val isBranch = Name.identifier("Is")
            }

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
                val deferred = ClassId(fqn, Name.identifier("DeferredReference"))
                val mutex = ClassId(fqn, Name.identifier("MutexReference"))
                val asHandle = CallableId(fqn, Name.identifier("AsHandle"))
            }
        }

        object ClientEnvironmentFactory {

            val classId = ClassId(fqn, Name.identifier("ClientEnvironmentFactory"))
        }

        object BlockScope {

            val classId = ClassId(Dsl.fqn, Name.identifier("BlockScope"))
            val sourceEnter = Name.identifier("SourceEnter")
            val sourceCurrent = Name.identifier("SourceCurrent")
            val sourceLine = Name.identifier("SourceLine")
            val sourceExit = Name.identifier("SourceExit")
        }

        object ExpressionScope {

            val classId = ClassId(Dsl.fqn, Name.identifier("ExpressionScope"))
            val inBlock = Name.identifier("InBlock")
        }

        /**
         * The calls whose argument Kotlin runs lazily, like the right side of `&&`.
         */
        object Lazy {

            val booleanOperations = ClassId(Dsl.Reference.fqn, Name.identifier("BooleanOperations"))

            val optionalOperations =
                ClassId(Dsl.Reference.fqn, Name.identifier("OptionalOperations"))

            val doWhileScope = ClassId(Dsl.Flow.fqn, Name.identifier("DoWhileScope"))
            val conditionalIf = ClassId(Dsl.Flow.fqn, Name.identifier("If"))

            val and = Name.identifier("And")
            val or = Name.identifier("Or")
            val orElse = Name.identifier("OrElse")
            val optional = Name.identifier("Optional")
            val let = Name.identifier("Let")
            val orElseOptional = Name.identifier("OrElseOptional")
            val whileLoop = Name.identifier("While")
            val elseIf = Name.identifier("ElseIf")
            val guard = Name.identifier("If")
        }

        object BlockDsl {

            val classId = ClassId(Dsl.fqn, Name.identifier("BlockDsl"))
        }

        object LoopControl {

            val classId = ClassId(Dsl.Flow.fqn, Name.identifier("LoopControl"))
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
            }

            object ClientStubFactory {

                val classId = ClassId(fqn, Name.identifier("ClientStubFactory"))
                val create = Name.identifier("create")
            }

            object ClientServiceRegistrar {

                val classId = ClassId(fqn, Name.identifier("ClientServiceRegistrar"))
                val register = Name.identifier("register")
            }

            /**
             * Injected into every environment.
             */
            val builtinClientServices = listOf(Stdlib.clientService)

            object ClientEntryRegistrars {

                val classId = ClassId(fqn, Name.identifier("ClientEntryRegistrars"))
                val functions = Name.identifier("functions")
                val faults = Name.identifier("faults")
                val composites = Name.identifier("composites")
                val cases = Name.identifier("cases")
                val models = Name.identifier("models")
            }
        }

        /**
         * The register function of ClientFunctionRegistrar, ClientFaultRegistrar,
         * ClientCompositeRegistrar, ClientCaseRegistrar and ClientModelRegistrar.
         */
        val register = Name.identifier("register")
        val registerAbstract = Name.identifier("registerAbstract")
        val registerGeneric = Name.identifier("registerGeneric")

        object GenericFunction {

            val classId = ClassId(
                fqn.child(Name.identifier("function")),
                Name.identifier("GenericFunction")
            )
            val invocable = Name.identifier("invocable")
        }

        object InheritedFunction {

            val inherited = CallableId(
                fqn.child(Name.identifier("function")),
                Name.identifier("inherited")
            )
        }

        object Fault {

            val fqn = Client.fqn.child(Name.identifier("fault"))

            val reconstructor = ClassId(fqn, Name.identifier("FaultReconstructor"))
            val catchable = ClassId(fqn, Name.identifier("Catchable"))
            val concreteCatchable = ClassId(fqn, Name.identifier("ConcreteCatchable"))
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Server
    ///////////////////////////////////////////////////////////////////////////

    object Server {

        val fqn = Remex.fqn.child(Name.identifier("server"))

        /**
         * What a resource of the server implements when its close suspends.
         */
        val suspendCloseable = ClassId(fqn, Name.identifier("SuspendCloseable"))

        object Adapter {

            val fqn = Server.fqn.child(Name.identifier("adapter"))

            val resourceHandle = CallableId(fqn, Name.identifier("resourceHandle"))
            val resource = CallableId(fqn, Name.identifier("resource"))
            val serverHandle = CallableId(fqn, Name.identifier("serverHandle"))
            val handleValue = CallableId(fqn, Name.identifier("handleValue"))
        }

        object ServerEnvironmentDefinition {

            val classId = ClassId(fqn, Name.identifier("ServerEnvironmentDefinition"))
        }

        object Service {

            val fqn = Server.fqn.child(Name.identifier("service"))

            object ServerServiceDefinition {

                val classId = ClassId(fqn, Name.identifier("ServerServiceDefinition"))
                val register = Name.identifier("register")
            }

            object ServerServiceRegistrar {

                val classId = ClassId(fqn, Name.identifier("ServerServiceRegistrar"))
                val register = Name.identifier("register")
            }

            /**
             * The default of a service parameter of an environment.
             */
            val sharedService = CallableId(fqn, Name.identifier("sharedService"))

            /**
             * The order of a composite or of a model of a comparable type.
             */
            val valueOrder = ClassId(fqn, Name.identifier("ValueOrder"))

            object ServerEntryRegistrars {

                val classId = ClassId(fqn, Name.identifier("ServerEntryRegistrars"))
                val functions = Name.identifier("functions")
                val faults = Name.identifier("faults")
                val composites = Name.identifier("composites")
                val cases = Name.identifier("cases")
                val models = Name.identifier("models")
                val dependencies = Name.identifier("dependencies")
            }
        }

        /**
         * The register function of ServerFunctionRegistrar, ServerFaultRegistrar,
         * ServerCompositeRegistrar, ServerCaseRegistrar, ServerModelRegistrar and
         * ServerDependencyRegistrar.
         */
        val register = Name.identifier("register")
        val registerAbstract = Name.identifier("registerAbstract")
        val registerBlocking = Name.identifier("registerBlocking")

        /**
         * The function of ServerFunctionRegistrar that registers a function as an older client
         * knows it.
         */
        val alias = Name.identifier("alias")

        object Function {

            val fqn = Server.fqn.child(Name.identifier("function"))

            val blockingCall = ClassId(fqn, Name.identifier("BlockingCall"))
            val run = Name.identifier("run")
        }
    }
}