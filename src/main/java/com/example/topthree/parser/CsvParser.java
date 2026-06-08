package com.example.topthree.parser;

import com.example.topthree.model.Game;
import com.example.topthree.model.GameRecord;
import com.example.topthree.model.Player;
import com.example.topthree.model.Score;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Responsible for converting raw CSV lines into GameRecord objects.
 * Uses only the Java standard library (no external CSV libraries).
 */
public final class CsvParser {

    private static final Pattern PLAYER_ID_PATTERN = Pattern.compile("[A-Z0-9]+-[0-9]+");

    /**
     * Parses a list of raw CSV lines into GameRecord objects.
     * Skips the first line if it does not match the player-ID pattern (header detection).
     *
     * @param lines raw CSV lines (must not be null)
     * @return immutable list of GameRecord objects
     * @throws IllegalArgumentException on malformed lines, invalid field types,
     *                                  out-of-range scores, or duplicate (playerId, gameId) pairs
     */
    public List<GameRecord> parse(List<String> lines) {
        if (lines.isEmpty()) {
            return Collections.unmodifiableList(new ArrayList<>());
        }

        int startIndex = isHeaderLine(lines.get(0)) ? 1 : 0;
        Set<String> seen = new HashSet<>();
        ArrayList<GameRecord> results = new ArrayList<>();

        for (int i = startIndex; i < lines.size(); i++) {
            GameRecord record = parseLine(lines.get(i), i);
            String key = record.player().id() + "," + record.game().id();
            if (!seen.add(key)) {
                throw new IllegalArgumentException(
                    "Duplicate (playerId, gameId) pair: (" + record.player().id() + ", " + record.game().id() + ")");
            }
            results.add(record);
        }

        return Collections.unmodifiableList(results);
    }

    /**
     * Formats a GameRecord back to a canonical comma-separated string.
     */
    public String format(GameRecord record) {
        return record.player().id() + "," + record.player().displayName() + ","
             + record.game().id() + "," + record.game().displayName() + ","
             + record.hoursPlayed() + "," + record.score().value();
    }

    /**
     * Splits a CSV line into fields using comma as delimiter.
     * Uses split with limit -1 to preserve trailing empty strings.
     */
    private String[] splitFields(String line) {
        return line.split(",", -1);
    }

    /**
     * Checks whether the given line is a header line.
     * A line is considered a header if its first field does NOT match the player-ID pattern.
     */
    private boolean isHeaderLine(String line) {
        String[] fields = splitFields(line);
        return !PLAYER_ID_PATTERN.matcher(fields[0]).matches();
    }

    /**
     * Parses a single CSV line into a GameRecord.
     */
    private GameRecord parseLine(String line, int lineNumber) {
        String[] fields = splitFields(line);

        if (fields.length != 6) {
            throw new IllegalArgumentException(
                "Malformed line (expected 6 fields, got " + fields.length + "): " + line);
        }

        String playerId = fields[0];
        String playerDisplayName = fields[1];
        String gameId = fields[2];
        String gameDisplayName = fields[3];

        int hoursPlayed;
        try {
            hoursPlayed = Integer.parseInt(fields[4]);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                "Invalid integer in field 'hoursPlayed' on line: " + line);
        }

        int scoreValue;
        try {
            scoreValue = Integer.parseInt(fields[5]);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                "Invalid integer in field 'score' on line: " + line);
        }

        Score score = new Score(scoreValue);

        return new GameRecord(
            new Player(playerId, playerDisplayName),
            new Game(gameId, gameDisplayName),
            hoursPlayed,
            score);
    }
}
