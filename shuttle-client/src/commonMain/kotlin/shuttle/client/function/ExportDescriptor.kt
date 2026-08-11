package shuttle.client.function

import kotlin.reflect.KMutableProperty1

public fun interface ExportDescriptor<Exports> {

    public fun Scope<Exports>.describe()

    public interface Scope<T> {

        public fun export(property: KMutableProperty1<T, Boolean>)

        public fun export(property: KMutableProperty1<T, Byte>)

        public fun export(property: KMutableProperty1<T, Short>)

        public fun export(property: KMutableProperty1<T, Int>)

        public fun export(property: KMutableProperty1<T, Long>)

        public fun export(property: KMutableProperty1<T, Float>)

        public fun export(property: KMutableProperty1<T, Double>)

        public fun export(property: KMutableProperty1<T, ByteArray>)

        public fun export(property: KMutableProperty1<T, String>)

        public fun export(property: KMutableProperty1<T, String?>)
    }
}