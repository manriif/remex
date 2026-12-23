# Remex Compiler Plugin

The Kotlin compiler plugin of Remex, which checks the services, the models and the programs, and
generates their code. The Gradle plugin applies it. It is built once for each version of Kotlin and
of the IDE that it supports, and its declarations are internal to Remex.
[Design](../docs/design.md#the-compiler-plugin) tells how it works.
