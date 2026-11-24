package shuttle.tests.stdlib

import shuttle.client.adapter.adapter
import shuttle.client.stdlib.dsl.And
import shuttle.client.stdlib.dsl.CoerceAtLeast
import shuttle.client.stdlib.dsl.CoerceAtMost
import shuttle.client.stdlib.dsl.CountLeadingZeroBits
import shuttle.client.stdlib.dsl.CountTrailingZeroBits
import shuttle.client.stdlib.dsl.FloorDiv
import shuttle.client.stdlib.dsl.Inv
import shuttle.client.stdlib.dsl.Mod
import shuttle.client.stdlib.dsl.NextBoolean
import shuttle.client.stdlib.dsl.NextBytes
import shuttle.client.stdlib.dsl.Or
import shuttle.client.stdlib.dsl.RotateLeft
import shuttle.client.stdlib.dsl.RotateRight
import shuttle.client.stdlib.dsl.Shl
import shuttle.client.stdlib.dsl.Shr
import shuttle.client.stdlib.dsl.TakeHighestOneBit
import shuttle.client.stdlib.dsl.TakeLowestOneBit
import shuttle.client.stdlib.dsl.ToByte
import shuttle.client.stdlib.dsl.ToDouble
import shuttle.client.stdlib.dsl.ToInt
import shuttle.client.stdlib.dsl.ToLong
import shuttle.client.stdlib.dsl.ToShort
import shuttle.client.stdlib.dsl.ToString
import shuttle.client.stdlib.dsl.ToUByte
import shuttle.client.stdlib.dsl.ToUInt
import shuttle.client.stdlib.dsl.ToULong
import shuttle.client.stdlib.dsl.ToUShort
import shuttle.client.stdlib.dsl.Xor
import shuttle.client.stdlib.dsl.rem
import shuttle.tests.roundTrip
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals

class NumberFunctionsTest {

    @Test
    fun ints() = roundTrip { client ->
        val computed by client.programs.creating(Int.adapter, Results) { x ->
            Results(
                ListOf(
                    x.CountLeadingZeroBits().ToString(), x.CountTrailingZeroBits().ToString(),
                    x.RotateLeft(Literal(3)).ToString(), x.RotateRight(Literal(3)).ToString(),
                    x.TakeHighestOneBit().ToString(), x.TakeLowestOneBit().ToString(),
                    x.FloorDiv(Literal(3)).ToString(), x.Mod(Literal(3)).ToString(),
                    x.CoerceAtLeast(Literal(0)).ToString(), x.CoerceAtMost(Literal(10)).ToString(),
                    x.ToString(Literal(16)), x.ToUByte().ToString(), x.ToUShort().ToString(),
                    x.ToUInt().ToString(), x.ToULong().ToString()
                )
            )
        }

        listOf(0, 1, -7, 40, Int.MIN_VALUE).forEach { x ->
            val expected = listOf(
                x.countLeadingZeroBits(), x.countTrailingZeroBits(),
                x.rotateLeft(3), x.rotateRight(3),
                x.takeHighestOneBit(), x.takeLowestOneBit(),
                x.floorDiv(3), x.mod(3),
                x.coerceAtLeast(0), x.coerceAtMost(10),
                x.toString(16), x.toUByte(), x.toUShort(),
                x.toUInt(), x.toULong()
            )

            assertEquals(expected.map(Any::toString), computed(x).values, "for $x")
        }
    }

