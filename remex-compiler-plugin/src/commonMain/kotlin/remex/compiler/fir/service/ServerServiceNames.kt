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

internal object ServerServiceNames {

    val value = Name.identifier("value")
    val registrars = Name.identifier("registrars")
    val service = Name.identifier("service")
    val reader = Name.identifier("reader")
    val writer = Name.identifier("writer")
    val blocking = Name.identifier("blocking")
    val model = Name.identifier("model")
    val asHandle = Name.identifier("asHandle")
    val resource = Name.identifier("resource")

    /**
     * The generated interface a server service implements.
     */
    fun functions(serverService: ClassId): ClassId = ClassId(
        packageFqName = serverService.packageFqName,
        topLevelName = Name.identifier("${serverService.shortClassName}Functions")
    )

    /**
     * The functions of a marker, nested in the functions interface, like
     * DatabaseServerServiceFunctions.Connection.
     */
    fun markerFunctions(serverService: ClassId, marker: ClassId): ClassId =
        functions(serverService).createNestedClassId(marker.shortClassName)

    /**
     * The generated interface holding the handle helpers of a server service.
     */
    fun handles(serverService: ClassId): ClassId = ClassId(
        packageFqName = serverService.packageFqName,
        topLevelName = Name.identifier("${serverService.shortClassName}Handles")
    )
}
