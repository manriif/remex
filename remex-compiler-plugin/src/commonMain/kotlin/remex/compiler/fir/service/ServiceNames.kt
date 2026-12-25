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
package remex.compiler.fir.service

import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.Name
import java.security.MessageDigest

/**
 * The names of a service's functions, with their keys, and of its faults. Its markers, and the
 * names of the functions each declares, the service body's under null. They are readable before
 * annotation arguments are resolved.
 */
internal class ServiceNames(
    val functions: List<Pair<Name, String>>,
    val faults: List<Name>,
    val markers: List<ClassId>,
    val members: Map<ClassId?, Set<Name>>
) {

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    companion object {

        /**
         * The function Remex generates for every resource.
         */
        val close = Name.identifier("close")

        /**
         * The object holding the functions computing the defaults of the service body.
         */
        fun defaults(service: ClassId): ClassId =
            service.createNestedClassId(Name.identifier("Defaults"))

        /**
         * The interface keeping the KDoc of the members of the service.
         */
        fun documentation(service: ClassId): ClassId =
            service.createNestedClassId(Name.identifier("Documentation"))

        /**
         * The member of Documentation keeping the KDoc of a function, by its key.
         */
        fun documented(function: Name, key: String): Name = Name.identifier("$function$$key")

        /**
         * The member of Documentation keeping the KDoc of a fault class, by the name of the fault.
         * No key of a function is "fault", which is not hexadecimal.
         */
        fun documentedFault(fault: Name): Name = documented(fault, "fault")

        /**
         * The default function of a parameter, by the key of its function, like
         * indexOf3fa94c21StartIndex.
         */
        fun default(function: Name, key: String, parameter: Name): Name =
            Name.identifier("$function$key${ClientServiceNames.program(parameter)}")

        /**
         * A function as Kotlin tells its overloads apart, written like val Int.half or
         * kotlin/String.indexOf(kotlin/Char,kotlin/Int), hashed to eight hex digits. Generated
         * names carry it, so they never depend on the order of the declarations.
         */
        fun key(canonical: String): String =
            MessageDigest.getInstance("SHA-256").digest(canonical.toByteArray())
                .take(4)
                .joinToString("") { (it.toInt() and 0xFF).toString(16).padStart(2, '0') }

        /**
         * The input fields of the receiver of a function declared in the service body, of the
         * collector of a flow function, and of the value a var property sets.
         */
        val receiver = Name.identifier("receiver")
        val collector = Name.identifier("collector")
        val value = Name.identifier("value")

        val throwable = Name.identifier("throwable")
        val model = Name.identifier("model")
        val cause = Name.identifier("cause")

        /**
         * The interface nested in every service, matching throwables to its concrete faults.
         * Client and server services implement it, so its matchers can be written once.
         */
        fun faults(service: ClassId): ClassId =
            service.createNestedClassId(Name.identifier("Faults"))
    }
}
