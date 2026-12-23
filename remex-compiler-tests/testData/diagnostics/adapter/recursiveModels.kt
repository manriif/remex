// RUN_PIPELINE_TILL: FRONTEND

package test

import remex.annotation.Model

// A model crosses as the values of all its fields, so one holding itself through them, nullable or
// not, through other models, pairs or type arguments, never ends.
@Model
class Node(val value: Int, val next: <!RECURSIVE_MODEL_FIELD!>Node?<!>)

@Model
class Ping(val pong: <!RECURSIVE_MODEL_FIELD!>Pong?<!>)

@Model
class Pong(val ping: <!RECURSIVE_MODEL_FIELD!>Ping?<!>)

@Model
class Box<T>(val value: T)

@Model
class Boxed(val box: <!RECURSIVE_MODEL_FIELD!>Box<Boxed?><!>)

@Model
class Paired(val pair: <!RECURSIVE_MODEL_FIELD!>Pair<Int, Paired?><!>)

// A collection or a sealed value is one value, so a recursion through it ends.
@Model
class Tree(val children: List<Tree>)

@Model
class Bag<T>(val items: List<T>)

@Model
class Bagged(val bag: Bag<Bagged>?)

@Model
sealed interface Chain {

    @Model
    class Link(val value: Int, val next: Chain?) : Chain
}

// A model holding the same generic model twice is no recursion.
@Model
class Twice(val first: Box<Int>, val second: Box<String>)

// A generic model holding itself with its own type parameters is the same model at each level.
// One holding itself with other arguments that name them is another model each time.
@Model
class Twig<T>(val value: T, val twigs: List<Twig<T>>)

@Model
class Nest<T>(val value: T, val inner: <!OTHER_SELF_ARGUMENTS!>List<Nest<List<T>>><!>)

@Model
class Wide<A, B>(val first: A, val next: <!OTHER_SELF_ARGUMENTS!>List<Wide<B, Pair<A, B>>><!>)

@Model
class Swapped<A, B>(val first: A, val next: <!OTHER_SELF_ARGUMENTS!>List<Swapped<B, A>><!>)

@Model
class Maybe<T>(val value: T, val next: <!OTHER_SELF_ARGUMENTS!>List<Maybe<T?>><!>)
