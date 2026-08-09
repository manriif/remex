package shuttle.client.reference

import kotlin.reflect.KMutableProperty1

/**
 * Map [Output] to [Ref].
 */
public fun interface OutputReferenceMapper<Output : Any, Ref : Any> {

    /**
     * Returns a [Ref] wrapping [Output].
     */
    public fun Scope<Output>.create(): Ref

    /**
     * Scope for [OutputReferenceMapper] transformation.
     */
    public interface Scope<O> {

        /**
         * Creates a [Reference] wrapping [property].
         */
        public fun reference(property: KMutableProperty1<O, Boolean>): Reference.Output<O, Boolean>

        /**
         * Creates a [Reference] wrapping [property].
         */
        public fun reference(property: KMutableProperty1<O, Byte>): Reference.Output<O, Byte>

        /**
         * Creates a [Reference] wrapping [property].
         */
        public fun reference(property: KMutableProperty1<O, Short>): Reference.Output<O, Short>

        /**
         * Creates a [Reference] wrapping [property].
         */
        public fun reference(property: KMutableProperty1<O, Int>): Reference.Output<O, Int>

        /**
         * Creates a [Reference] wrapping [property].
         */
        public fun reference(property: KMutableProperty1<O, Long>): Reference.Output<O, Long>

        /**
         * Creates a [Reference] wrapping [property].
         */
        public fun reference(property: KMutableProperty1<O, Float>): Reference.Output<O, Float>

        /**
         * Creates a [Reference] wrapping [property].
         */
        public fun reference(property: KMutableProperty1<O, Double>): Reference.Output<O, Double>

        /**
         * Creates a [Reference] wrapping [property].
         */
        public fun reference(property: KMutableProperty1<O, ByteArray>): Reference.Output<O, ByteArray>

        /**
         * Creates a [Reference] wrapping [property].
         */
        public fun reference(property: KMutableProperty1<O, String>): Reference.Output<O, String>

        /**
         * Creates a [Reference] wrapping [property].
         */
        public fun reference(property: KMutableProperty1<O, String?>): Reference.Output<O, String?>

        /**
         * Creates a [Reference] wrapping [property].
         */
        public fun <T : Any> reference(property: KMutableProperty1<O, T>): Reference.Raw<O, T>
    }
}