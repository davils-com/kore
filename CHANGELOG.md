# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## 3.5.0 - 2026-12-28

Kore offers its bridge to blocking calls on Kotlin/Native, normalises Unicode with the same result on every target and
turns an exception of one type into an `Outcome`.

### Added

- **`outcomeOf` turns the exception a block refuses with into a failure.** `outcomeOf({ refusal: StoreException ->
  refusal.failure }) { store.open(name) }` gives an `Outcome` and replaces the `try` and `catch` that several Davils
  libraries wrote by hand. Every other throwable is thrown on, and so are a cancellation and a failure of the platform
  even where the named type is a supertype of them.
- **`blocking` and `NativeResult` on Kotlin/Native.** Both `@DavilsInternal` declarations of `kore-core` are now
  published for `linuxX64`, `macosArm64` and `mingwX64` as well, with the guarantees they give on the JVM: `onCancel`
  at most once, `onDiscard` for a result nobody receives and every failure attached to the cancellation. Their API and
  behaviour on the JVM are unchanged ([#7](https://github.com/davils-com/kore/issues/7)).
- **`UnicodeNormalization` brings text into NFC and NFD on every target.** The new `@DavilsInternal` object of
  `kore-core` offers `composed`, `decomposed`, `isComposed` and `isDecomposed`. It gives the results of
  `java.text.Normalizer` of the JDK Kore is built on, returns early on text that is normalised already, and takes time
  close to the length of the text even for a long run of unordered combining marks. A text of more than
  `Limits.MAX_NORMALIZED_TEXT_LENGTH`, 1,048,576 characters, is refused
  ([#2](https://github.com/davils-com/kore/issues/2)).

### Changed

- The native targets of `kore-core` build on `atomicfu` 0.33.0 instead of 0.32.1.
- Kore is built with Kreate 5.12.2. The JVM variants of every module now declare `org.gradle.jvm.version` 25, so Gradle
  refuses Kore on an older JDK when it resolves the dependencies and not at run time.
- Linux and macOS read the environment of the process through the same code. What `processEnvironment` and
  `processVariable` return is unchanged ([#8](https://github.com/davils-com/kore/issues/8)).

### Fixed

- **The documentation says what Kore does.** The README names 2.5.0 as the oldest Kotlin standard library, and the
  description of `kore-kheck` names Kotlin/Native. The KDoc of `DurationSerializer` names the limit of thirteen digits,
  that of `ValidationScope` the code a rule of a parameter reports by default, that of `ParameterDeclarations` the data
  sizes among the defaults it checks, that of `rethrowIfFatal` and `isolated` the native targets, and that of
  `processEnvironment` that Windows finds a name in any case
  ([#4](https://github.com/davils-com/kore/issues/4), [#5](https://github.com/davils-com/kore/issues/5)).

## 3.4.1 - 2026-12-11

### Changed

- **Every artifact carries a provenance attestation again.** 3.4.0 was published completely, but the attestation of
  its build failed afterwards because the transparency log of Sigstore answered with an error, and it cannot be added
  to a version that is already published. 3.4.1 is the same code with an attestation, which
  `gh attestation verify` checks. The API and the behaviour of every module are unchanged from 3.4.0.

## 3.4.0 - 2026-12-11

### Added

- **`parseDurationOrNull` reads a duration with the same result on every target.** The new `@DavilsInternal`
  function of `kore-core` reads what `Duration.parseOrNull` reads, after checking that the text is printable ASCII and
  at most `Limits.MAX_NUMERIC_TEXT_LENGTH` characters long, and refuses a fraction of more than thirteen digits on
  days, hours or minutes, such as `1.00000000000001h`, which the standard library reads through the floating point
  conversion of the platform. The duration converter of the command line and `DurationSerializer` of
  `kore-serialization` read through it.

### Changed

- **`ShortestDecimal` no longer depends on how the platform writes a double.** It expands the double exactly into
  its decimal digits and shortens them, so the result is the same on the JVM, on Wasm and on every native target, and
  equal to the shortest decimal of `Double.toString` of the JDK, which a test compares for random doubles of every bit
  pattern.
- **`LogValue.Decimal` of `kore-kheck` is written the same way on every target.** `toString` writes the shortest
  decimal in the layout of the JVM, such as `0.5`, `100.0` or `1.0E21`, where Wasm and the native targets wrote their
  own forms before.
- **The duration converter and `DurationSerializer` refuse a fraction of more than thirteen digits on days, hours or
  minutes.** The standard library reads such a fraction through the floating point conversion of the platform, whose
  rounding differs between the targets.

### Fixed

- **`parseDecimalOrNull` and `Converters.double` round to the nearest double on Kotlin/Native.** `String.toDouble` of
  Kotlin/Native on Windows breaks some ties the wrong way, such as `-5.227001688465112E17`, which it read one step
  away from the even double. The native targets now read through a reader of Kore's own: the fast path of Clinger,
  the algorithm of Eisel and Lemire, and an exact comparison with integers of any size where neither decides, so
  every target rounds to the nearest double, ties to even. Tests compare it with the JDK for random text, exact
  expansions and the midpoints between all kinds of doubles, and every target reads a set of hard cases the same way.
- **`processEnvironment()` finds a variable in any case on Windows.** Windows ignores the case of the names of
  environment variables, and so did `processVariable`, but the map of `processEnvironment()` held the names as they
  were written, so `processEnvironment()["PATH"]` was `null` where the variable is named `Path`. On Windows, the map
  now finds a name in any case, on the JVM, under Node.js and on `mingwX64`; its keys keep the names as written.

## 3.3.1 - 2026-12-09

### Changed

- **The tests of the `macosArm64` target run in the pipeline.** 3.3.0 published the klibs of `macosArm64` from a
  pipeline that checked only Linux and Windows, because Node.js ran out of heap in the Wasm tests on the macOS runner
  before Gradle reached the native tests. Kore is now built with Kreate 5.9.0, which gives Node.js 4 GiB of heap for
  the unit suite on every host, and `develop` is checked on macOS again, so every test of every module has passed on
  `macosArm64` before this release. The API and the behaviour of every module are unchanged from 3.3.0.

## 3.3.0 - 2026-12-09

### Added

- **Kore runs on Kotlin/Native.** Every module is published for `linuxX64`, `macosArm64` and `mingwX64` beside `jvm`
  and `wasmJs`, with the same API and behaviour as on the other targets. `processEnvironment`, `processVariable` and
  `processVariableNames` read the environment of the operating system, `environ` and `getenv` on Linux and macOS and
  the UTF-16 functions of Windows, so names and values outside ASCII arrive intact there. `SecureEntropy` draws from
  the generator behind `kotlin.uuid.Uuid.random`, which reads the random source of the operating system. A `guard` is a
  reentrant lock of atomicfu, which `kore-core` depends on for the native targets only. The Unicode categories that
  `SafeText` escapes and `kore-testing` calls unsafe come from ranges generated from JDK 25, which a test on the JVM
  compares with `Character.getType` for every code point. The parts that exist on the JVM only stay there.
- **A choice converter names the values it reads.** The new sealed `ChoiceConverter` in
  `com.davils.kore.core.arguments.conversion` extends `Converter` with `choices`, the allowed values as they were
  declared, in their order and as a list no caller can change. The converters of `Converters.choice` and
  `Converters.enum` implement it, so a caller can offer the values, such as in a selection or in a hint for a refused
  value; their declared return type stays `Converter`, so no caller has to change. A converter that `Converters.custom`
  wraps around one is not a `ChoiceConverter`, so a caller never offers a list that no longer applies.
- **The Kotlin/Native toolchain is verified.** Kreate 5.8.3 resolves LLVM, the sysroots, libffi and lldb for all three
  hosts through the repository of its settings plugin, checks them against `gradle/verification-metadata.xml` and
  installs them before the compiler runs, which never downloads anything itself. The Kotest specs of
  `commonUnitTest` run on the native target of the host, and a native test run that ran no test fails. The locks and
  the verification metadata are the same on Linux, macOS and Windows.

### Changed

- **Kore is built with Kotlin 2.5.0 (Kotlin 2.5 language, API 2.4), Kreate 5.8.3 and the pipeline of
  kotlin-workflow 1.2.3.** The progressive mode requires the language of the newest compiler. The API stays at 2.4,
  because kore runs on the class path of Gradle 9.9, which embeds the standard library 2.4.21, and because only the
  fallback of an exhaustive `when` at API 2.4 is filtered by the coverage engine. The Wasm
  tests run on Node.js 24.22.1, the version Kotlin 2.5.0 brings, verified against the signed `SHASUMS256.txt` of
  Node.js for every platform. The release ships with kotlinx-coroutines 1.11.0 and, in `kore-serialization`,
  kotlinx-serialization 1.13.0; it depends on no other Davils library. A floor lifts the OpenTelemetry API that the
  Swift export tool of `macosArm64` brings along to 1.67.0.
- **Kore takes part in the local development of Kreate.** Both settings files apply the settings plugin of Kreate and
  hand its local repository to the `exclusiveContent` of `com.davils`, so a build that `kreateLocalPublish` installed
  replaces a released one while local mode is on. `gradle/verification-metadata.xml` admits such builds by the one
  trust rule for `-local-SNAPSHOT` versions, which the pipeline removes before every CI build.
- **The code is free of the new warnings of Kotlin 2.5.0 and of the IDE.** `TestClock` advances without an unused
  result, unused exceptions are caught without a name, and the exceptions that only the JVM throws from
  `Parameters.load` are named in prose, because the KDoc of common code cannot link them. The tests keep their
  mutable state out of the initializers of their specs, which Kotlin 2.5.0 reports as never written
  ([KT-90674](https://youtrack.jetbrains.com/issue/KT-90674)). The API and the behaviour of the JVM and Wasm targets
  are unchanged from 3.2.0.
- **A run of the same short letter is read in one step.** `Parameters.load` records a bundle such as `-vvvv` letter by
  letter no longer, but each run of one letter at once, so a command line that fills the default limits with such
  bundles is read in seconds on every target instead of minutes on Kotlin/Native. What it reports is unchanged.

## 3.2.0 - 2026-12-05

### Added

- **`orderedCopy` copies a map or a set into a read-only collection that keeps its order, for Davils libraries.**
  The two `@DavilsInternal` functions in `com.davils.kore.core.collection` iterate in the order of their source on
  every target, equal every map or set with the same content and cannot be changed through a cast of the copy, its
  views, its entries or its iterators. `immutableMap` and `immutableSet` keep no order on the JVM, where
  `java.util.Map.copyOf` and `java.util.Set.copyOf` iterate in an order that changes from one start of the JVM to the
  next, so a record or a report built from them would read differently on every run. The implementation comes from
  kheck-api 2.0.0, where it was `com.davils.kheck.api.internal.orderedCopy`, but the copy of a map no longer puts
  its entries into a hash set: kheck-api hashed every entry as `key xor value`, so a map whose keys equal their values
  took quadratic time, and every value was hashed in depth. The entries are now a read-only view of the copy, and a
  `null` that Java code smuggles into a map or a set is refused with a `NullPointerException` in both cases.
- **`kore-kheck` is the logging API of the Davils libraries.** The new module, `com.davils:kore-kheck` with the
  packages `com.davils.kore.kheck` and `com.davils.kore.kheck.record`, holds `Logger` with `Logger.None`, `LogLevel`,
  `LoggerName`, `Limits`, the inline calls `log`, `trace`, `debug`, `info`, `warn` and `error`, and the records
  `LogEvent`, `LogEventBuilder`, `LogFieldsBuilder`, `LogMarker` and `LogValue`. It depends on `kore-core` alone, so
  konfetti, kollect, knot, kontinuity and konnect can log without depending on kheck, whose engine depends on them;
  kheck becomes an implementation of this API. A disabled call checks `isEnabled` and allocates nothing, which a JVM
  test pins in a JVM of its own, started with `-XX:-DoEscapeAnalysis`, so the escape analysis of the JIT cannot hide
  an allocation. The logging of a call never throws: what exceeds `Limits` is left out and counted in
  `LogEvent.omitted`, as the new exception in `AGENTS.md` describes. An exception that the caller's own block
  throws is not caught and reaches the caller.
- **The code comes from kheck-api 2.0.0** and keeps its behaviour, with every declaration at `@since 3.2.0`:

  | kheck-api 2.0.0 | kore 3.2.0 |
  |---|---|
  | `com.davils.kheck.api.Logger`, `LogLevel`, `LoggerName`, `Limits` | `com.davils.kore.kheck.Logger`, `LogLevel`, `LoggerName`, `Limits` |
  | `com.davils.kheck.api.log`, `trace`, `debug`, `info`, `warn`, `error` | `com.davils.kore.kheck.log`, `trace`, `debug`, `info`, `warn`, `error` |
  | `com.davils.kheck.api.record.LogEvent`, `LogEventBuilder`, `LogFieldsBuilder`, `LogMarker`, `LogValue` | `com.davils.kore.kheck.record.LogEvent`, `LogEventBuilder`, `LogFieldsBuilder`, `LogMarker`, `LogValue` |
  | `com.davils.kheck.api.internal.orderedCopy` | `com.davils.kore.core.collection.orderedCopy` in `kore-core` |
  | `FrozenMap`, `FrozenSet`, `FrozenEntry` in `com.davils.kheck.api.internal` | internal `ReadOnlyMap`, `ReadOnlyEntries`, `ReadOnlyEntry`, `ReadOnlySet` in `com.davils.kore.core.collection` |
  | `platformNameOf` in `com.davils.kheck.api.internal.platform` | internal `platformNameOf` in `com.davils.kore.kheck` |

  `LoggerName.bounded`, the constructor of `LogFieldsBuilder`, `LogFieldsBuilder.omitted` and
  `LogFieldsBuilder.collected` stay `@DavilsInternal` for kheck and change only in a major version of Kore.
- **Some details differ from kheck-api 2.0.0.** Every `LogEvent` keeps the `Limits`, also one built with its
  constructor, which kheck-api took as it was given. The new `Limits.MAX_VALUES` of 8 192 bounds the values of an event
  in total, so a list that holds the same list many times over, which kheck-api copied value by value until the memory
  ran out, is cut after that many values; every part left out, a nested list or group cut at `Limits.MAX_DEPTH`
  included, is counted once. A list or group at `Limits.MAX_DEPTH` is now kept and only a deeper one becomes
  `LogValue.Null`, where kheck-api cut one level earlier. `LogEvent.omitted` stops at `Int.MAX_VALUE` instead of
  overflowing. The first value of a repeated field name is kept and the later one is counted, where kheck-api replaced
  the first one, so a later field cannot overwrite what was logged before it; no implementation in kheck relies on the
  replacement. A group that cannot be added, because its name is too long, taken or one too many, or a group nested in a
  group because the depth or the total is used up, counts one and its block never runs; a group at the top level is
  still accepted after the total is used up, and each field its block adds is counted. A group takes its name and its
  place among the fields before its block runs, so a block that reaches an outer builder can neither take that name nor
  push the fields beyond `Limits.MAX_FIELDS`, and `LogEventBuilder` applies the limits once more when it builds the
  event. Two events are equal only with the same cause, compared by identity, and the hash code of an event leaves the
  cause out, where kheck-api called `equals` and `hashCode` of the cause, which a throwable may override.
  `LogEvent.toString` and the `toString` of `LogValue.Entries` escape and quote the names of the fields, the markers and
  the type of the cause, which kheck-api showed as they were, so a hostile name could forge a line or the rest of an
  event through it, and the new `Limits.MAX_SHOWN_LENGTH` of 8 192 bounds the text: it ends with `…` where it was cut,
  and a list or group nested deeper than `Limits.MAX_DEPTH` is shown as `…`, so even a value whose parts are shared is
  shown in bounded time. `LogValue.Items` and `LogValue.Entries` keep their hash code once computed and compare it
  before their values, so a value whose parts are shared is hashed in time that grows with its distinct lists and
  groups, where kheck-api hashed it value by value. `LoggerName.of` and `LoggerName.bounded` document that two long
  names which share their first `MAX_NAME_LENGTH` code units merge into one logger. `LoggerName.child` refuses a name
  that would be too long before it builds it, and `LogMarker` checks the length of its name before it looks for a
  character that is not blank; both throw the same `IllegalArgumentException` as before.

### Changed

- **`immutableMap` and `immutableSet` on Wasm no longer hash entries.** Their copies are the same read-only views
  as `orderedCopy`, so a map whose keys equal their values is copied in linear time there as well. The order, the
  equality and the refusal of changes are unchanged.

## 3.1.0 - 2026-12-04

### Added

- **`Criticality` names how important work is when there is not enough capacity for all of it.** The enum in
  `com.davils.kore.core.concurrency` has four levels that compare by importance,
  `CriticalPlus > Critical > SheddablePlus > Sheddable`, each with a stable `token` (`critical-plus`, `critical`,
  `sheddable-plus`, `sheddable`) that a protocol carries and that is safe to show as it is. It is the shared vocabulary
  of admission and load shedding for the Davils libraries, so that a limiter, an API description and a service agree
  on one type instead of a copy each.
- **`Criticality.parseOrNull` reads a token from untrusted text and never throws.** It accepts only the exact
  lowercase token: another case, whitespace, invisible characters, Unicode look-alikes and the names of the constants
  are refused with `null`, and a text longer than the new `Limits.MAX_CRITICALITY_TEXT_LENGTH` of 16 code units is
  refused before a character of it is compared.
- **`Criticality.atMost` bounds a level by a ceiling.** A caller can lower the criticality of its work, but a level it
  asks for above the ceiling it is entitled to becomes that ceiling.

## 3.0.0 - 2026-12-03

### Removed

- **`contained` is removed; foreign code runs through `isolated` or `attempted`.** It threw every
  `CancellationException` on, and a cancellation that foreign code throws is mostly not the caller's own: thrown on,
  it ended the calling coroutine silently. Code that does not suspend runs through `isolated`, code that suspends
  through `attempted`; the compiler refuses a suspending block in `isolated`, whose block is `crossinline`. A `return`
  out of the block moves behind the call, such as `isolated { ... }.getOrElse { return ... }`. No use was left that
  neither of them covers.
- **The removal breaks the source everywhere and may break the binary on Wasm.** On the JVM, `contained` was
  inlined into the bytecode of its callers, which call only the `@PublishedApi` function `containedFailure`; it
  stays, so a JVM library compiled against an earlier Kore runs on 3.0.0 unchanged. A klib may keep the call of
  `contained` until the final Wasm binary is linked, so a library compiled against an earlier Kore that calls
  `contained` has to be built again with `isolated` or `attempted` before a Wasm application uses it with 3.0.0. The removal skips the deprecation cycle of
  at least one minor release that `AGENTS.md` asks for, by decision of the maintainer.

### Changed

- **The KDoc of `rethrowIfFatal`, `attempted`, `isolated` and `nextFraction` points to `isolated` and `attempted`.**
  `rethrowIfFatal` belongs where every cancellation is the caller's own, and the tests pin that `isolated` contains an
  `Error` of the code that threw it as it was thrown.

## 2.6.0 - 2026-12-03

### Added

- **`isolated` contains foreign code that cannot suspend, cancellations included.** It runs a block that the
  compiler keeps from suspending and returns a `Result` like `contained`, but a `CancellationException` the block
  throws becomes a failed result with an `IllegalStateException` that has a constant message and the cancellation as
  its cause. Code that does not suspend takes no part in the cancellation of a coroutine, so such a cancellation is
  always foreign, such as one from `Future.get()` on a cancelled future, `ChannelResult.getOrThrow()` or `runBlocking`
  around an expired `withTimeout`; thrown on, as `contained` does, it ends a calling coroutine silently. Observers,
  loggers, codecs, interceptors, converters and sources of entropy run through `isolated`, code that suspends through
  `attempted`. `contained` and `rethrowIfFatal` are unchanged, and their KDoc points to both.

### Fixed

- **A cancellation from a converter, a validation rule or the name of a value source no longer escapes a load.** It
  is reported as a conversion failure, a failed rule or an unavailable source, with an `IllegalStateException` whose
  cause is the cancellation, as a foreign cancellation from `ValueSource.read` already was. Thrown on, it ended the
  loading coroutine silently, as if it had been cancelled. Only an `InterruptedException`, a `VirtualMachineError`
  and a cancellation that `ValueSource.read` throws once the loading coroutine is cancelled escape a load.

## 2.5.2 - 2026-12-01

### Fixed

- **The KDoc of common code resolves on every target.** JVM types that `commonMain` cannot link, such as
  `VirtualMachineError`, `InterruptedException` and `Math.addExact`, are written as code instead of links, and the
  range and size rules link `ViolationCode.OUT_OF_RANGE` by its full name.

### Changed

- **The code is free of IDE inspection warnings.** Range checks use `in`, the next pre-release identifiers are built
  in one list, and the tests and the build scripts lose redundant suppressions, nullable types and SAM constructors.
  The API and the behaviour of `kore-core`, `kore-testing` and `kore-serialization` are unchanged from 2.5.1.

## 2.5.1 - 2026-12-01

### Changed

- **Built with Kreate 5.6.3 and Gradle 9.9.3.** The build tools are the newest released ones; the dependencies of
  the published modules are the same as in 2.5.0, and `kore-core`, `kore-testing` and `kore-serialization` are
  unchanged from it.
- **Knot, kontext and Kreate are bound to the internal API they use.** `AGENTS.md` lists Knot 1.2.0 with `guard`,
  pinned by `GuardTest`, kontext 1.1.0 with `OrderedMap` and `SafeText.quoted`, pinned by `OrderedMapTest` and
  `SafeTextTest`, and Kreate 5.6.3 with `WorkBudget`, pinned by `WorkBudgetTest`, all built against `kore-core`
  2.5.0, so they change only in a major version of Kore.
- **The pipeline runs on kotlin-workflow 1.1.4** and takes the distribution of Gradle with a longer timeout and three
  attempts.

## 2.5.0 - 2026-11-26

### Added

- **Random fractions.** `Entropy.nextFraction()` returns one of the 2^53 doubles from zero up to one, all equally
  likely, from one draw. konfetti, kollect and kontinuity each carried a copy of it.
- **The arithmetic of backoffs, for Davils libraries.** The new package `com.davils.kore.core.backoff` holds
  `grownDelay`, an exponential delay that never overflows and never exceeds its maximum, and the full, equal,
  proportional and decorrelated jitter that spread a delay by a random fraction, all `@DavilsInternal`. The public
  backoffs of konfetti and kontinuity and the export backoff of kollect compute their delays with them.
- **A guard for short critical sections, for Davils libraries.** `guard()` returns a `@DavilsInternal` `Guard`, a
  reentrant lock on the JVM and a direct call on Wasm, which replaces the copy in each of six modules.
- **Deadlines.** `Deadline.after(budget)` starts a budget of time on a monotonic source; `remaining`, `isExpired`,
  `within(timeout)` and `remainingLess(margin)` let the steps of a piece of work, such as the phases of a shutdown,
  share one end.
- **The names of the process variables.** `processVariableNames()` returns the sorted names of the environment
  without copying a single value, so a caller looks for a prefix and then reads only what it needs with
  `processVariable`. Knot reads the environment through it instead of a copy of the platform code.

## 2.4.1 - 2026-11-26

### Fixed

- **`processVariable` reads the hidden drive variables of Windows.** Names such as `=C:` are legal on Windows, so the
  function refuses only an empty name, one longer than `Limits.MAX_NAME_LENGTH` or one with NUL.
- **`processVariable` on Wasm reads only variables of the process.** Inherited properties such as `toString` are no
  longer returned as values.
- **Deterministic coverage of `kore-testing`.** The tests of `SafeToShow` and `TestClock` cover every branch with fixed
  cases instead of generated text.

## 2.4.0 - 2026-11-26

The pipeline of 2.4.0 failed and published nothing; 2.4.1 is the first release with these changes.

### Added

- **Secure entropy for every Davils library.** The new package `com.davils.kore.core.random` holds `Entropy`, a source
  of random bits of which only `nextLong` has to be written, with `nextInt(bound)` drawn by rejection without bias
  and `nextBytes(count)` bounded by the new `Limits.MAX_ENTROPY_BYTES`, and `SecureEntropy`, the cryptographically
  secure generator of the platform: `SecureRandom` on the JVM and `crypto.getRandomValues` on Wasm. `shuffled(entropy)`
  shuffles by Fisher and Yates. konfetti, kollect, kontinuity and kiro use it instead of the random bits of version 4
  UUIDs that each of them copied.
- **Converters for data sizes and UUIDs.** `Converters.dataSize(min, max)` reads a `DataSize` within bounds and
  `Converters.uuid` a `Uuid` of version 4 or 7, both with constant reasons that never repeat the input, so the
  environment reads of Knot and the parameters of every application read them typed.
- **A single variable of the process.** `processVariable(name)` reads one environment variable without copying the
  environment and refuses an empty or overlong name or one with NUL; Konnect reads the host through it.

### Changed

- **Version 7 identifiers draw from `SecureEntropy`.** The internal randomness of the monotonic generator is replaced
  by the public one; the identifiers are unchanged.

## 2.3.2 - 2026-11-20

### Changed

- **konfetti is bound to the internal API it uses.** `AGENTS.md` lists konfetti 1.0.0, built against `kore-core`
  2.3.1, with `SafeText.text` and `SafeText.REDACTED`, pinned by `SafeTextTest`, and `OrderedMap`, pinned by
  `OrderedMapTest`, so they change only in a major version of Kore. `kore-core`, `kore-testing` and
  `kore-serialization` are unchanged from 2.3.1.

## 2.3.1 - 2026-11-20

### Fixed

- **`kore-serialization` is published completely.** The upload of 2.3.0 stopped on a conflict of the repository in the
  middle of the root publication of `kore-serialization`, so its `2.3.0` cannot be resolved. 2.3.1 publishes all three
  modules again; `kore-core`, `kore-testing` and `kore-serialization` are unchanged from 2.3.0.

## 2.3.0 - 2026-11-20

### Added

- **URI references of RFC 3986 for the libraries of Davils.** The `@DavilsInternal` class `UriReference` in the new
  package `com.davils.kore.core.uri` reads a URI or a relative reference with `parseOrNull`, which splits it as
  Appendix B of RFC 3986 does, checks every component against the grammar of section 3, IPv6 and IPvFuture literals
  included, and returns `null` for anything else, so it never throws on input. `resolve` gives the target of a
  reference against a base by the strict algorithm of section 5.2, dot segments removed as section 5.2.4 describes, and
  `normalize` applies the syntax-based normalization of section 6.2.2: the case of the scheme and the host, the case and
  the decoding of percent-encoded octets and the dot segments. `isAbsolute` tells a URI from a relative reference and
  `toString` recomposes the reference by section 5.3, so it reads back to an equal reference. Every function works in
  time linear in its input, however many dot segments a path holds, and the new `Limits.MAX_URI_REFERENCE_LENGTH`
  bounds the text that is read as well as every target of `resolve`.

## 2.2.0 - 2026-11-20

### Added

- **A hash-free ordered index for the libraries of Davils.** The `@DavilsInternal` class `OrderedIndex` in
  `com.davils.kore.core.collection` hands out an ordinal for every distinct key in the order the keys first came and
  finds keys by comparison in a balanced tree, never by hash code, so keys an attacker chose to collide cannot make
  lookups slow on the JVM or on Wasm. `OrderedMap` and `OrderedSet` build on it: they list their entries in the order
  the keys first came, and a removed key that comes back keeps its first place.
- **A work budget for the libraries of Davils.** The `@DavilsInternal` class `WorkBudget` in the new package
  `com.davils.kore.core.budget` counts the steps of one piece of work, such as a query, a diff or a merge, against a
  maximum. `charge` throws a `WorkLimitException` that names the limit, escaped, and its maximum, but nothing of the
  input; `tryCharge` reports the excess instead. A budget fails closed: once a charge fails, every later one fails,
  and the sum of the steps never overflows.
- **The shortest decimal of a double for the libraries of Davils.** The `@DavilsInternal` class `ShortestDecimal` in
  `com.davils.kore.core` gives the decimal with the fewest significant digits that reads back as a finite double, as a
  sign, digits and an exponent, with the same result on the JVM and on Wasm. Where Java writes two digits although
  one reads back, such as `4.9E-324`, it gives the one digit that JavaScript writes. `toString` writes it with an
  exponent and `toPlainString` without one; both read back through `parseDecimalOrNull`.

## 2.1.1 - 2026-11-19

### Fixed

- **`kore-serialization` is published.** The release of 2.1.0 uploaded `kore-core` and `kore-testing` only, because
  the pipeline did not list the publications of the new module. 2.1.1 publishes all three modules; `kore-core` and
  `kore-testing` are unchanged from 2.1.0.

## 2.1.0 - 2026-11-19

### Added

- **`SafeText` for the libraries of Davils.** The `@DavilsInternal` object `SafeText` in
  `com.davils.kore.core.text` shows untrusted text escaped and shortened, exactly like the messages of Kore, so a
  library built on Kore escapes text at its sinks without a copy of the sanitizer. A caller can ask for at most
  `Limits.MAX_MESSAGE_LENGTH` code units, and `isSafe` refuses every value outside the range of code points.
- **`parseDecimalOrNull` for the libraries of Davils.** The `@DavilsInternal` function in `com.davils.kore.core`
  reads an ASCII decimal number to the nearest double with the same result on the JVM and on Wasm, where it reads
  through `Number` of JavaScript, and returns `null` for any other text, for text longer than the new
  `Limits.MAX_DECIMAL_TEXT_LENGTH` and for a value too large for a double.
- **Hostile text for the tests of code built on Kore.** `kore-testing` publishes `HostileFragments`, the pieces of
  text an attacker could send, and `unsafeCodePointsIn` and `isSafeToShow`, which judge what a renderer shows by
  their own list of invisible code points and surrogates and by the Unicode categories of the platform. The lone
  surrogates are values rather than constants, because the metadata of a Kotlin library would turn a constant into
  `U+FFFD` on Wasm.
- **Containment of foreign code.** `contained` and `attempted` in `com.davils.kore.core.failure` run a block and
  return its result or its throwable as a `Result`, like `runCatching`, but pass on what no caller may contain: a
  `CancellationException` and, on the JVM, a `VirtualMachineError` and an `InterruptedException`, the latter after
  setting the interrupt flag again. Every other `Error` is contained. `attempted` runs in a coroutine and passes on
  only the cancellation of its own caller; a cancellation from anywhere else becomes an `IllegalStateException` with
  it as the cause, so it cannot end the caller silently. `rethrowIfFatal` applies the same rule to a throwable.
- **`Outcome` for results with a typed failure.** The sealed interface `Outcome` in `com.davils.kore.core.outcome`
  is either a `Success` with a value or a `Failure` with a failure of any type, such as a sealed type of reasons, so
  an operation that can fail in known ways no longer needs a `Throwable` for them. It has exactly two kinds, which a
  `when` covers without `else`, and covariant type parameters. `map`, `mapFailure`, `flatMap`, `recover`, `fold`,
  `onSuccess`, `onFailure`, `getOrElse`, `getOrNull`, `failureOrNull` and `getOrThrow` work on it, and
  `Result.toOutcome` converts a `Result`. Its `toString` escapes the value and the failure.
- **Duplicates and unchangeable copies of collections.** `duplicates`, `duplicatesBy` and `firstDuplicateOrNull` in
  `com.davils.kore.core.collection` find the elements or keys that occur more than once, in the order of their second
  occurrence and in linear time. The `@DavilsInternal` functions `immutableList`, `immutableSet` and `immutableMap`
  give the Davils libraries the copies Kore stores its own public collections in, which no caller can change through
  a cast, and `kore-testing` uses them instead of a copy of its own.
- **Close matches for unknown text.** `editDistance`, `closestMatch` and `closeMatches` in
  `com.davils.kore.core.text` measure the Levenshtein distance between two texts by code points, stopping once a
  limit is passed, and suggest the candidates closest to a token for a hint such as "did you mean `--port`?". By
  default a token may be off by one edit for every three characters, at most three; `ignoreCase` folds ASCII letters
  only, so the result is the same on every platform and in every locale. The new `Limits.MAX_EDIT_DISTANCE_LENGTH`
  and `Limits.MAX_SUGGESTION_TOKEN_LENGTH` bound the work of a comparison. The suggestions of `Parameters` come from
  `closestMatch` now.
- **Rules for names without regular expressions.** `NameRule` in `com.davils.kore.core.naming` checks names and
  identifiers in one pass that grows linearly with the text, with the same result on the JVM and on Wasm and
  without the risk of a regular expression that backtracks or overflows the stack. `KEBAB`, `DOTTED`, `QUALIFIED`
  and `STRICT_KEBAB` accept exactly what `[a-z][a-z0-9-]*` and its dotted, qualified and strict variants accept;
  `nameRule { }` builds any other rule from its start, word and part separators, least number of parts, strictness
  and longest length, at most the new `Limits.MAX_NAME_LENGTH`. `requireValid` refuses a text with a message that
  escapes it and says why, for the `init` block of an identifier type.
- **Line breaks.** The enum `LineBreak` in `com.davils.kore.core.text` names the line feed, the carriage return
  followed by a line feed and the carriage return alone, the three breaks of `LineMap`. `LineBreak.firstIn` finds the
  break a text uses, and `withLineBreaks` writes every break of a text as one of them, idempotently and only for text
  of at most `Limits.MAX_LINE_MAP_LENGTH` characters.
- **Diagnostics of text.** `Diagnostic` in `com.davils.kore.core.text.diagnostic` is a problem a parser found at a
  range of its input, with a `ViolationCode`, a `Severity` and a message, and `renderDiagnostics` shows a list of them
  with the line and column of each, errors before warnings and each group by position, at most
  `Limits.MAX_RENDERED_VIOLATIONS` per group. The subject and every message are escaped, so a report of hostile input
  is safe to log.
- **Strict integers for the libraries of Davils.** The `@DavilsInternal` functions `parseIntOrNull` and
  `parseLongOrNull` in `com.davils.kore.core` read an optional `-` and ASCII digits only, and return `null` for
  everything `String.toIntOrNull` would also accept, such as a leading `+` or the digits of other scripts, for text
  longer than `Limits.MAX_NUMERIC_TEXT_LENGTH` and, if asked, for leading zeros.
- **`ValidationScope.reject`.** It reports an error like `fail` and returns `null`, so a validation that reads a value
  can refuse it in the same expression, such as `text.toIntOrNull() ?: reject(Server::port, "must be a number")`.
- **Rules for validations.** `positive` and `nonNegative` for `Int`, `Long` and `Duration`, `atLeast`, `atMost` and
  `inRange` for any `Comparable`, `notBlank`, `maxLength`, `notEmpty` and `unique` in
  `com.davils.kore.core.validation` report the common problems of a validated value in one call each. They use the
  new codes `ViolationCode.OUT_OF_RANGE` and `ViolationCode.TOO_LONG`, `REQUIRED` and `DUPLICATE`, name the bounds
  but never the value, so they may check a secret, and refuse an infinite duration where a positive one is required.
  `unique` reports every later duplicate at its position with the position of the first.
- **Names inside a validation.** `ValidationScope.name` checks a text against a `NameRule` and reports a violation
  with the code `NameViolationCodes.INVALID_NAME` and the reason instead of throwing; the message never quotes the
  text.
- **Data sizes from text.** `DataSize.parse` and `DataSize.parseOrNull` read sizes such as `64 MiB` or `512KiB` in
  the binary units from `B` to `EiB`, read back every text `DataSize.toString` returns, and refuse decimal units
  such as `GB`, abbreviations and units in another case rather than guess whether `1 GB` means 10^9 or 2^30 bytes.
  Text longer than the new `Limits.MAX_DATA_SIZE_TEXT_LENGTH` is refused before it is read, and a size beyond
  `Long.MAX_VALUE` bytes without overflowing. `ValidationScope.dataSize` reads a size inside a validation with the
  code `SizeViolationCodes.INVALID_SIZE`, and `ValidationScope.positive` checks a size. `DataSize` also gains
  `TEBIBYTE`, `PEBIBYTE` and `EXBIBYTE`, division by a count and by another size, `Int.tebibytes` and the checked
  extensions `kibibytes` to `tebibytes` on `Long`.
- **Once, admission and single flight.** `OnceFlag` in `com.davils.kore.core.concurrency` lets exactly one of any
  number of threads claim an action, such as closing a resource. The `@DavilsExperimental` `AdmissionGate` admits work
  with a `Permit` while open, stops admitting on `drain` or `close` and lets `awaitIdle` wait until the admitted work is
  done; state and count change in one atomic step, so no work is admitted after `drain` has returned. The
  `@DavilsExperimental` `SingleFlight` shares one execution of a block among concurrent callers of the same key: the
  leader runs it in its own coroutine, every waiting caller gets the same result or exception, nothing is cached, and
  a cancelled leader hands over to a waiting caller instead of cancelling it. Neither keeps a scope, thread or timer
  of its own.
- **Clocks for tests.** `kore-testing` publishes `TestClock`, a `Clock` that stands still until a test advances it,
  with a monotonic `timeSource` that moves with it, and `TimeSource.asClock`, which turns any time source, such as the
  virtual time of a coroutine test, into a clock.
- **Case styles.** The `@DavilsExperimental` function `words` in `com.davils.kore.core.naming` splits a name such as
  `HTTPServerError2` into its lower-case words, and `toCase` writes a name in `CaseStyle.Camel`, `Pascal`, `Kebab`,
  `Snake`, `ScreamingSnake` or `Words`. Only ASCII letters change case, so the result is the same in every locale,
  and text longer than the new `Limits.MAX_WORDS_TEXT_LENGTH` is refused.
- **The process environment with masked values.** `processEnvironment` in `com.davils.kore.core` returns the
  environment variables of the process, from `System.getenv` on the JVM and `process.env` under Node.js, as an
  unchangeable snapshot whose `toString`, and that of each entry, shows the names but `****` for every value, so a
  logged environment no longer reveals its secrets. `Parameters.load` reads it by default.
- **The host platform for the libraries of Davils.** The `@DavilsInternal` class `HostPlatform` in
  `com.davils.kore.core.platform`, on the JVM only, reads `os.name` and `os.arch` into an `OperatingSystem` and an
  `Architecture` with their common aliases and a classifier such as `linux-x64`, for choosing a native library. An
  unknown or malformed name gives `null`, so an unknown host is refused instead of guessed.
- **Text from bytes.** The `@DavilsExperimental` function `decodeText` in `com.davils.kore.core.text.encoding`
  reads bytes in UTF-8, UTF-16 or UTF-32 of either byte order, detected by `TextEncoding.detect` from a byte order
  mark or the zero bytes of a first ASCII character, as YAML and XML do. Its own strict decoders give the same result
  on every platform and refuse overlong sequences, encoded or unpaired surrogates, values beyond U+10FFFF and
  truncated characters with a `DecodingFailure` that names the offset and never the bytes. More than the new
  `Limits.MAX_DECODED_TEXT_BYTES` are refused before any is read.
- **`kore-serialization`.** A new module, `com.davils:kore-serialization`, holds serializers of kotlinx-serialization
  for the values of Kore: `DurationSerializer` writes durations as Kotlin does, such as `1h 30m`, instead of ISO-8601
  and refuses infinite ones, and `DataSizeSerializer`, `SemanticVersionSerializer`, `SemanticVersionRangeSerializer`,
  `UuidSerializer`, `UuidV4Serializer`, `UuidV7Serializer` and `ViolationCodeSerializer` write their values as text
  and read them strictly. `coreSerializers` registers all of them as contextual serializers. `TextSerializer` lets a
  library serialize its own identifiers the same way: it bounds the length of a text before reading it and names a
  refused text escaped in its message, or `****` for a sensitive one. The module depends on
  `kotlinx-serialization-core` 1.13.0.

### Changed

- **A value source no longer ends a load with a cancellation that is not the caller's.** A
  `CancellationException` that `ValueSource.read` throws while the loading coroutine is still active, such as one
  from an expired `withTimeout` inside the source, is reported as `ParameterViolation.SourceUnavailable` with an
  `IllegalStateException` as the cause. Before, it ended the load as if the caller had been cancelled, and no
  handler saw the failure. The cancellation of the caller itself still escapes unchanged.

## 2.0.0 - 2026-11-18

### Added

- **A `wasmJs` target.** `kore-core` and `kore-testing` are Kotlin Multiplatform libraries for the JVM and for
  WebAssembly in a JavaScript host. Everything that does not need the JDK is common code, and the same tests run on
  both targets, under Node.js on Wasm. On Wasm, the escaping of untrusted text reads the Unicode categories of the
  JavaScript engine, random bits come from `crypto.getRandomValues`, and `Parameters.load` reads `process.env` under
  Node.js and no environment in a browser.

### Changed

- **Breaking: the JVM-only members became extension functions of the JVM.** `Converters.uri`, `Converters.path` and
  `Converters.file` are extensions in `com.davils.kore.core.arguments.conversion`, `Uuid.toJavaUuid` and
  `Uuid.fromJavaUuid` extensions in `com.davils.kore.core.identity`. Kotlin code imports them; Java code calls them
  on `JvmConvertersKt` and `JavaUuidsKt`. They, `blocking` and `NativeLibrary` exist on the JVM only.
- **Breaking: Maven builds depend on `kore-core-jvm` and `kore-testing-jvm`.** `com.davils:kore-core` and
  `com.davils:kore-testing` are the multiplatform publications now, from which Gradle picks the JVM or the Wasm
  variant.
- **`RedactedException` no longer disables suppression.** It still has no cause, no suppressed exception when Kore
  creates it and, on the JVM, no stack trace.

## 1.0.3 - 2026-11-18

### Changed

- **Built with Kreate 5.2.0.** The Kotest Gradle plugin that Kreate now brings comes from the Gradle Plugin Portal,
  like `kotlinx-benchmark-plugin`, and KSP is verified by the signature of its Google release key.

## 1.0.2 - 2026-11-17

The first published version of Kore. It holds the code and the API of 1.0.0 and 1.0.1, which were tagged but
never published: the Windows check of 1.0.0 failed while Kreate 5.0.0 installed Trivy for several scans at once,
and the release guard of 1.0.1 could not see `origin/main` in the shallow checkout of the publish job.

### Changed

- **Released through the current pipeline of kotlin-workflow**, whose publish job checks out the whole history.

## 1.0.1 - 2026-11-17

Tagged but never published.

### Changed

- **Built with Kreate 5.0.2**, which installs Trivy once when parallel tasks find its cache empty and runs one
  Trivy scan at a time.

## 1.0.0 - 2026-11-17

The first version of Kore: the core building blocks of Davils as an open source library under the Apache License
2.0, built with Kreate 5.0.0 and published to `https://repo.davils.com`. The code comes from the core of an
internal Davils project and was hardened for use with untrusted input on the way.

### Added

- **`kore-core`** with semantic versions and npm-style ranges, UUIDs of version 4 and 7, validation with paths and
  stable violation codes, text positions, ranges, edits and snippets, command line and environment parameters with
  converters, groups and masking, principals with roles, tenants, attributes and delegation, data sizes, the
  architecture contracts and the annotations `DavilsInternal`, `DavilsExperimental`, `DavilsDsl`, `DavilsGenerated`
  and `DavilsPlatformBinding`.
- **`kore-testing`** with a deterministic UUID generator of version 7 and marked text for tests, kept out of
  `kore-core` so test helpers never reach a production class path.
- **`Limits`**, the documented upper bounds every entry point enforces before it does work that grows with its
  input.
- **A Java module** `com.davils.kore.core` that exports only packages with public API; `kore-testing` carries
  `Automatic-Module-Name: com.davils.kore.testing`.
- **`withPrincipal(principal, replacing = false) { }`**, the supported way to put a principal into the coroutine
  context; it refuses to replace a different principal unless asked to.
- **`ParameterLimits`**, `unknownNames`, the path requirements `Within(base)` and `NoSymlinks`, and the
  converters `uri(schemes, requireAbsolute, allowUserInfo)` and `duration(min, max)` with safe defaults.
- **`Principal.sameTenantAs`**, `SemanticVersion.isSamePrecedence` and `DataSize.times`.
- **`ValidatingBuilder.checkOpen()`**, which a builder calls first in every setter, so a change after its
  evaluation fails instead of being lost.

### Security

- **Untrusted text is escaped wherever it is shown.** Reports, violations, exception messages, usage texts,
  snippets and every `toString` escape control, format and separator characters, bidirectional overrides and lone
  surrogates and bound their length, so input can neither forge log lines nor control a terminal.
- **Sensitive values never leak.** A sensitive parameter has constant reasons, a redacted cause and no public
  detail; masks are always `****` and reveal neither length, count nor absence; userinfo of a URI is masked; a
  sensitive value on the command line raises a warning.
- **Input is bounded.** Arguments, values, versions, ranges, UUIDs, violations, nesting, principals, line maps and
  snippets are checked against `Limits` before any work; parsers are iterative and linear.
- **Converters are strict.** Numbers are ASCII only, doubles finite, durations finite and non-negative, enums and
  choices match ASCII case only, URIs default to absolute `https` without userinfo, and paths are checked lexically
  before any file system access.
- **Authorization fails closed.** `hasAllRoles` needs at least one role, delegation stays within a tenant and
  refuses cycles, attributes are sensitive by default and a principal shows only its id and kind.
- **Version ranges are exact.** Membership states its pre-release policy (`contains(version, policy)`, `SameCoreOnly`
  by default), the `in` operator is gone, and alternatives that name different pre-releases are no longer merged.
- **Concurrency is safe.** `blocking()` uses an explicit state machine, so a finished call is never cancelled and
  a failure never looks like a cancellation; UUIDs of version 7 are monotonic and use a `SecureRandom`.
- **Public collections are immutable**, even after a cast; public data classes are gone from the binary API.
- **Nothing secret is kept anywhere.** A violation about a sensitive parameter decides in its constructor what it
  keeps, so neither a field nor a getter, internal ones included, holds the secret or the words of a rule about it.
- **URIs name their host.** `uri()` refuses an `http`, `https`, `ws`, `wss` or `ftp` URI without an authority after
  `//`, such as `https:user:pass@host`, which browsers would read as one with credentials; shown values mask
  everything up to the last `@` after a scheme.
- **The lexer is bounded too.** No parameter keeps more occurrences than `maxValuesPerParameter` allows while the
  command line is read, so a bundle of short flags cannot exhaust the memory before the limit applies.
- **Foreign code stays contained.** Every `Error` of a converter, rule or source other than a `VirtualMachineError`
  is reported as a violation, and the name of a source is read through the same containment.
- **Invisible characters are escaped and refused.** Default-ignorable fillers and joiners such as U+3164 are shown
  as escapes, a leading combining mark cannot change the text before it, and principals refuse all of them.
- **Implementation details are not exported.** The sanitizer, the context element of principals and the monotonic
  UUID generator live in packages the Java module does not export.
