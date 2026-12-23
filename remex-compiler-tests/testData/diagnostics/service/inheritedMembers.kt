// RUN_PIPELINE_TILL: FRONTEND

package test

import remex.annotation.Service

@Service(id = "test.NotesService")
interface NotesService {

    fun search(query: String): List<String>
}

// A service offers the abstract members of its own body only, so it would leave out those it
// inherits. Building on another service goes through its dependencies.
@Service(id = "test.MoreNotesService")
interface <!INHERITED_MEMBERS!>MoreNotesService<!> : NotesService {

    fun count(): Int
}

interface Repository<T> {

    fun find(id: Long): T

    val size: Int
}

@Service(id = "test.RepositoryService")
interface <!INHERITED_MEMBERS!>RepositoryService<!> : Repository<String>

// Declared again in its body, an inherited member is offered.
@Service(id = "test.DeclaredService")
interface DeclaredService : Repository<String> {

    override fun find(id: Long): String

    override val size: Int
}

interface Describable {

    fun describe(): String = "service"
}

// A member with a body is no part of a service, declared or inherited.
@Service(id = "test.DescribedService")
interface DescribedService : Describable {

    fun count(): Int
}
