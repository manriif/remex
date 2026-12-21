# Remex Stdlib

The Kotlin standard library as a Remex service: the functions of strings, collections, maps, arrays,
`Regex`, `Duration`, `Instant` and `Uuid`, the faults of the common Kotlin exceptions, and the
composites of the Kotlin types that Remex does not carry as builtins. Every environment holds it,
and the [Gradle plugin](../docs/gradle-plugin.md#the-stdlib) adds it to each module.
[The standard library](../docs/programs/standard-library.md) tells how programs call it.

# Package remex.stdlib

`StdlibService`, its faults, like `IllegalStateException`, and the mappers of its composites.
