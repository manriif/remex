package remex.client.compiler.reference.operand

import remex.client.stream.InputCallback
import remex.adapter.ClientCallbackAdapter
import remex.client.field.SealedEncoder
import remex.adapter.SealedType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import remex.adapter.ExportAdapter
import remex.adapter.ImportAdapter
import remex.client.compiler.block.InstructionOperand.Companion.toOperand
import remex.client.compiler.block.Operand
import remex.client.compiler.variable.PullOperand
import remex.client.compiler.variable.VariableRegistry
import remex.client.field.FieldEncoder
import remex.client.field.FieldGetter
import remex.client.field.ImportField
import remex.client.field.CollectionEncoder
import remex.client.field.GenericEncoder
import remex.client.field.MapEncoder
import remex.client.field.ResourceEncoder
import remex.client.field.resourceType
import remex.client.field.ValueEncoder
import remex.client.stream.Stream
import remex.client.stream.StreamCollector
import remex.client.toShortChecking
import remex.internal.instruction.ImportCallbackLambdaInstruction
import remex.internal.instruction.ImportCollectorStreamInstruction
import remex.internal.instruction.ImportStreamInstruction
import remex.internal.value.ValueType
import remex.resource.ResourceHandle

internal class RootImportSource<Root>(
    private val registry: VariableRegistry,
    private val imports: MutableList<ImportField<Root>>,
    private val streams: MutableList<Stream<Root, *>>,
    private val collectors: MutableList<StreamCollector<Root, *>>,
    private val callbacks: MutableList<InputCallback<Root, *>>
) : ImportSource<Root> {

    override fun <T> field(
        path: String,
        valueType: ValueType<T>,
        getter: FieldGetter<Root, T>
    ): Operand {
        val variable = registry.createLocal(path, valueType)
        imports.add(ImportField(variable, ValueEncoder(getter, valueType)))
        return PullOperand(variable)
    }

    override fun resource(
        path: String,
        getter: FieldGetter<Root, ResourceHandle<*>?>,
        nullable: Boolean
    ): Operand {
        val variable = registry.createLocal(path, resourceType(nullable))
        imports.add(ImportField(variable, ResourceEncoder(getter, nullable)))
        return PullOperand(variable)
    }

    override fun handle(path: String): Operand = error(HANDLE_FROM_CLIENT)

    override fun <T> stream(
        getter: FieldGetter<Root, Flow<T>>,
        adapter: Any,
        convertElement: (ImportSource<T>) -> Unit
    ): Operand {
        val identifier = streams.size.toShortChecking {
            "Reached the maximum number of streams"
        }

        streams.add(createStream(getter, adapter, convertElement))
        return ImportStreamInstruction(identifier).toOperand()
    }

    override fun <T> list(
        path: String,
        kind: ValueType.Elements,
        getter: FieldGetter<Root, List<T>?>,
        nullable: Boolean,
        adapter: Any,
        convertElement: (ImportSource<T>) -> Unit
    ): Operand {
        val encoder = CollectionEncoder(getter, kind, adapter, nullable) {
            leafEncoders(convertElement)
        }

        return imported(path, if (nullable) ValueType.nullable(kind) else kind, encoder)
    }

    override fun <K, V> map(
        path: String,
        getter: FieldGetter<Root, Map<K, V>?>,
        nullable: Boolean,
        keyAdapter: Any,
        valueAdapter: Any,
        convertKey: (ImportSource<K>) -> Unit,
        convertValue: (ImportSource<V>) -> Unit
    ): Operand {
        val type = if (nullable) ValueType.nullable(ValueType.OfMap) else ValueType.OfMap

        val encoder = MapEncoder(
            getter = getter,
            nullable = nullable,
            keyAdapter = keyAdapter,
            valueAdapter = valueAdapter,
            keys = { leafEncoders(convertKey) },
            values = { leafEncoders(convertValue) }
        )

        return imported(path, type, encoder)
    }

    private fun imported(path: String, type: ValueType<*>, encoder: FieldEncoder<Root>): Operand {
        val variable = registry.createLocal(path, type)
        imports.add(ImportField(variable, encoder))
        return PullOperand(variable)
    }

    override fun <T> collector(
        getter: FieldGetter<Root, FlowCollector<T>?>,
        adapter: ExportAdapter<*, T>
    ): Operand {
        val identifier = collectors.size.toShortChecking {
            "Reached the maximum number of flow collectors"
        }

        collectors.add(StreamCollector(getter, adapter))
        return ImportCollectorStreamInstruction(identifier).toOperand()
    }

    override fun <F : Function<*>> callback(
        getter: FieldGetter<Root, F>,
        adapter: ClientCallbackAdapter<F>
    ): Operand {
        val identifier = callbacks.size.toShortChecking {
            "Reached the maximum number of callbacks"
        }

        callbacks.add(InputCallback(getter, adapter))
        return ImportCallbackLambdaInstruction(identifier).toOperand()
    }

    override fun <T> sealed(
        path: String,
        getter: FieldGetter<Root, T?>,
        type: SealedType<*>,
        nullable: Boolean
    ): Operand {
        val valueType = if (nullable) ValueType.nullable(ValueType.OfSealed) else ValueType.OfSealed
        return imported(path, valueType, SealedEncoder(getter, type, nullable))
    }

    override fun <T> generic(
        path: String,
        getter: FieldGetter<Root, T>,
        adapter: ImportAdapter<*, *>,
        nullable: Boolean
    ): Operand {
        val valueType = if (nullable) ValueType.nullable(ValueType.OfSealed) else ValueType.OfSealed
        return imported(path, valueType, GenericEncoder(getter, adapter, nullable))
    }
}
