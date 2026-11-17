// RUN_PIPELINE_TILL: FRONTEND

package test

import shuttle.annotation.FunctionTransfer

// A model crosses as the values of all its fields, so one holding itself through them, nullable or
// not, through other models, pairs or type arguments, never ends.
@FunctionTransfer
class Node(val value: Int, val next: <!RECURSIVE_MODEL_FIELD!>Node?<!>)

@FunctionTransfer
class Ping(val pong: <!RECURSIVE_MODEL_FIELD!>Pong?<!>)

@FunctionTransfer
class Pong(val ping: <!RECURSIVE_MODEL_FIELD!>Ping?<!>)

@FunctionTransfer
class Box<T>(val value: T)

@FunctionTransfer
class Boxed(val box: <!RECURSIVE_MODEL_FIELD!>Box<Boxed?><!>)

@FunctionTransfer
class Paired(val pair: <!RECURSIVE_MODEL_FIELD!>Pair<Int, Paired?><!>)

// A collection or a sealed value is one value, so a recursion through it ends.
@FunctionTransfer
class Tree(val children: List<Tree>)

@FunctionTransfer
class Bag<T>(val items: List<T>)

@FunctionTransfer
class Bagged(val bag: Bag<Bagged>?)

@FunctionTransfer
sealed interface Chain {

    @FunctionTransfer
    class Link(val value: Int, val next: Chain?) : Chain
}

// A model holding the same generic model twice is no recursion.
@FunctionTransfer
class Twice(val first: Box<Int>, val second: Box<String>)
