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
package remex.adapter

import remex.annotation.RemexGeneratedApi
import remex.handle.ServerHandle
import remex.reference.HandleReference

/**
 * Adapts a handle to the inputs and outputs of functions, which only programs use.
 */
@RemexGeneratedApi
public class HandleAdapter<T> private constructor() :
    LeafAdapter<ServerHandle<T>, HandleReference<T>> {

    override fun LeafReader.read(): ServerHandle<T> = readServerHandle()

    override fun LeafWriter.write(value: ServerHandle<T>) {
        writeServerHandle(value)
    }

    override fun Leaves.absent() {
        absent(1)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    public companion object {

        private val Instance = HandleAdapter<Any>()

        /**
         * Returns the adapter of the handles of [T]. It holds no state, so one instance serves
         * every handle type.
         */
        @Suppress("UNCHECKED_CAST")
        public fun <T> of(): HandleAdapter<T> = Instance as HandleAdapter<T>
    }
}
