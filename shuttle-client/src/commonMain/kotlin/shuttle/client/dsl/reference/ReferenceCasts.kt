package shuttle.client.dsl.reference

import kotlin.jvm.JvmName
import shuttle.adapter.Mapper
import shuttle.primitive.BooleanPrimitive
import shuttle.primitive.ByteArrayPrimitive
import shuttle.primitive.BytePrimitive
import shuttle.primitive.CharPrimitive
import shuttle.primitive.CompositePrimitive
import shuttle.primitive.DoublePrimitive
import shuttle.primitive.FloatPrimitive
import shuttle.primitive.IntPrimitive
import shuttle.primitive.LongPrimitive
import shuttle.primitive.OptionalPrimitive
import shuttle.primitive.ResourcePrimitive
import shuttle.primitive.ShortPrimitive
import shuttle.primitive.StringPrimitive

// Every client primitive is a reference, created by an importer or an exporter.
// The casts give program code the reference API of an imported or exported field.

///////////////////////////////////////////////////////////////////////////
// Regular
///////////////////////////////////////////////////////////////////////////

public fun BooleanPrimitive.asReference(): BooleanReference = this as BooleanReference

public fun BytePrimitive.asReference(): ByteReference = this as ByteReference

public fun ShortPrimitive.asReference(): ShortReference = this as ShortReference

public fun IntPrimitive.asReference(): IntReference = this as IntReference

public fun LongPrimitive.asReference(): LongReference = this as LongReference

public fun FloatPrimitive.asReference(): FloatReference = this as FloatReference

public fun DoublePrimitive.asReference(): DoubleReference = this as DoubleReference

public fun CharPrimitive.asReference(): CharReference = this as CharReference

public fun StringPrimitive.asReference(): StringReference = this as StringReference

public fun ByteArrayPrimitive.asReference(): ByteArrayReference = this as ByteArrayReference

///////////////////////////////////////////////////////////////////////////
// Optional
///////////////////////////////////////////////////////////////////////////

@Suppress("UNCHECKED_CAST")
@JvmName("optionalBooleanAsReference")
public fun OptionalPrimitive<BooleanPrimitive>.asReference(): OptionalReference<BooleanReference> =
    this as OptionalReference<BooleanReference>

@Suppress("UNCHECKED_CAST")
@JvmName("optionalByteAsReference")
public fun OptionalPrimitive<BytePrimitive>.asReference(): OptionalReference<ByteReference> =
    this as OptionalReference<ByteReference>

@Suppress("UNCHECKED_CAST")
@JvmName("optionalShortAsReference")
public fun OptionalPrimitive<ShortPrimitive>.asReference(): OptionalReference<ShortReference> =
    this as OptionalReference<ShortReference>

@Suppress("UNCHECKED_CAST")
@JvmName("optionalIntAsReference")
public fun OptionalPrimitive<IntPrimitive>.asReference(): OptionalReference<IntReference> =
    this as OptionalReference<IntReference>

@Suppress("UNCHECKED_CAST")
@JvmName("optionalLongAsReference")
public fun OptionalPrimitive<LongPrimitive>.asReference(): OptionalReference<LongReference> =
    this as OptionalReference<LongReference>

@Suppress("UNCHECKED_CAST")
@JvmName("optionalFloatAsReference")
public fun OptionalPrimitive<FloatPrimitive>.asReference(): OptionalReference<FloatReference> =
    this as OptionalReference<FloatReference>

@Suppress("UNCHECKED_CAST")
@JvmName("optionalDoubleAsReference")
public fun OptionalPrimitive<DoublePrimitive>.asReference(): OptionalReference<DoubleReference> =
    this as OptionalReference<DoubleReference>

@Suppress("UNCHECKED_CAST")
@JvmName("optionalCharAsReference")
public fun OptionalPrimitive<CharPrimitive>.asReference(): OptionalReference<CharReference> =
    this as OptionalReference<CharReference>

@Suppress("UNCHECKED_CAST")
@JvmName("optionalStringAsReference")
public fun OptionalPrimitive<StringPrimitive>.asReference(): OptionalReference<StringReference> =
    this as OptionalReference<StringReference>

@Suppress("UNCHECKED_CAST")
@JvmName("optionalByteArrayAsReference")
public fun OptionalPrimitive<ByteArrayPrimitive>.asReference():
    OptionalReference<ByteArrayReference> = this as OptionalReference<ByteArrayReference>

///////////////////////////////////////////////////////////////////////////
// Resource
///////////////////////////////////////////////////////////////////////////

@Suppress("UNCHECKED_CAST")
public fun <T> ResourcePrimitive<T>.asReference(): ResourceReference<T> =
    this as ResourceReference<T>

///////////////////////////////////////////////////////////////////////////
// Composite
///////////////////////////////////////////////////////////////////////////

public fun <T, M : Mapper<T, *>> CompositePrimitive<T, M>.asReference(): CompositeReference<T, M> =
    this as CompositeReference<T, M>

