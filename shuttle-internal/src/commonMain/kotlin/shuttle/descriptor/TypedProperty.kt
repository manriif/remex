package shuttle.descriptor

import shuttle.value.ValueType
import kotlin.reflect.KProperty1

public class TypedProperty<Parent, T>(
    public val property: KProperty1<Parent, T>,
    public val type: ValueType<T>
)