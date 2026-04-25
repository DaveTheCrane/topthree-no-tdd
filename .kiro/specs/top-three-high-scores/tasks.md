# Implementation Plan: Top Three High Scores

## Overview

Seven incremental commits build the solution from scaffold to wired application. Each top-level task maps to one git commit. Sub-tasks are granular enough to implement and verify individually. Property-based tests use jqwik and are grouped in commit 6.

---

## Tasks

- [x] 1. Project scaffold — Maven pom.xml, package structure, empty Main, git init + first commit
  - [x] 1.1 Initialise a local git repository (`git init`) if not present, and create `.gitignore` for Maven targets.
    - _Requirements: 5.1, 5.2_
  - [x] 1.2 Create `pom.xml` with Java 17+, JUnit 5 (`junit-jupiter`), and jqwik (`net.jqwik:jqwik`) in `test` scope; no runtime dependencies beyond the JDK
    - _Requirements: 5.1, 5.2_
  - [x] 1.3 Create the Maven source tree: `src/main/java/com/example/topthree/` with sub-packages `model/`, `parser/`, `leaderboard/`; create `src/test/java/com/example/topthree/parser/` and `leaderboard/`
    - _Requirements: 5.1_
  - [x] 1.4 Create an empty `Main.java` with a `main` method stub that prints `"Not yet implemented"`
    - _Requirements: 5.1_
  - [x] 1.5 Verify the project compiles (`mvn compile`) and commit: `"chore: project scaffold"`
    - _Requirements: 5.1_

- [x] 2. Domain model — Player, Game, Score, GameRecord, RankedEntry records; Leaderboard skeleton; commit
  - [x] 2.1 Create `Player.java` as a Java record with fields `String id` and `String displayName`
    - _Requirements: 1.2_
  - [x] 2.2 Create `Game.java` as a Java record with fields `String id` and `String displayName`
    - _Requirements: 1.2_
  - [x] 2.3 Create `Score.java` as a Java record with field `int value`; add a compact constructor that throws `IllegalArgumentException` when `value < 1 || value > 100`
    - _Requirements: 1.5_
  - [x] 2.4 Create `GameRecord.java` as a Java record with fields `Player player`, `Game game`, `int hoursPlayed`, `Score score`
    - _Requirements: 1.2_
  - [x] 2.5 Create `RankedEntry.java` as a Java record with fields `Player player`, `int totalScore`, `int rank`, `boolean isTied`
    - _Requirements: 3.1, 3.4, 3.6_
  - [x] 2.6 Create `Leaderboard.java` with a private `LinkedHashMap<String, PlayerAggregate>` field, a private `record PlayerAggregate(Player player, int totalScore)`, a static factory `from(List<GameRecord>)` stub (returns empty instance), and a `topThree()` stub (returns empty list)
    - _Requirements: 2.1, 3.6_
  - [x] 2.7 Verify the project compiles and commit: `"feat: domain model value objects and Leaderboard skeleton"`
    - _Requirements: 2.1, 3.6_

- [x] 3. CsvParser implementation + JUnit 5 unit tests; commit
  - [x] 3.1 Create `CsvParser.java`; implement `splitFields(String line)` using `String.split(",", -1)` (stdlib only)
    - _Requirements: 5.1_
  - [x] 3.2 Implement `isHeaderLine(String line)` — returns `true` when the first field does NOT match the pattern `[A-Z0-9]+-[0-9]+`
    - _Requirements: 1.1_
  - [x] 3.3 Implement `parseLine(String line, int lineNumber)` — validates field count (throws `IllegalArgumentException` with message `"Malformed line (expected 6 fields, got N): <line>"` when count ≠ 6), parses integers for hoursPlayed and score (throws `"Invalid integer in field '<fieldName>' on line: <line>"`), constructs `Score` (propagates its range exception), and returns a `GameRecord`
    - _Requirements: 1.2, 1.3, 1.4, 1.5_
  - [x] 3.4 Implement `parse(List<String> lines)` — skips header if detected, tracks seen `(playerId, gameId)` pairs and throws `"Duplicate (playerId, gameId) pair: (<id>, <gameId>)"` on collision, returns an unmodifiable `List<GameRecord>`
    - _Requirements: 1.1, 1.6_
  - [x] 3.5 Implement `format(GameRecord record)` — returns `player.id,player.displayName,game.id,game.displayName,hoursPlayed,score.value` as a comma-joined string
    - _Requirements: 4.1_
  - [x] 3.6 Create `CsvParserTest.java` (JUnit 5) with unit tests:
    - Parse well-formed CSV with a header row → correct record count and field values
    - Parse CSV without a header row → all lines parsed
    - Field count < 6 → `IllegalArgumentException`
    - Field count > 6 → `IllegalArgumentException`
    - Non-integer hoursPlayed → `IllegalArgumentException`
    - Non-integer score → `IllegalArgumentException`
    - Score = 0 → `IllegalArgumentException`
    - Score = 101 → `IllegalArgumentException`
    - Duplicate `(playerId, gameId)` → `IllegalArgumentException`
    - _Requirements: 1.1, 1.2, 1.3, 1.4, 1.5, 1.6_
  - [x] 3.7 Run `mvn test -pl . -Dtest=CsvParserTest` and confirm all tests pass; commit: `"feat: CsvParser implementation and unit tests"`
    - _Requirements: 1.1–1.6_

