package test

import remex.annotation.FunctionOutput
import remex.annotation.FunctionTransfer

// A generic model has a generic twin, and an adapter class built from the adapters of its type
// arguments.
@FunctionOutput
class Page<T>(val items: List<T>, val next: String?)

@FunctionOutput
class User(val name: String)

// A use composes the adapters: Page.Adapter(User).
@FunctionOutput
class Users(val page: Page<User>)

@FunctionTransfer
class Box<T>(val value: T)
