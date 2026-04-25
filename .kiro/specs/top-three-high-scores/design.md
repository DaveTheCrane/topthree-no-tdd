# Design Document: Top Three High Scores

## Overview

A self-contained Java application that reads a weekly batch-produced CSV file, parses each row into a typed `GameRecord`, aggregates scores per player across all games, and returns the top-three players by total score — including all tied players at a boundary rank.

The solution uses only the Java standard library (no external CSV libraries, no third-party dependencies). Each development step is committed individually to a local git repository.

**Build tool: Maven**
Rationale: Maven's `pom.xml` convention-over-configuration model is well-understood, produces a reproducible build with zero plugins beyond the standard lifecycle, and the `maven-surefire-plugin` runs JUnit 5 property tests out of the box. Gradle would also work, but Maven's explicit dependency scope (`test`) makes the "no external runtime dependencies" constraint visually obvious and easy to audit.

---

## Architecture

The application is structured as three layers with no circular dependencies:

```
┌─────────────────────────────────────────────┐
│                  Main / CLI                  │  (entry point, wires components)
└────────────────────┬────────────────────────┘
                     │
          ┌──────────▼──────────┐
          │     CsvParser       │  (parsing layer)
          └──────────┬──────────┘
                     │  List<GameRecord>
          ┌──────────▼──────────┐
          │     Leaderboard     │  (aggregation + ranking layer)
          └──────────┬──────────┘
                     │  List<RankedEntry>
          ┌──────────▼──────────┐
          │   Result / Output   │  (display / return value)
          └─────────────────────┘
```

Data flows in one direction: raw CSV lines → `GameRecord` objects → `Leaderboard` aggregation → `List<RankedEntry>`.

### Git Commit Strategy

Each of the following steps is committed individually to `main`:

1. Project scaffold (`pom.xml`, package structure, empty `Main`)
2. Domain model value objects (`Player`, `Game`, `Score`, `GameRecord`, `RankedEntry`, `Leaderboard` skeleton)
3. `CsvParser` implementation + unit tests
4. `Leaderboard` aggregation implementation + unit tests
5. `Leaderboard` top-three / tie-surfacing implementation + unit tests
6. Property-based tests (round-trip, aggregation, tie detection)
7. Integration wiring in `Main` + end-to-end smoke test

---

## Components and Interfaces

### CsvParser

Responsible for converting raw CSV lines into `GameRecord` objects.

```java
public final class CsvParser {

    /**
     * Parses a list of raw CSV lines into GameRecord objects.
     * Skips the first line if it does not match the player-ID pattern (header detection).
     *
     * @param lines raw CSV lines (must not be null)
     * @return immutable list of GameRecord objects
     * @throws IllegalArgumentException on malformed lines, invalid field types,
     *                                  out-of-range scores, or duplicate (playerId, gameId) pairs
     */
    public List<GameRecord> parse(List<String> lines) { ... }

    /** Formats a GameRecord back to a canonical comma-separated string. */
    public String format(GameRecord record) { ... }

    // ── private helpers ──────────────────────────────────────────────────────
    private String[] splitFields(String line) { ... }   // splits on ',' — stdlib only
    private boolean isHeaderLine(String line) { ... }   // checks first field against ID pattern
    private GameRecord parseLine(String line, int lineNumber) { ... }
}
```

Header detection rule: the first line is treated as a header if its first comma-separated field does **not** match the player-ID pattern `[A-Z0-9]+-[0-9]+` (e.g. `AB1234-7643`). This is a heuristic that covers the common case of a descriptive header row.

### Leaderboard

Responsible for aggregating scores and computing the ranked top-three result.

```java
public final class Leaderboard {

    /**
     * Builds a Leaderboard from a list of GameRecord objects.
     * Aggregates scores by player ID; retains display name from first occurrence.
     */
    public static Leaderboard from(List<GameRecord> records) { ... }

    /**
     * Returns the top-three ranked players, including all tied players at a boundary rank.
     * Result is ordered by descending total score; index 0 = first place.
     */
    public List<RankedEntry> topThree() { ... }

    // ── private ──────────────────────────────────────────────────────────────
    private final Map<String, PlayerAggregate> aggregates; // keyed by player ID
}
```

### Main (entry point)