- [x] 4. Leaderboard aggregation implementation + unit tests; commit
  - [x] 4.1 Implement `Leaderboard.from(List<GameRecord> records)` — iterate records, accumulate `totalScore` per `playerId` in the `LinkedHashMap`, retain display name from first occurrence
    - _Requirements: 2.1, 2.2, 2.3_
  - [x] 4.2 Create `LeaderboardTest.java` (JUnit 5) with unit tests for aggregation:
    - Single record → totalScore equals that record's score value
    - Two records for same player → totalScore equals sum of both scores
    - Two records for different players → two separate aggregates with correct totals
    - Display name taken from last occurrence when player appears with different names
    - _Requirements: 2.1, 2.2, 2.3_
  - [x] 4.3 Run `mvn test -Dtest=LeaderboardTest` and confirm aggregation tests pass; commit: `"feat: Leaderboard aggregation implementation and unit tests"`
    - _Requirements: 2.1–2.3_

- [x] 5. Leaderboard top-three / tie-surfacing implementation + unit tests; commit
  - [x] 5.1 Implement `Leaderboard.topThree()`:
    - Sort aggregates by descending `totalScore`
    - Assign 1-based ranks (tied players share the same rank)
    - Include all players whose rank ≤ 3 (boundary tie inclusion)
    - Set `isTied = true` on every `RankedEntry` that shares its `totalScore` and `rank` with at least one other entry in the result
    - Return an unmodifiable `List<RankedEntry>` ordered by descending `totalScore`
    - _Requirements: 3.1, 3.2, 3.3, 3.4, 3.5, 3.6_
  - [x] 5.2 Extend `LeaderboardTest.java` with unit tests for `topThree()`:
    - 0 players → empty list
    - 1 player → list of one entry, rank = 1, `isTied = false`
    - 2 players, distinct scores → two entries, correct ranks, `isTied = false`
    - 3 players, distinct scores → exactly three entries, ranks 1/2/3, `isTied = false`
    - 4 players, distinct scores → exactly three entries (4th excluded)
    - Tie at rank 3 boundary → all tied players included, `isTied = true` for tied entries
    - Tie at rank 1 (all players share same score) → all included, all `isTied = true`
    - No secondary sort applied (ordering among tied entries is unspecified)
    - _Requirements: 3.1, 3.2, 3.3, 3.4, 3.5, 3.6_
  - [x] 5.3 Run `mvn test -Dtest=LeaderboardTest` and confirm all tests pass; commit: `"feat: Leaderboard top-three and tie-surfacing implementation and unit tests"`
    - _Requirements: 3.1–3.6_

