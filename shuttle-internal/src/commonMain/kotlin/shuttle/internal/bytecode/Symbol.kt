package shuttle.internal.bytecode

// The scope is the path of the block that declared the symbol.
public data class Symbol(val name: String, val scope: String)