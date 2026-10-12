package shuttle.client.compiler.reference

import shuttle.client.compiler.block.Operand
import shuttle.client.dsl.reference.PrimitiveReferenceImpl
import shuttle.client.dsl.reference.PrimitiveReferenceInternal
import shuttle.client.dsl.reference.StringReference

internal class StringReferenceImpl(operand: Operand) :
    StringReference(),
    PrimitiveReferenceInternal<String, StringReference> by PrimitiveReferenceImpl(string, operand)