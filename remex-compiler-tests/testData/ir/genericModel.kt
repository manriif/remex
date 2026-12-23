package test

import remex.annotation.Model

// A generic model has a generic twin, and an adapter class built from the adapters of its type
// arguments.
@Model
class Page<T>(val items: List<T>, val next: String?)

@Model
class User(val name: String)

// A use composes the adapters: Page.Adapter(User).
@Model
class Users(val page: Page<User>)

@Model
class Box<T>(val value: T)
