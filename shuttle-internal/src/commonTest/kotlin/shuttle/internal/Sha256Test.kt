package shuttle.internal

import kotlin.test.Test
import kotlin.test.assertEquals

class Sha256Test {

    // The test vectors of FIPS 180-2.
    @Test
    fun vectors() {
        assertEquals(
            "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
            hash("")
        )

        assertEquals(
            "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
            hash("abc")
        )

        assertEquals(
            "248d6a61d20638b8e5c026930c3e6039a33ce45964ff2167f6ecedd419db06c1",
            hash("abcdbcdecdefdefgefghfghighijhijkijkljklmklmnlmnomnopnopq")
        )

        assertEquals(
            "cdc76e5c9914fb9281a1c7e284d73e67f1809a48a497200e046d39ccc7112cd0",
            hash("a".repeat(1_000_000))
        )
    }

    private fun hash(text: String): String {
        val sha256 = Sha256()
        sha256.update(text.encodeToByteArray())

        return sha256.digest().joinToString("") { byte ->
            (byte.toInt() and 0xff).toString(16).padStart(2, '0')
        }
    }
}