    @Test
    fun longs() = roundTrip { client ->
        val computed by client.programs.creating(Long.adapter, Results) { x ->
            Results(
                ListOf(
                    x.CountLeadingZeroBits().ToString(), x.CountTrailingZeroBits().ToString(),
                    x.RotateLeft(Literal(3)).ToString(), x.RotateRight(Literal(3)).ToString(),
                    x.TakeHighestOneBit().ToString(), x.TakeLowestOneBit().ToString(),
                    x.FloorDiv(Literal(3L)).ToString(), x.Mod(Literal(3L)).ToString(),
                    x.CoerceAtLeast(Literal(0L)).ToString(),
                    x.CoerceAtMost(Literal(10L)).ToString(),
                    x.ToString(Literal(16)), x.ToUByte().ToString(), x.ToUShort().ToString(),
                    x.ToUInt().ToString(), x.ToULong().ToString()
                )
            )
        }

        listOf(0L, 1L, -7L, 40L, Long.MIN_VALUE).forEach { x ->
            val expected = listOf(
                x.countLeadingZeroBits(), x.countTrailingZeroBits(),
                x.rotateLeft(3), x.rotateRight(3),
                x.takeHighestOneBit(), x.takeLowestOneBit(),
                x.floorDiv(3L), x.mod(3L),
                x.coerceAtLeast(0L), x.coerceAtMost(10L),
                x.toString(16), x.toUByte(), x.toUShort(),
                x.toUInt(), x.toULong()
            )

            assertEquals(expected.map(Any::toString), computed(x).values, "for $x")
        }
    }

    @Test
    fun unsigned() = roundTrip { client ->
        val computed by client.programs.creating(Int.adapter, Results) { x ->
            val byte = x.ToUByte()
            val byteMask = Literal(0x0F).ToUByte()
            val short = x.ToUShort()
            val shortMask = Literal(0x0F0F).ToUShort()

            Results(
                ListOf(
                    byte.Inv().ToString(), (byte And byteMask).ToString(),
                    (byte Or byteMask).ToString(), (byte Xor byteMask).ToString(),
                    (byte % byteMask).ToString(), byte.ToByte().ToString(),
                    byte.ToShort().ToString(), byte.ToInt().ToString(),
                    byte.ToLong().ToString(), byte.ToDouble().ToString(),
                    short.Inv().ToString(), (short And shortMask).ToString(),
                    (short Or shortMask).ToString(), (short Xor shortMask).ToString(),
                    (short % shortMask).ToString(), short.ToByte().ToString(),
                    short.ToShort().ToString(), short.ToInt().ToString(),
                    short.ToLong().ToString(), short.ToDouble().ToString(),
                    x.ToUInt().Inv().ToString(), (x.ToUInt() Shl Literal(2)).ToString(),
                    (x.ToUInt() Shr Literal(2)).ToString(), x.ToUInt().ToInt().ToString(),
                    x.ToULong().Inv().ToString(), (x.ToULong() Shl Literal(2)).ToString()
                )
            )
        }

        listOf(0, 1, 200, -7, 70_000).forEach { x ->
            val byte = x.toUByte()
            val byteMask = 0x0F.toUByte()
            val short = x.toUShort()
            val shortMask = 0x0F0F.toUShort()

            val expected = listOf(
                byte.inv(), byte and byteMask,
                byte or byteMask, byte xor byteMask,
                byte % byteMask, byte.toByte(),
                byte.toShort(), byte.toInt(),
                byte.toLong(), byte.toDouble(),
                short.inv(), short and shortMask,
                short or shortMask, short xor shortMask,
                short % shortMask, short.toByte(),
                short.toShort(), short.toInt(),
                short.toLong(), short.toDouble(),
                x.toUInt().inv(), x.toUInt() shl 2,
                x.toUInt() shr 2, x.toUInt().toInt(),
                x.toULong().inv(), x.toULong() shl 2
            )

            assertEquals(expected.map(Any::toString), computed(x).values, "for $x")
        }
    }

    // The random values a program draws, which only their shape tells apart from Kotlin's.
    @Test
    fun random() = roundTrip { client ->
        val computed by client.programs.creating(Int.adapter, Results) { size ->
            val flip by Random.NextBoolean()

            Results(
                ListOf(
                    Random.NextBytes(size).Size.ToString(),
                    (flip Or flip.Not()).ToString()
                )
            )
        }

        assertEquals(listOf("7", "true"), computed(7).values)
    }
}
