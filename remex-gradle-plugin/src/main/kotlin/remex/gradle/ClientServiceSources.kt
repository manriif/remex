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
package remex.gradle

import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.ValueSource
import org.gradle.api.provider.ValueSourceParameters
import java.io.File

private const val CLIENT_SERVICE = "ClientService"

/**
 * Whether a Kotlin file of some source directories names `ClientService`, like the annotation of
 * a client service does. Gradle obtains it while it configures the build, so that a
 * [RemexApiTask] takes its libraries only when its source set may declare a client service. It
 * obtains it again to tell whether a stored configuration still holds.
 */
internal abstract class ClientServiceSources :
    ValueSource<Boolean, ClientServiceSources.Parameters> {

    interface Parameters : ValueSourceParameters {

        val directories: ListProperty<String>
    }

    override fun obtain(): Boolean =
        parameters.directories.get().any { File(it).declaresClientService() }
}

///////////////////////////////////////////////////////////////////////////
// Utilities
///////////////////////////////////////////////////////////////////////////

/**
 * Whether a Kotlin file of the directory names `ClientService`.
 */
internal fun File.declaresClientService(): Boolean = walkTopDown().any { file ->
    file.isFile && file.extension == "kt" && CLIENT_SERVICE in file.readText()
}
