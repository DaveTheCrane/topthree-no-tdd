package com.example.topthree.parser;

import com.example.topthree.model.Game;
import com.example.topthree.model.GameRecord;
import com.example.topthree.model.Player;
import com.example.topthree.model.Score;
import net.jqwik.api.*;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Property-based tests for CsvParser using jqwik.
 */
class CsvParserPropertyTest {

    private final CsvParser parser = new CsvParser();

    // Feature: top-three-high-scores, Property 1: Round-Trip Parsing
    /**
     * Validates: Requirements 1.1, 1.2, 4.1
     *
     * For any valid GameRecord, formatting it to a comma-separated string with
     * CsvParser.format() and then re-parsing that string with CsvParser.parse()
     * shall produce a GameRecord that is equal to the original.
     */
    @Property(tries = 100)
    void roundTripParsing(@ForAll("validGameRecords") GameRecord original) {
        String formatted = parser.format(original);
        List<GameRecord> parsed = parser.parse(List.of(formatted));

        assertEquals(1, parsed.size(), "Expected exactly one parsed record");
        assertEquals(original, parsed.get(0));
    }

    @Provide
    Arbitrary<GameRecord> validGameRecords() {
        Arbitrary<Player> players = validPlayers();
        Arbitrary<Game> games = validGames();
        Arbitrary<Integer> hoursPlayed = Arbitraries.integers().between(1, 10000);
        Arbitrary<Score> scores = Arbitraries.integers().between(1, 100).map(Score::new);

        return Combinators.combine(players, games, hoursPlayed, scores)
                .as(GameRecord::new);
    }

    @Provide
    Arbitrary<Player> validPlayers() {
        Arbitrary<String> playerIds = validPlayerIds();
        Arbitrary<String> displayNames = noCommaStrings(1, 20);
        return Combinators.combine(playerIds, displayNames).as(Player::new);
    }

    @Provide
    Arbitrary<String> validPlayerIds() {
        Arbitrary<String> prefix = Arbitraries.strings()
                .withCharRange('A', 'Z')
                .withCharRange('0', '9')
                .ofMinLength(1)
                .ofMaxLength(5);
        Arbitrary<String> suffix = Arbitraries.integers().between(1, 9999).map(String::valueOf);
        return Combinators.combine(prefix, suffix).as((p, s) -> p + "-" + s);
    }

    @Provide
    Arbitrary<Game> validGames() {
        Arbitrary<String> gameIds = noCommaStrings(1, 10);
        Arbitrary<String> gameDisplayNames = noCommaStrings(1, 20);
        return Combinators.combine(gameIds, gameDisplayNames).as(Game::new);
    }

    /**
     * Generates non-empty strings that do not contain commas.
     * Commas in field values would break the CSV parser which splits on commas.
     */
    private Arbitrary<String> noCommaStrings(int minLength, int maxLength) {
        return Arbitraries.strings()
                .withCharRange('a', 'z')
                .withCharRange('A', 'Z')
                .withCharRange('0', '9')
                .withChars(' ', '_', '-', '.')
                .ofMinLength(minLength)
                .ofMaxLength(maxLength);
    }

    // Feature: top-three-high-scores, Property 2: Wrong Field Count Throws
    /**
     * Validates: Requirements 1.3
     *
     * For any CSV line whose comma-separated field count is not exactly six,
     * calling CsvParser.parse() shall throw an IllegalArgumentException.
     */
    @Property(tries = 100)
    void wrongFieldCountThrows(@ForAll("wrongFieldCountLines") String line) {
        assertThrows(IllegalArgumentException.class, () -> parser.parse(List.of(line)));
    }

    @Provide
    Arbitrary<String> wrongFieldCountLines() {
        // Generate field counts from 1-12, excluding 6 (after split on comma)
        return Arbitraries.integers().between(1, 12)
                .filter(n -> n != 6)
                .flatMap(count -> {
                    // First field must be a valid player ID so it's not treated as a header
                    Arbitrary<String> firstField = validPlayerIds();
                    if (count == 1) {
                        return firstField;
                    }
                    Arbitrary<List<String>> otherFields = Arbitraries.strings()
                            .withCharRange('a', 'z').ofMinLength(1).ofMaxLength(5)
                            .list().ofSize(count - 1);
                    return Combinators.combine(firstField, otherFields)
                            .as((id, others) -> {
                                List<String> all = new ArrayList<>();
                                all.add(id);
                                all.addAll(others);
                                return String.join(",", all);
                            });
                });
    }

    // Feature: top-three-high-scores, Property 3: Non-Integer or Out-of-Range Field Throws
    /**
     * Validates: Requirements 1.4, 1.5
     *
     * For any CSV line that is otherwise well-formed (six fields, valid player/game IDs)
     * but whose hours-played or score field is not a valid integer, or whose score integer
     * is outside the range [1, 100], calling CsvParser.parse() shall throw an
     * IllegalArgumentException.
     */
    @Property(tries = 100)
    void nonIntegerOrOutOfRangeFieldThrows(@ForAll("invalidIntegerLines") String line) {
        assertThrows(IllegalArgumentException.class, () -> parser.parse(List.of(line)));
    }

