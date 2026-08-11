package shuttle.client.reference

import kotlin.reflect.KMutableProperty1

/**
 * Map [Exports] to [Outputs].
 */
public fun interface ExportMapper<Exports, Outputs, Scope : ExportMapper.Scope<Exports>> {

    /**
     * Returns an [Outputs] wrapping [Exports].
     */
    public fun Scope.create(): Outputs

    /**
     * Scope for [ExportMapper] transformation.
     */
    public interface Scope<T> {

        /**
         * Creates a [Reference] wrapping [property].
         */
        public fun reference(property: KMutableProperty1<T, Boolean>): Reference.Export<T, Boolean>

        /**
         * Creates a [Reference] wrapping [property].
         */
        public fun reference(property: KMutableProperty1<T, Byte>): Reference.Export<T, Byte>

        /**
         * Creates a [Reference] wrapping [property].
         */
        public fun reference(property: KMutableProperty1<T, Short>): Reference.Export<T, Short>

        /**
         * Creates a [Reference] wrapping [property].
         */
        public fun reference(property: KMutableProperty1<T, Int>): Reference.Export<T, Int>

        /**
         * Creates a [Reference] wrapping [property].
         */
        public fun reference(property: KMutableProperty1<T, Long>): Reference.Export<T, Long>

        /**
         * Creates a [Reference] wrapping [property].
         */
        public fun reference(property: KMutableProperty1<T, Float>): Reference.Export<T, Float>

        /**
         * Creates a [Reference] wrapping [property].
         */
        public fun reference(property: KMutableProperty1<T, Double>): Reference.Export<T, Double>

        /**
         * Creates a [Reference] wrapping [property].
         */
        public fun reference(property: KMutableProperty1<T, ByteArray>): Reference.Export<T, ByteArray>

        /**
         * Creates a [Reference] wrapping [property].
         */
        public fun reference(property: KMutableProperty1<T, String>): Reference.Export<T, String>

        /**
         * Creates a [Reference] wrapping [property].
         */
        public fun reference(property: KMutableProperty1<T, String?>): Reference.Export<T, String?>

        /**
         * Extends base [Scope].
         */
        public interface Extended<T> : Scope<T> {

            /**
             * Creates a [Reference] wrapping [property].
             */
            public fun <U> reference(property: KMutableProperty1<T, U>): Reference.FunctionExport<T, U>
        }
    }
}