- [x] 6. Property-based tests using jqwik (all 9 properties from the design); commit
  - [x] 6.1 Create `CsvParserPropertyTest.java`; add jqwik `@Property(tries = 100)` test for **Property 1: Round-Trip Parsing** — generate valid `GameRecord` objects, format with `CsvParser.format()`, re-parse with `CsvParser.parse()`, assert equality
    - Comment: `// Feature: top-three-high-scores, Property 1: Round-Trip Parsing`
    - _Requirements: 1.1, 1.2, 4.1_
  - [ ]* 6.2 Add `@Property` test for **Property 2: Wrong Field Count Throws** — generate CSV lines with field count ≠ 6 (e.g. 0–5 or 7–12 fields), assert `IllegalArgumentException` is thrown
    - Comment: `// Feature: top-three-high-scores, Property 2: Wrong Field Count Throws`
    - _Requirements: 1.3_
  - [ ]* 6.3 Add `@Property` test for **Property 3: Non-Integer or Out-of-Range Field Throws** — generate otherwise well-formed 6-field lines with a non-integer or out-of-range hours/score field, assert `IllegalArgumentException`; cover score = 0, score = 101, `Integer.MIN_VALUE`, non-numeric strings
    - Comment: `// Feature: top-three-high-scores, Property 3: Non-Integer or Out-of-Range Field Throws`
    - _Requirements: 1.4, 1.5_
  - [ ]* 6.4 Add `@Property` test for **Property 4: Duplicate (playerId, gameId) Throws** — generate a list of valid lines containing at least two lines with the same `(playerId, gameId)` pair, assert `IllegalArgumentException`
    - Comment: `// Feature: top-three-high-scores, Property 4: Duplicate (playerId, gameId) Throws`
    - _Requirements: 1.6_
  - [ ]* 6.5 Add `@Property` test for **Property 9: Whitespace Preservation** — generate CSV lines whose field values contain leading/trailing whitespace, parse them, assert the whitespace is preserved in the resulting `GameRecord` fields
    - Comment: `// Feature: top-three-high-scores, Property 9: Whitespace Preservation`
    - _Requirements: 4.2_
  - [x] 6.6 Create `LeaderboardPropertyTest.java`; add `@Property(tries = 100)` test for **Property 5: Aggregation Sum Invariant** — generate arbitrary lists of `GameRecord` objects, build a `Leaderboard`, assert each player's `totalScore` equals the arithmetic sum of their individual `score.value()` fields
    - Comment: `// Feature: top-three-high-scores, Property 5: Aggregation Sum Invariant`
    - _Requirements: 2.1_
  - [ ]* 6.7 Add `@Property` test for **Property 6: First-Occurrence Display Name** — generate lists where a player ID appears multiple times with differing display names, assert the `RankedEntry` carries the display name from the first record
    - Comment: `// Feature: top-three-high-scores, Property 6: First-Occurrence Display Name`
    - _Requirements: 2.2_
  - [ ]* 6.8 Add `@Property` test for **Property 7: Result Is Ordered by Descending Total Score** — generate arbitrary player aggregates, call `topThree()`, assert every adjacent pair satisfies `entries.get(i).totalScore() >= entries.get(i+1).totalScore()`; also verify the fewer-than-three edge case
    - Comment: `// Feature: top-three-high-scores, Property 7: Result Is Ordered by Descending Total Score`
    - _Requirements: 3.1, 3.2, 3.6_
  - [ ]* 6.9 Add `@Property` test for **Property 8: Tie Inclusion and isTied Flag Correctness** — generate leaderboards with deliberate score ties at rank boundaries, assert all tied players are included and `isTied` is `true` iff at least one other entry shares the same `totalScore` and `rank`
    - Comment: `// Feature: top-three-high-scores, Property 8: Tie Inclusion and isTied Flag Correctness`
    - _Requirements: 3.3, 3.4_
  - [x] 6.10 Run `mvn test` (all tests) and confirm the full suite passes; commit: `"test: property-based tests for all 9 correctness properties"`
    - _Requirements: 1.1–1.6, 2.1–2.3, 3.1–3.6, 4.1–4.2_

- [x] 7. Integration wiring in Main + end-to-end smoke test; commit
  - [x] 7.1 Implement `Main.main(String[] args)` — read all lines from `args[0]` using `Files.readAllLines`, parse with `CsvParser`, build `Leaderboard`, call `topThree()`, print each `RankedEntry` to stdout; catch `IllegalArgumentException`, print a user-friendly error, and exit with code 1
    - _Requirements: 1.1, 2.1, 3.1, 3.6_
  - [x] 7.2 Create a sample CSV fixture file `src/test/resources/sample.csv` containing at least five players across multiple games, including one tie scenario
    - _Requirements: 1.1, 3.3_
  - [x] 7.3 Add an end-to-end smoke test in a new `MainIntegrationTest.java` (JUnit 5) that invokes `Leaderboard.from(new CsvParser().parse(...))` on the fixture, asserts the result list is non-empty, the first entry has rank 1, and all `isTied` flags are consistent
    - _Requirements: 3.1, 3.3, 3.4, 3.6_
  - [x] 7.4 Run `mvn test` and confirm the full suite (unit + property + integration) passes; commit: `"feat: integration wiring in Main and end-to-end smoke test"`
    - _Requirements: 1.1–1.6, 2.1–2.3, 3.1–3.6, 4.1–4.2_

- [x] 8. Final checkpoint — Ensure all tests pass
  - Run `mvn test` one final time and confirm zero failures. Ask the user if any questions arise before closing out.

---

## Notes

- Tasks marked with `*` are optional and can be skipped for a faster MVP
- Each top-level task corresponds to exactly one git commit
- Property tests reference their design property number in a comment (`// Feature: top-three-high-scores, Property N: ...`)
- jqwik is declared in `test` scope only — the runtime classpath remains dependency-free
- All `IllegalArgumentException` messages must match the formats in the design's error-handling table
