package shuttle.client.reference

import kotlin.reflect.KProperty1

/**
 * Map [Input] into [Ref].
 */
public fun interface InputReferenceMapper<Input : Any, Ref : Any> {

    /**
     * Returns a [Ref] wrapping [Input].
     */
    public fun Scope<Input>.create(): Ref

    /**
     * Scope for [InputReferenceMapper] transformation.
     */
    public interface Scope<I> {

        /**
         * Creates a [Reference] wrapping [property].
         */
        public fun reference(property: KProperty1<I, Boolean>): Reference.Input<I, Boolean>

        /**
         * Creates a [Reference] wrapping [property].
         */
        public fun reference(property: KProperty1<I, Byte>): Reference.Input<I, Byte>

        /**
         * Creates a [Reference] wrapping [property].
         */
        public fun reference(property: KProperty1<I, Short>): Reference.Input<I, Short>

        /**
         * Creates a [Reference] wrapping [property].
         */
        public fun reference(property: KProperty1<I, Int>): Reference.Input<I, Int>

        /**
         * Creates a [Reference] wrapping [property].
         */
        public fun reference(property: KProperty1<I, Long>): Reference.Input<I, Long>

        /**
         * Creates a [Reference] wrapping [property].
         */
        public fun reference(property: KProperty1<I, Float>): Reference.Input<I, Float>

        /**
         * Creates a [Reference] wrapping [property].
         */
        public fun reference(property: KProperty1<I, Double>): Reference.Input<I, Double>

        /**
         * Creates a [Reference] wrapping [property].
         */
        public fun reference(property: KProperty1<I, ByteArray>): Reference.Input<I, ByteArray>

        /**
         * Creates a [Reference] wrapping [property].
         */
        public fun reference(property: KProperty1<I, String>): Reference.Input<I, String>

        /**
         * Creates a [Reference] wrapping [property].
         */
        public fun reference(property: KProperty1<I, String?>): Reference.Input<I, String?>

        /**
         * Creates a [Reference] wrapping [property].
         */
        public fun <T : Any> reference(property: KProperty1<I, T>): Reference<T>
    }
}