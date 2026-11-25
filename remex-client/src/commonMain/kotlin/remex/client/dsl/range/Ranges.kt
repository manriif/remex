package remex.client.dsl.range

import remex.annotation.RemexGeneratedApi
import remex.reference.CharReference
import remex.reference.DoubleReference
import remex.reference.FloatReference
import remex.reference.IntReference
import remex.reference.LongReference

@SubclassOptInRequired(RemexGeneratedApi::class)
public interface CharReferenceRange :
    Range<CharReference>,
    Progression<CharReference, IntReference>

@SubclassOptInRequired(RemexGeneratedApi::class)
public interface IntReferenceRange :
    Range<IntReference>,
    Progression<IntReference, IntReference>

@SubclassOptInRequired(RemexGeneratedApi::class)
public interface LongReferenceRange :
    Range<LongReference>,
    Progression<LongReference, LongReference>

@SubclassOptInRequired(RemexGeneratedApi::class)
public interface FloatReferenceRange : Range<FloatReference>

@SubclassOptInRequired(RemexGeneratedApi::class)
public interface DoubleReferenceRange : Range<DoubleReference>
