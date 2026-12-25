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

import org.jetbrains.kotlin.name.CallableId
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.FqName
import org.jetbrains.kotlin.name.Name

internal object ClientServiceNames {

    val provider = Name.identifier("Provider")
    val stub = Name.identifier("Stub")
    val service = Name.identifier("service")
    val get = Name.identifier("get")
    val key = Name.identifier("key")
    val registrars = Name.identifier("registrars")
    val value = Name.identifier("value")
    val model = Name.identifier("model")
    val cause = Name.identifier("cause")
    val throwFunction = Name.identifier("Throw")
    val fault = Name.identifier("fault")
    val providerContext = Name.identifier("provider")
    val scopeContext = Name.identifier("scope")

    /**
     * The container a direct call on an object takes as context.
     */
    val container = Name.identifier("container")

    /**
     * The program-side name of a function, like `Self` for `self`.
     */
    fun program(name: Name): Name =
        Name.identifier(name.asString().replaceFirstChar(Char::uppercaseChar))

    /**
     * The generated interface declaring the inline functions a client service writes.
     */
    fun inlines(clientService: ClassId): ClassId = ClassId(
        packageFqName = clientService.packageFqName,
        topLevelName = Name.identifier("${clientService.shortClassName}Inlines")
    )

    /**
     * The generated object holding the adapters of the functions of the service body whose input
     * or output is no single plain type.
     */
    fun signatures(clientService: ClassId): ClassId = ClassId(
        packageFqName = clientService.packageFqName,
        topLevelName = Name.identifier("${clientService.shortClassName}Signatures")
    )

    /**
     * The adapters of the input and of the output of a function, by its key, like
     * lookup3fa94c21Input.
     */
    fun signatureInput(signatures: ClassId, name: Name, key: String): CallableId =
        CallableId(signatures, Name.identifier("${name.asString()}${key}Input"))

    fun signatureOutput(signatures: ClassId, name: Name, key: String): CallableId =
        CallableId(signatures, Name.identifier("${name.asString()}${key}Output"))

    /**
     * The adapter of the input of a member of a handle marker, by its key, when a resource that
     * inherits it is the receiver, like read3fa94c21Inherited.
     */
    fun signatureInherited(signatures: ClassId, name: Name, key: String): CallableId =
        CallableId(signatures, Name.identifier("${name.asString()}${key}Inherited"))

    /**
     * The package of the program DSL of a client service.
     */
    fun dsl(clientService: ClassId): FqName =
        clientService.packageFqName.child(Name.identifier("dsl"))

    /**
     * The Stub property of a function, by its key, or of a fault, by its position.
     */
    fun property(name: Name, key: String): Name = Name.identifier("$name$$key")
}
