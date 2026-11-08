package shuttle.client.dsl.enumerable

import shuttle.reference.IntReference
import shuttle.reference.LongReference
import shuttle.reference.FloatReference
import shuttle.reference.DoubleReference
import shuttle.reference.CharReference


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