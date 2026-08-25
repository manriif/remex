package shuttle.client.program.variable

import shuttle.Value
import shuttle.client.external.ExportResolver
import shuttle.client.external.ImportResolver
import shuttle.client.helpers.NamedInstance
import shuttle.client.program.ProgramScope
import shuttle.client.program.compile.Frame
import shuttle.client.program.compile.VariableInstructionResolver
import shuttle.codec.Decoder
import shuttle.codec.Encoder
import shuttle.instruction.DataType
import kotlin.properties.ReadOnlyProperty
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KMutableProperty1
import kotlin.reflect.KProperty
import kotlin.reflect.KProperty1

/**
 * Base for all [Variable] implementations.
 */
internal sealed class VariableImpl<T>(val name: String) : Variable<T> {

    var isAccessed = false
}

/**
 * Returns this [Variable] implementation.
 */
internal inline val <T> Variable<T>.impl: VariableImpl<T>
    get() = when (this) {
        is VariableImpl -> this
    }

/**
 * Base for all variable properties.
 */
internal abstract class VariableProperty<T, V : VariableImpl<T>>(
    protected val frame: Frame,
    holder: NamedInstance.Holder<VariableRegistry.Registration<V>>
) : ReadOnlyProperty<ProgramScope<*, *>, Variable<T>> {

    protected val instance = NamedInstance(holder)

    protected fun read(property: KProperty<*>): V = instance.getOrCreate(property).variable
}

/**
 * Base for all writable variable properties.
 */
internal abstract class WritableVariableProperty<T, V : VariableImpl<T>>(
    frame: Frame,
    holder: NamedInstance.Holder<VariableRegistry.Registration<V>>
) : ReadWriteProperty<ProgramScope<*, *>, Variable<T>>,
    VariableProperty<T, V>(frame, holder) {

    protected fun write(
        property: KProperty<*>,
        value: Variable<T>
    ): V {
        val variable = instance.getOrCreate(property).variable
        val value = value.impl

        frame.add(VariableInstructionResolver.Load(value))
        frame.add(VariableInstructionResolver.Store(variable))

        value.isAccessed = true
        return variable
    }
}

///////////////////////////////////////////////////////////////////////////
// Local
///////////////////////////////////////////////////////////////////////////

/**
 * Local variable.
 */
internal class LocalVariable<T>(
    name: String,
    val initialValue: Value<T>
) : Variable<T>,
    VariableImpl<T>(name) {

    var isConstant = true
        private set

    /**
     * Property for [LocalVariable].
     */
    internal class Property<T>(
        frame: Frame,
        registry: VariableRegistry<*, *>,
        initialValue: Value<T>,
    ) : WritableVariableProperty<T, LocalVariable<T>>(frame, { name ->
        registry.add { LocalVariable(name, initialValue) }
    }) {

        override fun getValue(
            thisRef: ProgramScope<*, *>,
            property: KProperty<*>
        ): Variable<T> = read(property)

        override fun setValue(
            thisRef: ProgramScope<*, *>,
            property: KProperty<*>,
            value: Variable<T>
        ) = write(property, value).run {
            isConstant = false
        }
    }
}

///////////////////////////////////////////////////////////////////////////
// External
///////////////////////////////////////////////////////////////////////////

/**
 * Base for external variables
 */
internal sealed class ExternalVariable<T>(
    name: String,
    val dataType: DataType,
) : VariableImpl<T>(name)

/**
 * Import variable.
 */
internal class ImportVariable<Imports, T>(
    name: String,
    dataType: DataType,
    private val property: KProperty1<Imports, T>,
    private val encoder: Encoder<T>,
) : ExternalVariable<T>(name, dataType) {

    var isImported = false
        private set

    fun resolver() = ImportResolver(property, encoder)

    /**
     * Property for [ImportVariable].
     */
    internal class Property<Imports, T>(
        frame: Frame,
        registry: VariableRegistry<Imports, *>,
        dataType: DataType,
        property: KProperty1<Imports, T>,
        encoder: Encoder<T>,
    ) : VariableProperty<T, ImportVariable<Imports, T>>(frame, { name ->
        registry.add { ImportVariable(name, dataType, property, encoder) }
    }) {

        override fun getValue(
            thisRef: ProgramScope<*, *>,
            property: KProperty<*>
        ): Variable<T> = read(property).apply {
            if (!isImported) {
                frame.add(VariableInstructionResolver.Import(this))
                isImported = true
            }
        }
    }
}

/**
 * Export variable.
 */
internal class ExportVariable<Exports, T>(
    name: String,
    dataType: DataType,
    private val property: KMutableProperty1<Exports, T>,
    private val decoder: Decoder<T>,
) : ExternalVariable<T>(name, dataType) {

    fun resolver() = ExportResolver(property, decoder)

    /**
     * Property for [ExportVariable].
     */
    internal class Property<Exports, T>(
        frame: Frame,
        registry: VariableRegistry<*, Exports>,
        dataType: DataType,
        property: KMutableProperty1<Exports, T>,
        decoder: Decoder<T>,
    ) : WritableVariableProperty<T, ExportVariable<Exports, T>>(frame, { name ->
        registry.add { ExportVariable(name, dataType, property, decoder) }
    }) {

        override fun getValue(
            thisRef: ProgramScope<*, *>,
            property: KProperty<*>
        ): Variable<T> = read(property)

        override fun setValue(
            thisRef: ProgramScope<*, *>,
            property: KProperty<*>,
            value: Variable<T>
        ) = write(property, value).run {
            frame.add(VariableInstructionResolver.Export(this))
        }
    }
}