```java
public final class Main {
    public static void main(String[] args) throws IOException {
        List<String> lines = Files.readAllLines(Path.of(args[0]));
        List<GameRecord> records = new CsvParser().parse(lines);
        List<RankedEntry> winners = Leaderboard.from(records).topThree();
        winners.forEach(System.out::println);
    }
}
```

---

## Data Models

### Player

```java
public record Player(String id, String displayName) {}
```

- `id`: unique player identifier (e.g. `AB1234-7643`)
- `displayName`: online handle (e.g. `BigDaveTheViking`)

### Game

```java
public record Game(String id, String displayName) {}
```

- `id`: unique game identifier (e.g. `G-134`)
- `displayName`: human-readable title

### Score

```java
public record Score(int value) {
    public Score {
        if (value < 1 || value > 100)
            throw new IllegalArgumentException("Score out of range [1,100]: " + value);
    }
}
```

Invariant: `1 ≤ value ≤ 100` enforced at construction time.

### GameRecord

```java
public record GameRecord(Player player, Game game, int hoursPlayed, Score score) {}
```

One row of the CSV file: one player's score for one game in a given week.

### RankedEntry

```java
public record RankedEntry(Player player, int totalScore, int rank, boolean isTied) {}
```

- `rank`: 1-based position (1 = first place)
- `isTied`: `true` when at least one other entry shares the same `totalScore` at the same `rank`

### Leaderboard (internal aggregate)

```java
// Internal helper — not part of the public API
record PlayerAggregate(Player player, int totalScore) {}
```

The `Leaderboard` class maintains a `LinkedHashMap<String, PlayerAggregate>` (keyed by player ID) to preserve insertion order for display-name retention (first-occurrence rule).

---

## Correctness Properties

*A property is a characteristic or behavior that should hold true across all valid executions of a system — essentially, a formal statement about what the system should do. Properties serve as the bridge between human-readable specifications and machine-verifiable correctness guarantees.*


### Property 1: Round-Trip Parsing

*For any* valid `GameRecord`, formatting it to a comma-separated string with `CsvParser.format()` and then re-parsing that string with `CsvParser.parse()` shall produce a `GameRecord` that is equal to the original.

**Validates: Requirements 1.1, 1.2, 4.1**

---

### Property 2: Wrong Field Count Throws

*For any* CSV line whose comma-separated field count is not exactly six, calling `CsvParser.parse()` shall throw an `IllegalArgumentException`.

**Validates: Requirements 1.3**

---

### Property 3: Non-Integer or Out-of-Range Field Throws

*For any* CSV line that is otherwise well-formed (six fields, valid player/game IDs) but whose hours-played or score field is not a valid integer, or whose score integer is outside the range [1, 100], calling `CsvParser.parse()` shall throw an `IllegalArgumentException`.

Edge cases covered: score = 0, score = 101, score = Integer.MIN_VALUE, non-numeric strings.

**Validates: Requirements 1.4, 1.5**

---

### Property 4: Duplicate (playerId, gameId) Throws

*For any* list of valid CSV lines that contains two or more lines sharing the same player ID and game ID combination, calling `CsvParser.parse()` shall throw an `IllegalArgumentException`.

**Validates: Requirements 1.6**

---

### Property 5: Aggregation Sum Invariant

*For any* list of `GameRecord` objects, the `totalScore` stored in the `Leaderboard` for each player ID shall equal the arithmetic sum of the `score.value()` fields across all records with that player ID.

**Validates: Requirements 2.1**

---

### Property 6: First-Occurrence Display Name

*For any* list of `GameRecord` objects where a player ID appears more than once with differing display names, the `player.displayName()` in the corresponding `RankedEntry` shall equal the display name from the first record in the list that carries that player ID.

**Validates: Requirements 2.2**

---

### Property 7: Result Is Ordered by Descending Total Score

*For any* `Leaderboard`, the `List<RankedEntry>` returned by `topThree()` shall be sorted in non-increasing order of `totalScore` — that is, for every adjacent pair of entries at indices `i` and `i+1`, `entries.get(i).totalScore() >= entries.get(i+1).totalScore()`.

Edge case: leaderboard with fewer than three players returns all players in descending order.

**Validates: Requirements 3.1, 3.2, 3.6**

---

### Property 8: Tie Inclusion and isTied Flag Correctness

*For any* `Leaderboard` where two or more players share the same total score at a rank boundary, `topThree()` shall include all such tied players in the result, and the `isTied` flag on every `RankedEntry` shall be `true` if and only if at least one other entry in the result shares the same `totalScore` and `rank`.

