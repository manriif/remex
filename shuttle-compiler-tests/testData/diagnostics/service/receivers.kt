// RUN_PIPELINE_TILL: FRONTEND

package test

import shuttle.annotation.Service

object Dice

// Extensions are called on their receiver, nullable or not, or on an object. Properties are
// read on their receiver.
@Service(id = "test.ReceiverService")
interface ReceiverService {

    fun Int.twice(): Int

    fun Int.clamp(limit: Int): Int

    fun Int?.clampOrNull(limit: Int): Int

    fun Dice.roll(): Int

    fun Dice.rollUpTo(limit: Int): Int

    val Int.half: Int

    val Dice.faces: Int
}
