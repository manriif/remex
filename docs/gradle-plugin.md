# Gradle plugin

What the Gradle plugin of Remex adds to a build, its settings, and what the IDE needs. The
[README](../README.md#getting-started) tells how to apply it, and [The client
side](services/client-side.md) what the client API that it writes holds.

The plugin, `io.github.manriif.remex`, goes in each module that declares, implements or calls a
service. It does four things:

- **It applies the compiler plugin** to every Kotlin compilation of the module, at the version of
  the Gradle plugin.
- **It adds `remex-stdlib`** to the dependencies of the module.
- **It writes the client API** of the client services, with one task per source set.
- **It checks the versions.** It stops the build of a Kotlin older than the compiler plugin
  supports, and of a compilation that resolves a Remex library in another version than its own.

```kotlin
plugins {
    id("io.github.manriif.remex") version "<version>"
}

remex {
    sourcePositions = true
}
```

## Table of contents

- [The stdlib](#the-stdlib)
- [The client API](#the-client-api)
- [Source positions](#source-positions)
- [Kotlin versions](#kotlin-versions)
- [The IDE](#the-ide)
- [Things to know](#things-to-know)

## The stdlib

The plugin adds `remex-stdlib`, at its own version, to the `api` dependencies of `commonMain`, or of
`main` in a project that is not multiplatform, as the Kotlin plugin adds the Kotlin standard
library. Every service uses the stdlib: its faults are the root of every fault, its composites map
`Duration` or `Uuid`, and every environment holds its service. The stdlib brings `remex-core` and
`remex-annotations` with it.

The Gradle property `remex.stdlib.default.dependency=false` stops the plugin from declaring the
dependency. Remex still needs it, so a build that sets the property declares `remex-stdlib` itself.
The Remex build sets it, since `remex-stdlib` applies the plugin too.

## The client API

The client API of a service, its direct calls and the functions of its programs, is written as
Kotlin sources by a task of the plugin, so the IDE completes and imports it:

- **`generate<SourceSet>RemexApi`**, like `generateCommonMainRemexApi`, writes the API of the client
  services of one source set, in `build/generated/remex/<sourceSet>/kotlin`, which the source set
  compiles. The compilations of the source set run it themselves.
- **`generateRemexApi`** runs them all.

Both are in the `remex` group. A task runs the compiler of its platform on the sources of its source
set, in a generate mode of the compiler plugin, and ignores the errors that the API itself would
fix. A source set whose Kotlin files never name `ClientService` gets no API. Its task takes no
libraries and does not run the compiler, so the build compiles nothing for it. A source set with a
directory inside the build directory keeps its libraries, since a task may write a client service
there.

The directory of the API is a generated source of its source set, in `generatedKotlin`. A task
reads the `kotlin` directories of its source set, with the tasks that write them. So the sources
that a code generator adds there are written before the task reads them.

A source set with a compilation of its own, like `jvmMain` or `commonMain`, is analyzed by it. A
shared source set without one, like `commonTest`, is analyzed by the first compilation that
includes it, in this order: the JVM, Android, the native target of the machine, the other native
targets, JS, then Wasm.

An IDE sync does not run the tasks, since the libraries that they read come from the builds of the
modules that the source set depends on. A build runs them, or the task of the source set that
changed.

The API keeps the KDoc of the functions of the service and of its fault classes, which the compiled
service holds for a client in another module. The links of a function follow it. A link to a member
of the service points at its generated counterpart, like `[Open]` for `[open]` among the programs.
A link to a class that the service names, or to a class of the same packages, takes its full name.
A declaration without a KDoc of the service, like the `Literal` of a composite, says what it does
in the words of its hand-written counterpart, like `Literal(5)`.

Dokka leaves the files under `build/generated` out by default, so the API reference of a library
lacks its client API. A library that publishes one turns `suppressGeneratedFiles` off:

```kotlin
dokka {
    dokkaSourceSets.configureEach {
        suppressGeneratedFiles = false
    }
}
```

## Source positions

The client records the source line of each statement of a program, so that a failing program tells
where it stopped, as [Failures](programs/failures.md#where-a-program-failed) shows.
`sourcePositions` sets it:

| `sourcePositions` | Records the lines of |
|---|---|
| Unset | Every compilation but the release ones, whose name holds `release` |
| `true` | Every compilation |
| `false` | No compilation |

The lines cost bytes in the bytecode of each program, which a release build saves.

## Kotlin versions

The compiler plugin is built with JetBrains' Compiler Plugin DevKit, once for each Kotlin compiler
that it supports, and all the builds ship in one jar of about 29 MB:

| Compiler | Versions |
|---|---|
| Kotlin | 2.5.0-Beta1, 2.5.0-Beta2, 2.5.0-RC, 2.5.0-RC2, 2.5.0 |
| IntelliJ IDEA 2026.2 | 2.4.20-ij262-34, 2.4.20-ij262-52 |
| IntelliJ IDEA 2026.3 | 2.5.0-ij263-18, 2.5.0-ij263-40, 2.5.0-ij263-56, 2.5.0-ij263-59, 2.5.0-ij263-78 |
| Android Studio | 2.4.20-dev-6724 |

A compiler runs the newest build that is not newer than itself. A compiler newer than every build
runs the newest one, which may break until Remex is built for it. A release older than 2.5.0 has no
build, and the compiler would skip the plugin without a word. So the Gradle plugin stops the build
of any Kotlin older than 2.5.0, with the version that it needs.

## The IDE

The IDE runs the compiler plugin with its own Kotlin, to resolve what the plugin generates.

- **IntelliJ IDEA 2026.3** loads it without a setting, since the manifest of its jar names the IDE
  builds that it supports. This comes from the code of the IDE, and was not tried in it.
- **Android Studio and IntelliJ IDEA 2026.2** load only the compiler plugins that they bundle,
  unless the registry flag `kotlin.k2.only.bundled.compiler.plugins.enabled` is off. Open it with
  Help, Find Action, then Registry. Without it, the IDE skips the plugin silently, and every
  generated declaration stays unresolved in the editor.

## Things to know

- **The client API comes from a Gradle task, not from an IDE sync.** After a sync, the direct
  calls and the functions of programs are unresolved in the editor. A sync cannot run the task,
  since the libraries that it reads are built from the modules that the source set depends on.
  Run a build, or the task of the source set that changed, like `generateCommonMainRemexApi`.
- **The libraries take the version of the plugin.** The compiler plugin writes code for the
  libraries of its own version, so the plugin stops a build whose compilation resolves a Remex
  library in another one. Give every Remex dependency the version of the plugin.
- **A shared source set with client services makes a test run compile code of another target.**
  Its API is written from one compilation, whatever the target of the build. A shared main source
  set needs the metadata of the modules that it depends on. A shared test source set needs the
  main code of the compilation that analyzes it, the JVM one for `commonTest`.
- **A link to an imported class does not follow.** The compiled service keeps the text of a KDoc,
  not the imports of its file. A link like `[Row]` to a class of another package than those of the
  service then resolves nowhere in the generated API. Write its full name in the KDoc.
- **Incremental compilation misses a change of a composite.** A module whose signatures depend on
  what a composite maps to is not recompiled when that changes in another module. The handshake
  then refuses the client until both are rebuilt. The compiler warns that the top-level
  declarations of the plugin are not tracked. Rebuild the modules of a service together after
  such a change.
- **A Kotlin that is newer than every build of the plugin may break it.** The compiler then runs
  the newest build that the plugin has, which was not made for it. Use a version of Remex that
  was built for the Kotlin of the project.
- **Android Studio and IntelliJ IDEA 2026.2 skip the plugin without a registry flag.** Every
  generated declaration then stays unresolved in the editor, while the build passes.
  [The IDE](#the-ide) tells how to set the flag.