**Validates: Requirements 3.3, 3.4**

---

### Property 9: Whitespace Preservation

*For any* CSV line whose field values contain leading or trailing whitespace, the `GameRecord` produced by `CsvParser.parse()` shall preserve that whitespace exactly — the parser shall not silently strip it unless trimming is explicitly requested.

**Validates: Requirements 4.2**

---

## Error Handling

| Condition | Component | Exception | Message format |
|---|---|---|---|
| Field count ≠ 6 | `CsvParser` | `IllegalArgumentException` | `"Malformed line (expected 6 fields, got N): <line>"` |
| Non-integer hours or score | `CsvParser` | `IllegalArgumentException` | `"Invalid integer in field '<fieldName>' on line: <line>"` |
| Score outside [1, 100] | `CsvParser` / `Score` constructor | `IllegalArgumentException` | `"Score out of range [1,100]: <value>"` |
| Duplicate (playerId, gameId) | `CsvParser` | `IllegalArgumentException` | `"Duplicate (playerId, gameId) pair: (<id>, <gameId>)"` |
| Null input list | `CsvParser` | `NullPointerException` | (standard JDK message) |
| Empty input list | `CsvParser` | returns empty list | — |

All exceptions are unchecked (`RuntimeException` subclasses) so callers are not forced to handle them unless they choose to. The `Main` entry point catches `IllegalArgumentException` and prints a user-friendly error before exiting with code 1.

---

## Testing Strategy

### Dual Testing Approach

Both unit tests and property-based tests are required and complementary:

- **Unit tests** cover specific examples, integration points, and error conditions with known inputs/outputs.
- **Property-based tests** verify universal properties across hundreds of randomly generated inputs, catching edge cases that hand-crafted examples miss.

### Property-Based Testing Library

**jqwik** (available on Maven Central, `net.jqwik:jqwik`) is the chosen PBT library. It integrates natively with JUnit 5 (the standard test runner for Maven/Surefire), provides rich `@Provide` arbitraries for generating domain objects, and requires no additional runner configuration beyond adding the dependency in `test` scope — keeping the runtime classpath free of external libraries.

Each property test is configured to run a minimum of **100 tries** (`@Property(tries = 100)`).

### Property Test Tags

Each property-based test must carry a comment referencing its design property:

```
// Feature: top-three-high-scores, Property 1: Round-Trip Parsing
```

### Unit Test Coverage

Unit tests (JUnit 5) should cover:

- Parsing a well-formed CSV file with a header row → correct record count and field values
- Parsing a file without a header row → all lines parsed
- Each error condition in the table above (one test per condition)
- `Leaderboard.topThree()` with 0, 1, 2, and 3 players
- `Leaderboard.topThree()` with a tie at rank 3 (boundary tie)
- `Leaderboard.topThree()` with a tie at rank 1 (all tied)
- `RankedEntry.isTied` = false when no tie exists

### Property Test Coverage

Each correctness property from the design maps to exactly one property-based test:

| Property | Test class | jqwik annotation |
|---|---|---|
| P1 Round-trip parsing | `CsvParserPropertyTest` | `@Property` |
| P2 Wrong field count throws | `CsvParserPropertyTest` | `@Property` |
| P3 Non-integer / out-of-range throws | `CsvParserPropertyTest` | `@Property` |
| P4 Duplicate pair throws | `CsvParserPropertyTest` | `@Property` |
| P5 Aggregation sum invariant | `LeaderboardPropertyTest` | `@Property` |
| P6 First-occurrence display name | `LeaderboardPropertyTest` | `@Property` |
| P7 Result ordering | `LeaderboardPropertyTest` | `@Property` |
| P8 Tie inclusion + isTied flag | `LeaderboardPropertyTest` | `@Property` |
| P9 Whitespace preservation | `CsvParserPropertyTest` | `@Property` |

### Package Layout

```
src/
  main/java/com/example/topthree/
    Main.java
    model/
      Player.java
      Game.java
      Score.java
      GameRecord.java
      RankedEntry.java
    parser/
      CsvParser.java
    leaderboard/
      Leaderboard.java
  test/java/com/example/topthree/
    parser/
      CsvParserTest.java          (unit tests)
      CsvParserPropertyTest.java  (property tests)
    leaderboard/
      LeaderboardTest.java        (unit tests)
      LeaderboardPropertyTest.java (property tests)
```
