package shuttle.client.compiler.reference

import kotlin.reflect.KProperty1

public interface ReferenceDescriptor<T> {

    public fun Scope<T>.describe()

    public interface Scope<T> {

        public fun property(property: KProperty1<T, Reference.Primitive<*, *>>)
    }
}