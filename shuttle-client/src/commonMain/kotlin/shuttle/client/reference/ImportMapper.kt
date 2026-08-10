package shuttle.client.reference

import kotlin.reflect.KProperty1

/**
 * Map [Import] into [Input].
 */
public fun interface ImportMapper<Import, Input, Scope: ImportMapper.Scope<Import>> {

    /**
     * Returns a [Input] wrapping [Import].
     */
    public fun Scope.create(): Input

    /**
     * Scope for [ImportMapper] transformation.
     */
    public interface Scope<I> {

        /**
         * Creates a [Reference] wrapping [property].
         */
        public fun reference(property: KProperty1<I, Boolean>): Reference.Import<I, Boolean>

        /**
         * Creates a [Reference] wrapping [property].
         */
        public fun reference(property: KProperty1<I, Byte>): Reference.Import<I, Byte>

        /**
         * Creates a [Reference] wrapping [property].
         */
        public fun reference(property: KProperty1<I, Short>): Reference.Import<I, Short>

        /**
         * Creates a [Reference] wrapping [property].
         */
        public fun reference(property: KProperty1<I, Int>): Reference.Import<I, Int>

        /**
         * Creates a [Reference] wrapping [property].
         */
        public fun reference(property: KProperty1<I, Long>): Reference.Import<I, Long>

        /**
         * Creates a [Reference] wrapping [property].
         */
        public fun reference(property: KProperty1<I, Float>): Reference.Import<I, Float>

        /**
         * Creates a [Reference] wrapping [property].
         */
        public fun reference(property: KProperty1<I, Double>): Reference.Import<I, Double>

        /**
         * Creates a [Reference] wrapping [property].
         */
        public fun reference(property: KProperty1<I, ByteArray>): Reference.Import<I, ByteArray>

        /**
         * Creates a [Reference] wrapping [property].
         */
        public fun reference(property: KProperty1<I, String>): Reference.Import<I, String>

        /**
         * Creates a [Reference] wrapping [property].
         */
        public fun reference(property: KProperty1<I, String?>): Reference.Import<I, String?>

        /**
         * Extends base [Scope].
         */
        public interface Extended<T>: Scope<T> {

            /**
             * Creates a [Reference] wrapping [property].
             */
            public fun <U> reference(property: KProperty1<T, U>): Reference.FunctionImport<T, U>
        }
    }
}