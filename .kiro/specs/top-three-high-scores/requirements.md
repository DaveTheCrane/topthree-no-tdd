# Requirements Document

## Introduction

A Java application that reads an offline CSV file produced by a weekly batch job, parses each row into a structured record, aggregates scores per player across all games played that week, and returns the top three players by total score. The solution must not use external CSV libraries or APIs, and each development step must be committed individually to a local git repository.

## Glossary

- **CSV_Parser**: The component responsible for reading raw CSV lines and converting them into `GameRecord` objects.
- **GameRecord**: A value object representing one row of the CSV file — one player's score for one game in a given week.
- **Player**: A participant identified by a unique player ID and an online display name.
- **Game**: A title identified by a unique game ID and a display name.
- **Score**: The normalised score (integer in range 1–100) a player achieved across all play-time for a given game in a given week.
- **Leaderboard**: The data structure that aggregates per-player totals and exposes the top-three ranked players.
- **Top_Three**: The set of players with the highest aggregate scores occupying the top three rank positions; when players share the same total score at a boundary position all tied players are included and no secondary sort is applied.
- **RankedEntry**: A result record pairing a `Player` with their total score, their rank position (1-based), and a boolean `isTied` flag that is `true` when at least one other entry shares the same total score at the same rank.

---

## Requirements

### Requirement 1: Parse CSV Records

**User Story:** As a rewards administrator, I want the application to parse a CSV file into structured records, so that I can work with typed data rather than raw strings.

#### Acceptance Criteria

1. WHEN a non-empty list of CSV lines is provided, THE CSV_Parser SHALL skip the first line if it does not parse as a valid record (i.e. the first field is not parseable as a player ID pattern), treating it as a header row, and then parse each remaining line into a `GameRecord` containing: player ID, display name, game ID, game display name, hours played, and score.
2. WHEN a CSV line contains exactly six comma-separated fields, THE CSV_Parser SHALL map field positions to `GameRecord` attributes in the order: player ID, display name, game ID, game display name, hours played, score.
3. IF a CSV line contains fewer or more than six comma-separated fields, THEN THE CSV_Parser SHALL throw an `IllegalArgumentException` with a message identifying the malformed line.
4. IF the hours-played field or the score field in a CSV line is not a valid integer, THEN THE CSV_Parser SHALL throw an `IllegalArgumentException` with a message identifying the invalid field.
5. IF the score field in a CSV line is outside the range 1–100 inclusive, THEN THE CSV_Parser SHALL throw an `IllegalArgumentException` with a message stating the out-of-range value.
6. THE CSV_Parser SHALL treat the combination of player ID and game ID as unique per input list; IF a duplicate combination is detected, THEN THE CSV_Parser SHALL throw an `IllegalArgumentException` identifying the duplicate.

---

### Requirement 2: Aggregate Player Scores

**User Story:** As a rewards administrator, I want player scores to be summed across all games they played, so that a single total score per player can be compared.

#### Acceptance Criteria

1. WHEN a list of `GameRecord` objects is provided, THE Leaderboard SHALL aggregate scores by summing the score values for all records sharing the same player ID.
2. THE Leaderboard SHALL retain the display name associated with each player ID; WHERE a player ID appears in multiple records, THE Leaderboard SHALL use the display name from the first occurrence.
3. THE Leaderboard SHALL store the aggregated total as an integer.

---

### Requirement 3: Compute Top Three Players

**User Story:** As a rewards administrator, I want to retrieve the top three players by total score, so that I can award the weekly prizes.

#### Acceptance Criteria

1. WHEN the Leaderboard contains three or more players with distinct total scores in the top three positions, THE Leaderboard SHALL return exactly three `RankedEntry` records ranked by descending total score.
2. WHEN the Leaderboard contains fewer than three players, THE Leaderboard SHALL return all available players as `RankedEntry` records ranked by descending total score.
3. WHEN two or more players share the same total score at a rank boundary, THE Leaderboard SHALL include ALL such tied players in the result at that rank position rather than truncating to three entries.
4. WHEN a `RankedEntry` shares its total score with at least one other entry at the same rank, THE Leaderboard SHALL set the `isTied` flag on that entry to `true`; otherwise THE Leaderboard SHALL set `isTied` to `false`.
5. THE Leaderboard SHALL NOT apply any secondary sort to resolve ties; the ordering among tied entries is unspecified.
6. THE Leaderboard SHALL expose the top-three result as an ordered `List<RankedEntry>` where index 0 is first place.

---

### Requirement 4: Round-Trip Data Integrity

**User Story:** As a developer, I want parsed records to faithfully represent the source CSV data, so that no information is lost or corrupted during parsing.

#### Acceptance Criteria

1. FOR ALL valid `GameRecord` objects produced by THE CSV_Parser, formatting the record back to a comma-separated string and re-parsing it SHALL produce an equivalent `GameRecord` (round-trip property).
2. THE CSV_Parser SHALL preserve leading and trailing whitespace within field values only if the original CSV line contains such whitespace; THE CSV_Parser SHALL NOT strip whitespace from field values unless explicitly trimming is specified.

---

### Requirement 5: No External Dependencies

**User Story:** As a developer, I want the solution to avoid external CSV libraries or APIs, so that the codebase remains self-contained and easy to audit.

#### Acceptance Criteria

1. THE CSV_Parser SHALL implement CSV field splitting using only the Java standard library.
2. THE Leaderboard SHALL implement score aggregation and ranking using only the Java standard library.
