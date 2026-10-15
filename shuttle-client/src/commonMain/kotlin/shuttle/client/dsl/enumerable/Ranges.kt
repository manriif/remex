package shuttle.client.dsl.enumerable

import shuttle.client.dsl.reference.IntReference
import shuttle.client.dsl.reference.CharReference
import shuttle.client.dsl.reference.DoubleReference
import shuttle.client.dsl.reference.FloatReference
import shuttle.client.dsl.reference.LongReference

public abstract class CharReferenceRange internal constructor():
    Range<CharReference>,
    ProgressionInternal<CharReference, IntReference>

public abstract class IntReferenceRange internal constructor() :
    Range<IntReference>,
    ProgressionInternal<IntReference, IntReference>

public abstract class LongReferenceRange internal constructor() :
    Range<LongReference>,
    ProgressionInternal<LongReference, LongReference>

public abstract class FloatReferenceRange internal constructor() :
    Range<FloatReference>

public abstract class DoubleReferenceRange internal constructor() :
    Range<DoubleReference>