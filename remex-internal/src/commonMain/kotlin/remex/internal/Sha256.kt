/**
 * Copyright (C) 2026 Maanrifa Bacar Ali
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
package remex.internal

/**
 * SHA-256, which common Kotlin lacks, for the hashes of programs.
 */
public class Sha256 {

    private val state = InitialState.map { it.toInt() }.toIntArray()
    private val block = ByteArray(BLOCK_SIZE)
    private val words = IntArray(ROUNDS)
    private var filled = 0

    /**
     * How many bytes were given so far.
     */
    public var length: Long = 0L
        private set

    /**
     * Gives one more byte to hash.
     */
    public fun update(byte: Byte) {
        block[filled++] = byte
        length++

        if (filled == BLOCK_SIZE) {
            compress()
            filled = 0
        }
    }

    /**
     * Gives more bytes to hash.
     */
    public fun update(bytes: ByteArray) {
        bytes.forEach(::update)
    }

    /**
     * Returns the hash of what was given. The hasher is spent afterwards.
     */
    public fun digest(): ByteArray {
        val bits = length * Byte.SIZE_BITS

        update(PADDING_START)

        while (filled != BLOCK_SIZE - Long.SIZE_BYTES) {
            update(0)
        }

        for (shift in Long.SIZE_BITS - Byte.SIZE_BITS downTo 0 step Byte.SIZE_BITS) {
            update((bits ushr shift).toByte())
        }

        return ByteArray(HASH_SIZE) { index ->
            (state[index / Int.SIZE_BYTES] ushr (24 - 8 * (index % Int.SIZE_BYTES))).toByte()
        }
    }

    private fun compress() {
        for (index in 0 until 16) {
            val offset = index * Int.SIZE_BYTES

            words[index] = (block[offset].toInt() and 0xff shl 24) or
                    (block[offset + 1].toInt() and 0xff shl 16) or
                    (block[offset + 2].toInt() and 0xff shl 8) or
                    (block[offset + 3].toInt() and 0xff)
        }

        for (index in 16 until ROUNDS) {
            val early = words[index - 15]
            val late = words[index - 2]
            val sigma0 = early.rotateRight(7) xor early.rotateRight(18) xor (early ushr 3)
            val sigma1 = late.rotateRight(17) xor late.rotateRight(19) xor (late ushr 10)

            words[index] = words[index - 16] + sigma0 + words[index - 7] + sigma1
        }

        var a = state[0]
        var b = state[1]
        var c = state[2]
        var d = state[3]
        var e = state[4]
        var f = state[5]
        var g = state[6]
        var h = state[7]

        for (index in 0 until ROUNDS) {
            val sum1 = e.rotateRight(6) xor e.rotateRight(11) xor e.rotateRight(25)
            val choice = (e and f) xor (e.inv() and g)
            val first = h + sum1 + choice + RoundConstants[index].toInt() + words[index]
            val sum0 = a.rotateRight(2) xor a.rotateRight(13) xor a.rotateRight(22)
            val majority = (a and b) xor (a and c) xor (b and c)
            val second = sum0 + majority

            h = g
            g = f
            f = e
            e = d + first
            d = c
            c = b
            b = a
            a = first + second
        }

        state[0] += a
        state[1] += b
        state[2] += c
        state[3] += d
        state[4] += e
        state[5] += f
        state[6] += g
        state[7] += h
    }
}

private const val BLOCK_SIZE = 64
private const val HASH_SIZE = 32
private const val ROUNDS = 64
private const val PADDING_START: Byte = -0x80

private val InitialState = longArrayOf(
    0x6a09e667, 0xbb67ae85, 0x3c6ef372, 0xa54ff53a, 0x510e527f, 0x9b05688c, 0x1f83d9ab, 0x5be0cd19
)

private val RoundConstants = longArrayOf(
    0x428a2f98, 0x71374491, 0xb5c0fbcf, 0xe9b5dba5, 0x3956c25b, 0x59f111f1, 0x923f82a4, 0xab1c5ed5,
    0xd807aa98, 0x12835b01, 0x243185be, 0x550c7dc3, 0x72be5d74, 0x80deb1fe, 0x9bdc06a7, 0xc19bf174,
    0xe49b69c1, 0xefbe4786, 0x0fc19dc6, 0x240ca1cc, 0x2de92c6f, 0x4a7484aa, 0x5cb0a9dc, 0x76f988da,
    0x983e5152, 0xa831c66d, 0xb00327c8, 0xbf597fc7, 0xc6e00bf3, 0xd5a79147, 0x06ca6351, 0x14292967,
    0x27b70a85, 0x2e1b2138, 0x4d2c6dfc, 0x53380d13, 0x650a7354, 0x766a0abb, 0x81c2c92e, 0x92722c85,
    0xa2bfe8a1, 0xa81a664b, 0xc24b8b70, 0xc76c51a3, 0xd192e819, 0xd6990624, 0xf40e3585, 0x106aa070,
    0x19a4c116, 0x1e376c08, 0x2748774c, 0x34b0bcb5, 0x391c0cb3, 0x4ed8aa4a, 0x5b9cca4f, 0x682e6ff3,
    0x748f82ee, 0x78a5636f, 0x84c87814, 0x8cc70208, 0x90befffa, 0xa4506ceb, 0xbef9a3f7, 0xc67178f2
)
