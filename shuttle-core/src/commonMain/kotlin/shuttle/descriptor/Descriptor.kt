package shuttle.descriptor

import kotlin.reflect.KProperty1

public fun interface Descriptor<T> {

    public fun Scope<T>.describe()

    ///////////////////////////////////////////////////////////////////////////
    // Scope
    ///////////////////////////////////////////////////////////////////////////

    public interface Scope<I> {

        public fun declare(property: KProperty1<I, Boolean>)

        public fun declare(property: KProperty1<I, Byte>)

        public fun declare(property: KProperty1<I, Short>)

        public fun declare(property: KProperty1<I, Int>)

        public fun declare(property: KProperty1<I, Long>)

        public fun declare(property: KProperty1<I, Float>)

        public fun declare(property: KProperty1<I, Double>)

        public fun declare(property: KProperty1<I, Char>)

        public fun declare(property: KProperty1<I, String>)

        public fun declare(property: KProperty1<I, String?>)

        public fun declare(property: KProperty1<I, ByteArray>)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    public companion object {

        public val Unit: Descriptor<Unit> = {}
    }
}