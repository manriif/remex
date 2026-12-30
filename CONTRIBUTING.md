# Contributing

How to build Remex, test it, and release it, and what a change must come with. The
[README](README.md) tells what Remex is, and [Design](docs/design.md) how it is built.

Bug reports are welcome. For anything beyond a small fix, open an issue first to agree on the
approach. A large pull request without one is strongly discouraged.

Two things make a change harder than it looks.

- **The compiler plugin follows the internals of the Kotlin compiler.** It is built once for each
  version of Kotlin and of the IDE that it supports, and a change must compile for all of them, as
  [Compiler plugin](#compiler-plugin) tells.
- **A client and a server must agree on every byte.** A change of the bytecode, of a message or of a
  layout changes what both sides read. Until version 1.0, such a change goes in without raising
  `Protocol.VERSION`, since no released client exists to stay compatible with.

Match the surrounding code: its naming, its comment density and its layout.

## Table of contents

- [Building](#building)
- [Layout](#layout)
- [Compiler plugin](#compiler-plugin)
- [Tests](#tests)
- [Documents](#documents)
- [Public API](#public-api)
- [Lock file of the JS tests](#lock-file-of-the-js-tests)
- [Lock file of the workflows](#lock-file-of-the-workflows)
- [Releasing](#releasing)

## Building

The build needs:

- **A JDK**, 17 or later, to run Gradle. Gradle downloads the JDKs that the build asks for when the
  machine lacks them.
- **The Android SDK.** Set `sdk.dir` in `local.properties`, or `ANDROID_HOME`.
- **macOS**, for the Apple targets. On Linux and Windows the build skips them.

Node.js, wasmtime, the Kotlin/Native compiler and the browsers of the tests are downloaded by the
build.

| Goal | Command |
|---|---|
| Build every target and run all the tests | `./gradlew build` |
| Compiler plugin tests | `./gradlew :remex-compiler-tests:test` |
| Gradle plugin tests | `./gradlew :remex-gradle-tests:remex-gradle-tests-jvm:test :remex-gradle-tests:remex-gradle-tests-generated:jsNodeTest` |
| JVM integration tests, over the memory transport | `./gradlew :remex-integration-tests:jvmTest` |
| The same, over Ktor | `./gradlew :remex-integration-tests:jvmKtorTest` |
| JS and Wasm integration tests, without a browser | `./gradlew :remex-integration-tests:jsNodeTest :remex-integration-tests:wasmJsNodeTest :remex-integration-tests:wasmWasiTest` |
| Native integration tests on macOS | `./gradlew :remex-integration-tests:macosArm64Test` |
| Check the public API | `./gradlew checkKotlinAbi :remex-annotations:checkKotlinAbi :remex-gradle-plugin:checkKotlinAbi` |
| API reference, in `docs/api/<version>` | `./gradlew :dokkaGenerate` |
| Publish to the local Maven repository | `./gradlew publishToMavenLocal :remex-annotations:publishToMavenLocal :remex-compiler-plugin:publishToMavenLocal :remex-gradle-plugin:publishToMavenLocal` |

The Gradle daemon gets 8 GB, since the build compiles about twenty native targets at once. While
working, the JVM tests give the fastest answer. Run the other targets at the end of a change.

## Layout

The root build includes three builds of their own: `remex-annotations`, `remex-compiler-plugin` and
`remex-gradle-plugin`. A task of an included build runs from the root as
`:remex-compiler-plugin:<task>`. The targets, the compiler options, the publication and Dokka are
set up by [Konventions](https://github.com/manriif/konventions), whose version is in
`konventions.version`.

| Module | Content |
|---|---|
| `remex-annotations` | The annotations, with no dependency |
| `remex-core` | The references, the adapters and the models that the generated code uses on both sides |
| `remex-stdlib` | The stdlib service, its faults and its composites |
| `remex-client` | The client, the program DSL, its compiler and the client side of the stdlib |
| `remex-server` | The server, the interpreter and the server side of the stdlib |
| `remex-internal` | The bytecode, the binary, the layouts, the protocol and the hashing, shared by the client and the server |
| `remex-utils` | The closeable scopes, the queues, the spin lock and the dispatchers that the other modules share |
| `remex-transport/core` | The API of a transport |
| `remex-transport/memory`, `worker`, `ktor/client`, `ktor/server` | The transports |
| `remex-transport/ktor/internal` | The frames and the WebSocket connection that both Ktor sides share |
| `remex-transport/conformance` | The suite that every transport passes, published for the transports written outside Remex |
| `remex-kotlinx/datetime/core`, `client`, `server` | The kotlinx-datetime service and its two sides |
| `remex-compiler-plugin` | The compiler plugin |
| `remex-gradle-plugin` | The Gradle plugin |
| `remex-compiler-tests` | The tests of the compiler plugin |
| `remex-gradle-tests/jvm`, `generated` | The tests of the Gradle plugin, each a module that applies it |
| `remex-integration-tests` | The tests of a client and a server against each other |
| `docs` | The documents that the README lists. Dokka writes the API reference to `docs/api` |

`remex-internal`, `remex-utils` and `remex-transport-ktor-internal` are published for the other
modules, without a tracked API. Their declarations are internal to Remex, and change freely.

## Compiler plugin

The compiler plugin is built with JetBrains' [Compiler Plugin
DevKit](https://github.com/Kotlin/compiler-plugin-dev-kit), which compiles its sources once for each
version of the compiler, as a target of Kotlin Multiplatform, and packs every build in one jar.
`remex-compiler-plugin/build.gradle.kts` names the versions: `cliVersions` from `kotlin-min` of the
catalog for the command line, and `ideaVersions` for the IDEs. An API that differs between versions
goes behind an `expect` declaration, with an `actual` per version.

- **Diagnostics.** A new check gets a file in `remex-compiler-tests/testData/diagnostics`, whose
  source marks the errors that it expects.
- **Generated code.** A change of what the plugin generates updates the dumps of `testData/ir` and
  of `testData/shared`, and of `testData/api` for the client API. A test whose expected file is
  missing writes it and fails, so delete the file, run the test, then read what it wrote.
- **The IDE.** The IDE keeps the jar of the plugin that it loaded. After a rebuild, turn the
  registry flag off and on again, or restart the IDE, so that it loads the new one.

The `generateTests` task turns each file of `testData` into a test.

## Tests

- **A feature of a service or of a program** gets a test in `remex-integration-tests`, in the
  package of its domain, or a new one. It runs on every target and over both JVM transports.
- **A check of the compiler plugin** gets a test file in `remex-compiler-tests`.
- **A kind of project that the Gradle plugin must build** gets a module in `remex-gradle-tests`.
- **A transport** passes `TransportConformance`, and tests what it adds, like resuming.

[Testing](docs/testing.md) lists the suites.

## Documents

- **A change of the public API** updates the KDoc of what it changes, and the guide of `docs/`
  that covers it. The [README](README.md#documentation) lists the guides.
- **A code sample** is compiled against the real API before it lands, in a test that runs it. A
  sample that does not compile misleads more than no sample.
- **A limit or a pitfall** goes in the `Things to know` of its guide, with one line in
  [Things to know](docs/things-to-know.md).
- **A change of a message or of a layout** fails `WireTest`, which records what a client sends
  and reads. Correct its listings, and [Wire format](docs/advanced/wire-format.md) with them.

## Public API

The published modules use the explicit API mode, and warnings are errors.

The public API of each public module is recorded in its `api` folder. The build fails when the API
no longer matches the record. After an intended change, update the record with `./gradlew
updateKotlinAbi`, and the same task of the included builds, then commit it.

## Lock file of the JS tests

`kotlin-js-store/yarn.lock` and `kotlin-js-store/wasm/yarn.lock` pin the npm packages that the JS
and Wasm tests run with. They are committed, and the build fails when they no longer match.

The included build `remex-annotations` has a lock of its own,
`remex-annotations/kotlin-js-store/yarn.lock`. `./gradlew build` does not compare it.
`./gradlew :remex-annotations:check` does.

After an upgrade of Kotlin, update the three with `./gradlew kotlinUpgradeYarnLock
kotlinWasmUpgradeYarnLock :remex-annotations:kotlinUpgradeYarnLock` and commit them.

## Lock file of the workflows

`.github/workflows/actions.lock` pins the commit of every action that the workflows use. GitHub
only runs these commits, and a workflow fails on an action that the file misses. After a change to
a `uses:` line, write the file again with `gh actions-lock`, the `github/gh-actions-lock` extension
of `gh`, and commit it. It is never edited by hand.

## Releasing

The version is `remex` in `gradle/libs.versions.toml`. It is the version of every module and of both
plugins.

A release is a tag made of that version, like `0.0.1` or `0.0.1-rc1`. Pushing the tag runs two
workflows:

- `Publish to Maven Central and Gradle Plugin Portal` has a job for each. The first builds every
  target on macOS, signs the artifacts and releases them, for the root build and its three
  included builds. The second waits for the first, then publishes the Gradle plugin to the Portal
  with `publishPlugins`. Run by hand, the workflow takes one checkbox per job.
- `Deploy Dokka to GitHub Pages` adds the API reference of that version to the `gh-pages` branch,
  and makes it the one that the documentation link opens. A candidate, a version with a `-` like
  `0.0.1-rc1`, adds its reference and leaves the link on the last release. Before the first
  release, the link opens the newest candidate.

Both stop at once when the tag is not the version of the catalog.

The workflows read these secrets from an environment named `publishing`:
`MAVEN_CENTRAL_USERNAME`, `MAVEN_CENTRAL_PASSWORD`, `SIGNING_KEY`, `SIGNING_KEY_PASSWORD`,
`GRADLE_PUBLISH_KEY` and `GRADLE_PUBLISH_SECRET`.

Before a release, run `./gradlew build` and the local publication above, and check that a project
resolves Remex from the local repository and runs a program.
