package shuttle.client.dsl.range

import shuttle.annotation.ShuttleGeneratedApi
import shuttle.reference.CharReference
import shuttle.reference.DoubleReference
import shuttle.reference.FloatReference
import shuttle.reference.IntReference
import shuttle.reference.LongReference

@SubclassOptInRequired(ShuttleGeneratedApi::class)
public interface CharReferenceRange :
    Range<CharReference>,
    Progression<CharReference, IntReference>

@SubclassOptInRequired(ShuttleGeneratedApi::class)
public interface IntReferenceRange :
    Range<IntReference>,
    Progression<IntReference, IntReference>

@SubclassOptInRequired(ShuttleGeneratedApi::class)
public interface LongReferenceRange :
    Range<LongReference>,
    Progression<LongReference, LongReference>

@SubclassOptInRequired(ShuttleGeneratedApi::class)
public interface FloatReferenceRange : Range<FloatReference>

@SubclassOptInRequired(ShuttleGeneratedApi::class)
public interface DoubleReferenceRange : Range<DoubleReference>
