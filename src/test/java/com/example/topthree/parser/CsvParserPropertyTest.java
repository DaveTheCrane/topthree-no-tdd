package com.example.topthree.parser;

import com.example.topthree.model.Game;
import com.example.topthree.model.GameRecord;
import com.example.topthree.model.Player;
import com.example.topthree.model.Score;
import net.jqwik.api.*;
import net.jqwik.api.constraints.IntRange;
import net.jqwik.api.constraints.Positive;
import net.jqwik.api.constraints.StringLength;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CsvParserPropertyTest {

    private final CsvParser parser = new CsvParser();

    // ── Property 1: Round-Trip Parsing ──────────────────────────────────────

    // Feature: top-three-high-scores, Property 1: Round-Trip Parsing
    // Validates: Requirements 1.1, 1.2, 4.1
    @Property(tries = 100)
    void roundTripParsing(
            @ForAll("validGameRecords") GameRecord record
    ) {
        String formatted = parser.format(record);
        List<GameRecord> parsed = parser.parse(List.of(formatted));

        assertEquals(1, parsed.size());
        GameRecord result = parsed.get(0);

        assertEquals(record.player().id(), result.player().id());
        assertEquals(record.player().displayName(), result.player().displayName());
        assertEquals(record.game().id(), result.game().id());
        assertEquals(record.game().displayName(), result.game().displayName());
        assertEquals(record.hoursPlayed(), result.hoursPlayed());
        assertEquals(record.score().value(), result.score().value());
    }

    // ── Property 2: Wrong Field Count Throws ────────────────────────────────

    // Feature: top-three-high-scores, Property 2: Wrong Field Count Throws
    // Validates: Requirements 1.3
    @Property(tries = 100)
    void wrongFieldCountThrows(@ForAll("csvLinesWithWrongFieldCount") String line) {
        assertThrows(IllegalArgumentException.class, () -> parser.parse(List.of(line)));
    }

    // ── Property 3: Non-Integer or Out-of-Range Field Throws ────────────────

    // Feature: top-three-high-scores, Property 3: Non-Integer or Out-of-Range Field Throws
    // Validates: Requirements 1.4, 1.5
    @Property(tries = 100)
    void nonIntegerOrOutOfRangeFieldThrows(@ForAll("csvLinesWithBadNumericField") String line) {
        assertThrows(IllegalArgumentException.class, () -> parser.parse(List.of(line)));
    }

    // ── Property 4: Duplicate (playerId, gameId) Throws ─────────────────────

    // Feature: top-three-high-scores, Property 4: Duplicate (playerId, gameId) Throws
    // Validates: Requirements 1.6
    @Property(tries = 100)
    void duplicatePlayerGamePairThrows(@ForAll("duplicateCsvLines") List<String> lines) {
        assertThrows(IllegalArgumentException.class, () -> parser.parse(lines));
    }

    // ── Property 9: Whitespace Preservation ─────────────────────────────────

    // Feature: top-three-high-scores, Property 9: Whitespace Preservation
    // Validates: Requirements 4.2
    @Property(tries = 100)
    void whitespacePreservation(
            @ForAll("alphanumericIds") String playerId,
            @ForAll("alphanumericIds") String gameId,
            @ForAll @StringLength(min = 1, max = 5) String whitespace
    ) {
        // Add leading/trailing whitespace to displayName and gameDisplayName
        String displayName = whitespace + "Player" + whitespace;
        String gameDisplay = whitespace + "Game" + whitespace;
        String line = playerId + "," + displayName + "," + gameId + "," + gameDisplay + ",5,50";

        List<GameRecord> records = parser.parse(List.of(line));
        assertEquals(1, records.size());
        assertEquals(displayName, records.get(0).player().displayName());
        assertEquals(gameDisplay, records.get(0).game().displayName());
    }

    // ── Arbitraries ──────────────────────────────────────────────────────────

    @Provide
    Arbitrary<GameRecord> validGameRecords() {
        Arbitrary<String> playerIds = alphanumericIds();
        Arbitrary<String> displayNames = alphanumericStrings();
        Arbitrary<String> gameIds = alphanumericIds();
        Arbitrary<String> gameDisplayNames = alphanumericStrings();
        Arbitrary<Integer> hours = Arbitraries.integers().between(1, 1000);
        Arbitrary<Integer> scores = Arbitraries.integers().between(1, 100);

        return Combinators.combine(playerIds, displayNames, gameIds, gameDisplayNames, hours, scores)
                .as((pid, dname, gid, gdname, h, s) ->
                        new GameRecord(
                                new Player(pid, dname),
                                new Game(gid, gdname),
                                h,
                                new Score(s)
                        )
                );
    }

    @Provide
    Arbitrary<String> alphanumericIds() {
        return Arbitraries.strings()
                .withCharRange('A', 'Z')
                .ofMinLength(1).ofMaxLength(8)
                .map(s -> s + "-" + Arbitraries.integers().between(1, 9999).sample());
    }

    @Provide
    Arbitrary<String> alphanumericStrings() {
        return Arbitraries.strings()
                .alpha()
                .numeric()
                .ofMinLength(1)
                .ofMaxLength(20);
    }

    @Provide
    Arbitrary<String> csvLinesWithWrongFieldCount() {
        // Generate lines with 1–5 or 7–12 fields (never exactly 6).
        // The first field must look like a valid player ID so the line is NOT treated as a
        // header (which would be silently skipped rather than throwing).
        Arbitrary<Integer> fieldCounts = Arbitraries.integers().between(1, 12)
                .filter(n -> n != 6);
        Arbitrary<String> extraField = Arbitraries.strings().alpha().ofMinLength(1).ofMaxLength(5);
        // A first field that matches [A-Z0-9]+-[0-9]+ so it is never treated as a header
        Arbitrary<String> firstField = Arbitraries.strings().withCharRange('A', 'Z')
                .ofMinLength(1).ofMaxLength(4)
                .map(s -> s + "-1");

        return fieldCounts.flatMap(count -> {
            if (count == 1) {
                return firstField.map(f -> f);
            }
            return firstField.flatMap(first ->
                    extraField.list().ofSize(count - 1)
                            .map(rest -> {
                                List<String> all = new ArrayList<>();
                                all.add(first);
                                all.addAll(rest);
                                return String.join(",", all);
                            })
            );
        });
    }

    @Provide
    Arbitrary<String> csvLinesWithBadNumericField() {
        // Well-formed 6-field lines but with invalid hours or score
        Arbitrary<String> id = Arbitraries.strings().withCharRange('A', 'Z').ofMinLength(1).ofMaxLength(4)
                .map(s -> s + "-1");
        Arbitrary<String> name = Arbitraries.strings().alpha().ofMinLength(1).ofMaxLength(8);

        // Bad score values: 0, 101, negative, non-numeric
        Arbitrary<String> badScore = Arbitraries.oneOf(
                Arbitraries.just("0"),
                Arbitraries.just("101"),
                Arbitraries.just("-1"),
                Arbitraries.just("abc"),
                Arbitraries.just(""),
                Arbitraries.integers().lessOrEqual(-1).map(String::valueOf),
                Arbitraries.integers().greaterOrEqual(102).map(String::valueOf)
        );

        return Combinators.combine(id, name, id, name, badScore)
                .as((pid, dname, gid, gdname, score) ->
                        pid + "," + dname + "," + gid + "," + gdname + ",5," + score
                );
    }

    @Provide
    Arbitrary<List<String>> duplicateCsvLines() {
        // Generate a valid line and duplicate it (same playerId + gameId)
        Arbitrary<String> id = Arbitraries.strings().withCharRange('A', 'Z').ofMinLength(1).ofMaxLength(4)
                .map(s -> s + "-1");
        Arbitrary<String> name = Arbitraries.strings().alpha().ofMinLength(1).ofMaxLength(8);
        Arbitrary<Integer> score = Arbitraries.integers().between(1, 100);

        return Combinators.combine(id, name, id, name, score)
                .as((pid, dname, gid, gdname, s) -> {
                    String line = pid + "," + dname + "," + gid + "," + gdname + ",5," + s;
                    return List.of(line, line);
                });
    }
}
