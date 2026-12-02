# track-manager

A small Java 17 service that keeps a live picture of moving tracks. A simulated
sensor publishes position reports onto a message bus. A thread-safe store keeps
the newest report for each track and drops tracks that go quiet.

I'm using this project to learn Java, coming from C# and .NET. It is shaped
like the core of a command-and-control system: concurrent message handling,
XML configuration, unit tests, and a CI build on Linux.

```
 config.xml ──► ConfigLoader ──► TrackSimulator ──publish──► MessageBus ──► TrackStore ──► console picture
                                 (scheduled thread)          (one delivery    (ConcurrentHashMap,
                                                              thread)          newest report wins)
```

## Run it

Requires JDK 17 or newer. The Gradle wrapper downloads Gradle itself.

```bash
./gradlew build                          # compile, run all tests
./gradlew run --args="--seconds 5"       # run the simulator for 5 seconds
./gradlew run --args="--config my.xml"   # use your own config
```

On Windows use `gradlew.bat`. If `java -version` shows 1.8, point `JAVA_HOME`
at a JDK 17 first.

With Docker:

```bash
docker build -t track-manager .
docker run --rm track-manager --seconds 5
```

## Layout

| Package  | What it holds |
|----------|---------------|
| `model`  | `Track` and `Position` records, validated on construction |
| `bus`    | `MessageBus` interface and an in-memory version with one delivery thread |
| `store`  | `TrackStore`: concurrent map, out-of-order reports ignored, stale tracks dropped |
| `config` | XML config loader using the JDK DOM parser, hardened against XXE |
| `sim`    | `TrackSimulator`: dead-reckoning stand-in for a sensor |

## C# to Java cheat sheet

| C# / .NET | Java |
|-----------|------|
| `record` | `record` (accessors are `x()`, not `X` or `getX()`) |
| `Action<T>`, `Func<T,R>` | `Consumer<T>`, `Function<T,R>` |
| LINQ | Streams: `list.stream().filter(...).map(...).toList()` |
| `ConcurrentDictionary` | `ConcurrentHashMap` |
| `Task`, thread pool | `ExecutorService`, `CompletableFuture` |
| `using` | try-with-resources on an `AutoCloseable` |
| `T?` / null checks | `Optional<T>` for return values |
| NuGet + MSBuild | Maven Central + Gradle |
| xUnit `[Fact]` | JUnit 5 `@Test` |
| (nothing) | Checked exceptions: callers must catch or declare `throws` |
| Generics kept at runtime | Generics erased at runtime (no `typeof(T)`) |

## Learning roadmap

Each milestone adds one Java skill. Write the test first.

1. **Read and run.** Run the tests, run the app, and step through `App.run`
   in a debugger (IntelliJ IDEA Community or VS Code with the Java extension pack).
2. **Classification.** Add an `enum Identity { FRIEND, HOSTILE, UNKNOWN }` to
   `Track`, read it from the XML (default `UNKNOWN`), and show it in the
   console picture. Practice: enums, switch expressions, test updates.
3. **Injectable clock.** Pass a `java.time.Clock` into the store and the
   scheduler wiring, then test stale-track dropping with `Clock.fixed(...)`
   instead of real time.
4. **Track events.** Publish `TrackCreated`, `TrackUpdated` and `TrackDropped`
   events on a second bus. Model them as a `sealed interface` with record
   implementations and handle them with pattern-matching `switch`.
5. **Better geometry.** Replace the flat-earth math in `TrackSimulator` with a
   great-circle formula. Handle the date line and the poles, and add tests for both.
6. **Over the network.** Add a `UdpMessageBus` that sends reports as JSON or
   binary between two processes on the same machine. Run a sensor process and
   a store process in separate terminals, then in two Docker containers.
7. **Persistence.** Record every report to SQLite through JDBC and add a
   `--replay` mode that plays a recorded session back through the bus.
8. **Linux operations.** Add a Bash script that builds the image, starts both
   containers, tails their logs, and exits non-zero if either one fails.

## CI

GitHub Actions on `ubuntu-latest` builds the code, runs the tests, runs the app
for 3 seconds, and builds the Docker image on every push and pull request.
