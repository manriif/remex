package remex.client.dsl.range

import remex.annotation.RemexGeneratedApi
import remex.reference.CharReference
import remex.reference.DoubleReference
import remex.reference.FloatReference
import remex.reference.IntReference
import remex.reference.LongReference

/**
 * A range of characters, as in `Literal('a')..Literal('z')`, which a `For` also runs through.
 */
@SubclassOptInRequired(RemexGeneratedApi::class)
public interface CharReferenceRange :
    Range<CharReference>,
    Progression<CharReference, IntReference>

/**
 * A range of `Int` values, as in `Literal(1)..count`, which a `For` also runs through.
 */
@SubclassOptInRequired(RemexGeneratedApi::class)
public interface IntReferenceRange :
    Range<IntReference>,
    Progression<IntReference, IntReference>

/**
 * A range of `Long` values, which a `For` also runs through.
 */
@SubclassOptInRequired(RemexGeneratedApi::class)
public interface LongReferenceRange :
    Range<LongReference>,
    Progression<LongReference, LongReference>

/**
 * A range of `Float` values, which tells whether it holds a value. Like in Kotlin, a `For` cannot
 * run through it.
 */
@SubclassOptInRequired(RemexGeneratedApi::class)
public interface FloatReferenceRange : Range<FloatReference>

/**
 * A range of `Double` values, which tells whether it holds a value. Like in Kotlin, a `For` cannot
 * run through it.
 */
@SubclassOptInRequired(RemexGeneratedApi::class)
public interface DoubleReferenceRange : Range<DoubleReference>
