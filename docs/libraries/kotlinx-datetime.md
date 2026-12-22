# kotlinx-datetime

How the types of kotlinx-datetime cross the boundary, and how a program calls its functions.
[Composites](../services/composites.md) tells how a type of a library crosses in general, and
[The standard library](../programs/standard-library.md) what programs call without any module.

`LocalDate`, `TimeZone` and the other types of kotlinx-datetime are not types of Kotlin itself, so
`remex-stdlib` does not know them. Three modules do. They are released with Remex, built against
kotlinx-datetime 0.9.1.

## Table of contents

- [The modules](#the-modules)
- [In a service](#in-a-service)
- [In a program](#in-a-program)
- [What crosses](#what-crosses)
- [Formats](#formats)
- [What is left out](#what-is-left-out)
- [Things to know](#things-to-know)

## The modules

| Module | Holds | Goes in |
|---|---|---|
| `remex-kotlinx-datetime-core` | `DatetimeService`, its mappers and its faults | The shared module |
| `remex-kotlinx-datetime-client` | `DatetimeClientService`, and the functions that programs call | The client module |
| `remex-kotlinx-datetime-server` | `DatetimeServerService`, which runs them with kotlinx-datetime | The server module |

```kotlin
// build.gradle.kts of the shared module
commonMain.dependencies {
    api("io.github.manriif.remex:remex-kotlinx-datetime-core:<version>")
}
```

Each module brings kotlinx-datetime itself.

## In a service

A service lists `DatetimeService` in its `dependencies`. Its functions and its models then take
the types of kotlinx-datetime like any value:

```kotlin
@Model
class Note(val id: Long, val title: String, val due: LocalDate)

@Service(id = "app.Notes", dependencies = [DatetimeService::class])
interface NotesService {

    fun dueOn(day: LocalDate): List<Note>

    fun postpone(id: Long, by: DatePeriod): LocalDate
}
```

Its two sides list the two sides of the datetime service the same way:

```kotlin
@ServerService(NotesService::class, dependencies = [DatetimeServerService::class])
class NotesServerService {

    override fun dueOn(day: LocalDate): List<Note> = notes.filter { it.due == day }
}

@ClientService(NotesService::class, dependencies = [DatetimeClientService::class])
class NotesClientService
```

A direct call passes and receives the values of kotlinx-datetime:

```kotlin
val due: List<Note> = client.dueOn(LocalDate(2026, 12, 28))
val moved: LocalDate = client.postpone(1, DatePeriod(days = 7))
```

[Environments](../services/environments.md#dependencies) tells what a dependency is.

## In a program

A program calls the functions of kotlinx-datetime with capitalized names, imported from
`remex.kotlinx.datetime.client.dsl`. Each one runs on the server, with kotlinx-datetime itself:

```kotlin
// Runs on the server: the notes due on the next Monday
val nextMonday by client.programs.creating(Long.adapter, Int.adapter) { days ->
    val day by LocalDate.FromEpochDays(days)
    val monday by day.NextOrSame(Literal(DayOfWeek.MONDAY))

    DueOn(monday).Size
}
```

A value of kotlinx-datetime is made in two ways. `Literal` turns a Kotlin value into a constant of
the program. A function named like the constructor builds one from references, on the server:

```kotlin
val described by client.programs.creating(Int.adapter, String.adapter) { year ->
    // From a reference
    val start by LocalDate(year, Literal(1), Literal(1))

    // From a Kotlin value
    val end by start + Literal(DatePeriod(months = 11, days = 30))

    end.Format(Literal("dd/MM/yyyy")) + Literal(" ") + end.DayOfWeek.ToString()
}
```

The functions keep the names, the parameters and the failures of kotlinx-datetime. So its own
documentation tells what each one does.

## What crosses

| Type | Crosses as |
|---|---|
| `LocalDate`, `LocalIsoWeekDate` | The days from 1970-01-01 |
| `LocalTime` | The nanoseconds from the start of the day |
| `LocalDateTime` | The days of its date and the nanoseconds of its time |
| `YearMonth` | Its months from January of the year 0 |
| `UtcOffset` | Its seconds |
| `TimeZone`, `FixedOffsetTimeZone` | Its id, like `Europe/Paris` |
| `DateTimePeriod`, `DatePeriod` | Its components |
| `DateTimeUnit` and its subclasses | Its length |
| `TransitionHandler` | The place of a built-in handler |
| `Month`, `DayOfWeek` | Their entry, like any enum |

`Instant` and `Duration` are types of Kotlin, which `remex-stdlib` carries. The datetime service
adds the functions that kotlinx-datetime gives them, like `instant.ToLocalDateTime(zone)`.

## Formats

A program reads and writes the ISO 8601 format with `Parse`, `ParseOrNull` and `ToString()`. A
format built with the builder of kotlinx-datetime is code of the client, which does not cross.
For another format, the functions take a Unicode pattern instead, the one of kotlinx-datetime's
`byUnicodePattern`:

```kotlin
end.Format(Literal("dd/MM/yyyy"))
LocalDate.Parse(text, Literal("dd/MM/yyyy"))
```

They ask for the opt-in `FormatStringsInDatetimeFormats`, like `byUnicodePattern` itself.

## What is left out

| Left out | Why |
|---|---|
| `DateTimeFormat`, its builders and `DateTimeComponents` | A format is built by code of the client. Patterns cover the custom formats |
| `LocalDateRange`, `YearMonthRange` and their progressions | A program loops over dates with `While` and `Plus` |
| `LocalDateTimeOffsetInfo`, `offsetInfoFor`, `transitionsAfter` and `transitionsBefore` | Its cases are told apart by their class, which a value that crosses as data does not keep |
| The functions that take their time zone as a context | The same functions with a `timeZone` parameter are there |
| What kotlinx-datetime deprecates | `TimeZoneContext.System.Get(id)` stands for `TimeZone.of(id)`, and so on |
| A `TimeZoneContext` or a `Clock` of the application | Both are objects of one side. The functions use those of the server's system |

## Things to know

- **Everything runs on the server.** `TimeZoneContext.System.CurrentTimeZone()` is the time zone
  of the server, and `Clock.System.TodayIn(zone)` reads its clock. A program that needs the time
  zone of its user takes it as an input.
- **A time zone crosses as its id.** Each side builds it back from the time zones that its own
  system knows. A zone that the other side does not know fails there. A browser knows the named
  zones only with the time zone data that kotlinx-datetime asks for.
- **A constructor without argument is ambiguous.** `DateTimePeriod()` and `DatePeriod()` are both
  the Kotlin value and the function of the program, so the compiler refuses them in a program.
  Pass a reference, or write `Literal(DatePeriod())`.
- **A constant is a `Literal`.** `Literal(TimeZone.UTC)`, `Literal(DateTimeUnit.DAY)` and
  `Literal(UtcOffset.ZERO)` stand for the constants of kotlinx-datetime, which have no function.
- **Only the built-in transition handlers cross.** A `TransitionHandler` that an application
  wrote is code, so passing it throws when the client writes it.
- **The exceptions of kotlinx-datetime cross as its [faults](../services/faults.md).** A program
  catches `DateTimeArithmeticException` and `IllegalTimeZoneException`, and a caller gets them
  back. So does the caller of a function of a service that lists `DatetimeService` in its
  dependencies. A function of a service that does not list it gives its client the Kotlin
  exception that they extend.
- **A custom format built at each call costs its parsing.** The server builds the format from
  its pattern each time a function takes one.
