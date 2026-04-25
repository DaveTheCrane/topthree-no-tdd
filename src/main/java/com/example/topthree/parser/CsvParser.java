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
        if (lines == null) throw new NullPointerException("lines must not be null");
        if (lines.isEmpty()) return Collections.emptyList();

        int startIndex = 0;
        if (isHeaderLine(lines.get(0))) {
            startIndex = 1;
        }

        List<GameRecord> records = new ArrayList<>();
        Set<String> seen = new HashSet<>();

        for (int i = startIndex; i < lines.size(); i++) {
            String line = lines.get(i);
            GameRecord record = parseLine(line, i + 1);

            String key = record.player().id() + "\0" + record.game().id();
            if (!seen.add(key)) {
                throw new IllegalArgumentException(
                    "Duplicate (playerId, gameId) pair: (" + record.player().id() + ", " + record.game().id() + ")"
                );
            }
            records.add(record);
        }

        return Collections.unmodifiableList(records);
    }

    /** Formats a GameRecord back to a canonical comma-separated string. */
    public String format(GameRecord record) {
        return record.player().id() + "," +
               record.player().displayName() + "," +
               record.game().id() + "," +
               record.game().displayName() + "," +
               record.hoursPlayed() + "," +
               record.score().value();
    }

    // ── private helpers ──────────────────────────────────────────────────────

    private String[] splitFields(String line) {
        return line.split(",", -1);
    }

    private boolean isHeaderLine(String line) {
        String[] fields = splitFields(line);
        String firstField = fields[0];
        return !PLAYER_ID_PATTERN.matcher(firstField).matches();
    }

    private GameRecord parseLine(String line, int lineNumber) {
        String[] fields = splitFields(line);
        if (fields.length != 6) {
            throw new IllegalArgumentException(
                "Malformed line (expected 6 fields, got " + fields.length + "): " + line
            );
        }

        String playerId      = fields[0];
        String displayName   = fields[1];
        String gameId        = fields[2];
        String gameDisplay   = fields[3];
        String hoursStr      = fields[4];
        String scoreStr      = fields[5];

        int hoursPlayed;
        try {
            hoursPlayed = Integer.parseInt(hoursStr);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                "Invalid integer in field 'hoursPlayed' on line: " + line
            );
        }

        int scoreValue;
        try {
            scoreValue = Integer.parseInt(scoreStr);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                "Invalid integer in field 'score' on line: " + line
            );
        }

        Score score = new Score(scoreValue); // propagates range exception from Score constructor

        Player player = new Player(playerId, displayName);
        Game game = new Game(gameId, gameDisplay);

        return new GameRecord(player, game, hoursPlayed, score);
    }
}
