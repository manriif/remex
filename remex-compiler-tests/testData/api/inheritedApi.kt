// RUN_PIPELINE_TILL: FRONTEND

package test

import kotlinx.coroutines.flow.Flow
import remex.annotation.ClientService
import remex.annotation.ProgramOnly
import remex.annotation.Service

// A handle, whose members the resources that extend it inherit.
interface Readable {

    fun read(): Int

    fun skip(count: Int, wrap: Boolean = false): Int

    val position: Long

    var limit: Int

    fun values(): Flow<Int>

    fun <T> tag(value: T): T

    fun size(): Int

    // No direct call: only programs call it, write its lambda, or hold the handle it passes.
    @ProgramOnly
    fun peek(): Int

    fun each(action: (Int) -> Unit)

    fun next(): Readable

    fun compare(other: Readable): Int
}

// A handle that declares a member of its parent again. A resource inherits the nearest one.
interface Seekable : Readable {

    override fun read(): Int

    fun seek(position: Long)
}

// Inherits the members of Readable in direct calls and in programs. Its own size wins.
interface Tape : Readable {

    fun rewind()

    override fun size(): Int
}

// A handle that declares a member of Readable without extending it.
interface Counted {

    fun size(): Int
}

// Inherits read from Seekable, and the other members from Readable. Readable and Counted both
// declare size, and Counted gives it, since Disk extends it directly.
interface Disk : Seekable, Counted

// Inherits the members of Readable in programs only.
@ProgramOnly
interface Reel : Readable

@Service(
    id = "test.MediaService",
    resources = [Tape::class, Disk::class, Reel::class],
    handles = [Readable::class, Seekable::class, Counted::class]
)
interface MediaService {

    fun tape(): Tape

    fun disk(): Disk
}

@ClientService(MediaService::class)
class MediaClientService