    @Provide
    Arbitrary<String> invalidIntegerLines() {
        Arbitrary<String> playerId = validPlayerIds();
        Arbitrary<String> name = noCommaStrings(1, 10);
        Arbitrary<String> gameId = noCommaStrings(1, 10);
        Arbitrary<String> gameName = noCommaStrings(1, 10);

        // Invalid hoursPlayed (non-integer)
        Arbitrary<String> nonIntegerStr = Arbitraries.oneOf(
                Arbitraries.just("abc"),
                Arbitraries.just("1.5"),
                Arbitraries.just(""),
                Arbitraries.just("twelve")
        );

        // Out-of-range score values
        Arbitrary<String> outOfRangeScore = Arbitraries.oneOf(
                Arbitraries.just("0"),
                Arbitraries.just("-1"),
                Arbitraries.just("101"),
                Arbitraries.just(String.valueOf(Integer.MIN_VALUE))
        );

        Arbitrary<String> validHours = Arbitraries.integers().between(1, 100).map(String::valueOf);
        Arbitrary<String> validScore = Arbitraries.integers().between(1, 100).map(String::valueOf);

        // Case 1: invalid hoursPlayed (non-integer string)
        Arbitrary<String> invalidHoursLine = Combinators.combine(playerId, name, gameId, gameName, nonIntegerStr, validScore)
                .as((p, n, g, gn, h, s) -> String.join(",", p, n, g, gn, h, s));

        // Case 2: invalid score (non-integer string)
        Arbitrary<String> invalidScoreLine = Combinators.combine(playerId, name, gameId, gameName, validHours, nonIntegerStr)
                .as((p, n, g, gn, h, s) -> String.join(",", p, n, g, gn, h, s));

        // Case 3: out-of-range score
        Arbitrary<String> outOfRangeScoreLine = Combinators.combine(playerId, name, gameId, gameName, validHours, outOfRangeScore)
                .as((p, n, g, gn, h, s) -> String.join(",", p, n, g, gn, h, s));

        return Arbitraries.oneOf(invalidHoursLine, invalidScoreLine, outOfRangeScoreLine);
    }

    // Feature: top-three-high-scores, Property 4: Duplicate (playerId, gameId) Throws
    /**
     * Validates: Requirements 1.6
     *
     * For any list of valid CSV lines that contains two or more lines sharing the same
     * player ID and game ID combination, calling CsvParser.parse() shall throw an
     * IllegalArgumentException.
     */
    @Property(tries = 100)
    void duplicatePlayerIdGameIdThrows(@ForAll("duplicatePairLines") List<String> lines) {
        assertThrows(IllegalArgumentException.class, () -> parser.parse(lines));
    }

    @Provide
    Arbitrary<List<String>> duplicatePairLines() {
        Arbitrary<String> playerId = validPlayerIds();
        Arbitrary<String> name = noCommaStrings(1, 10);
        Arbitrary<String> gameId = noCommaStrings(1, 10);
        Arbitrary<String> gameName = noCommaStrings(1, 10);
        Arbitrary<Integer> hours = Arbitraries.integers().between(1, 100);
        Arbitrary<Integer> score = Arbitraries.integers().between(1, 100);

        return Combinators.combine(playerId, name, gameId, gameName, hours, score)
                .as((pid, n, gid, gn, h, s) -> {
                    String line1 = String.join(",", pid, n, gid, gn, String.valueOf(h), String.valueOf(s));
                    // Second line with same player ID and game ID but different hours/score
                    String line2 = String.join(",", pid, n, gid, gn, String.valueOf(h + 1), String.valueOf(Math.min(s + 1, 100)));
                    return List.of(line1, line2);
                });
    }

    // Feature: top-three-high-scores, Property 9: Whitespace Preservation
    /**
     * Validates: Requirements 4.2
     *
     * For any CSV line whose field values contain leading or trailing whitespace,
     * the GameRecord produced by CsvParser.parse() shall preserve that whitespace
     * exactly — the parser shall not silently strip it.
     */
    @Property(tries = 100)
    void whitespacePreservation(@ForAll("whitespaceLines") String line) {
        List<GameRecord> records = parser.parse(List.of(line));
        assertEquals(1, records.size());

        // Extract original fields from the line to verify whitespace preserved
        String[] fields = line.split(",", -1);
        GameRecord record = records.get(0);
        assertEquals(fields[0], record.player().id());
        assertEquals(fields[1], record.player().displayName());
        assertEquals(fields[2], record.game().id());
        assertEquals(fields[3], record.game().displayName());
    }

    @Provide
    Arbitrary<String> whitespaceLines() {
        Arbitrary<String> playerId = validPlayerIds();
        // Generate display names with leading and/or trailing whitespace
        Arbitrary<String> whitespaceDisplayName = noCommaStrings(1, 10)
                .map(s -> " " + s + " ");
        Arbitrary<String> gameId = noCommaStrings(1, 10);
        Arbitrary<String> whitespaceGameName = noCommaStrings(1, 10)
                .map(s -> " " + s + " ");
        Arbitrary<Integer> hours = Arbitraries.integers().between(1, 100);
        Arbitrary<Integer> score = Arbitraries.integers().between(1, 100);

        return Combinators.combine(playerId, whitespaceDisplayName, gameId, whitespaceGameName, hours, score)
                .as((pid, name, gid, gname, h, s) ->
                        String.join(",", pid, name, gid, gname, String.valueOf(h), String.valueOf(s)));
    }
}
