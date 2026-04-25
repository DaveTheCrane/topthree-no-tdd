package com.example.topthree.parser;

import com.example.topthree.model.GameRecord;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CsvParserTest {

    private final CsvParser parser = new CsvParser();

    // ── helper ───────────────────────────────────────────────────────────────

    private static List<String> lines(String... rows) {
        return List.of(rows);
    }

    // ── 1. Well-formed CSV with a header row ─────────────────────────────────

    @Test
    void parseWithHeaderRow_correctRecordCountAndFieldValues() {
        List<String> csv = lines(
            "playerId,displayName,gameId,gameDisplayName,hoursPlayed,score",
            "AB1234-7643,BigDave,G-001,Halo,10,75",
            "CD5678-0001,SmallSue,G-002,Doom,5,50"
        );

        List<GameRecord> records = parser.parse(csv);

        assertEquals(2, records.size());

        GameRecord first = records.get(0);
        assertEquals("AB1234-7643", first.player().id());
        assertEquals("BigDave",     first.player().displayName());
        assertEquals("G-001",       first.game().id());
        assertEquals("Halo",        first.game().displayName());
        assertEquals(10,            first.hoursPlayed());
        assertEquals(75,            first.score().value());

        GameRecord second = records.get(1);
        assertEquals("CD5678-0001", second.player().id());
        assertEquals("SmallSue",    second.player().displayName());
        assertEquals("G-002",       second.game().id());
        assertEquals("Doom",        second.game().displayName());
        assertEquals(5,             second.hoursPlayed());
        assertEquals(50,            second.score().value());
    }

    // ── 2. CSV without a header row — all lines parsed ───────────────────────

    @Test
    void parseWithoutHeaderRow_allLinesParsed() {
        List<String> csv = lines(
            "AB1234-7643,BigDave,G-001,Halo,10,75",
            "CD5678-0001,SmallSue,G-002,Doom,5,50"
        );

        List<GameRecord> records = parser.parse(csv);

        assertEquals(2, records.size());
        assertEquals("AB1234-7643", records.get(0).player().id());
        assertEquals("CD5678-0001", records.get(1).player().id());
    }

    // ── 3. Field count < 6 → IllegalArgumentException ────────────────────────

    @Test
    void parseLineWithTooFewFields_throwsIllegalArgumentException() {
        List<String> csv = lines("AB1234-7643,BigDave,G-001,Halo,10");

        IllegalArgumentException ex = assertThrows(
            IllegalArgumentException.class, () -> parser.parse(csv)
        );
        assertTrue(ex.getMessage().contains("expected 6 fields, got 5"),
            "Message was: " + ex.getMessage());
    }

    // ── 4. Field count > 6 → IllegalArgumentException ────────────────────────

    @Test
    void parseLineWithTooManyFields_throwsIllegalArgumentException() {
        List<String> csv = lines("AB1234-7643,BigDave,G-001,Halo,10,75,extra");

        IllegalArgumentException ex = assertThrows(
            IllegalArgumentException.class, () -> parser.parse(csv)
        );
        assertTrue(ex.getMessage().contains("expected 6 fields, got 7"),
            "Message was: " + ex.getMessage());
    }

    // ── 5. Non-integer hoursPlayed → IllegalArgumentException ─────────────────

    @Test
    void parseLineWithNonIntegerHoursPlayed_throwsIllegalArgumentException() {
        List<String> csv = lines("AB1234-7643,BigDave,G-001,Halo,abc,75");

        IllegalArgumentException ex = assertThrows(
            IllegalArgumentException.class, () -> parser.parse(csv)
        );
        assertTrue(ex.getMessage().contains("hoursPlayed"),
            "Message was: " + ex.getMessage());
    }

    // ── 6. Non-integer score → IllegalArgumentException ──────────────────────

    @Test
    void parseLineWithNonIntegerScore_throwsIllegalArgumentException() {
        List<String> csv = lines("AB1234-7643,BigDave,G-001,Halo,10,xyz");

        IllegalArgumentException ex = assertThrows(
            IllegalArgumentException.class, () -> parser.parse(csv)
        );
        assertTrue(ex.getMessage().contains("score"),
            "Message was: " + ex.getMessage());
    }

    // ── 7. Score = 0 → IllegalArgumentException ──────────────────────────────

    @Test
    void parseLineWithScoreZero_throwsIllegalArgumentException() {
        List<String> csv = lines("AB1234-7643,BigDave,G-001,Halo,10,0");

        IllegalArgumentException ex = assertThrows(
            IllegalArgumentException.class, () -> parser.parse(csv)
        );
        assertTrue(ex.getMessage().contains("Score out of range"),
            "Message was: " + ex.getMessage());
    }

    // ── 8. Score = 101 → IllegalArgumentException ────────────────────────────

    @Test
    void parseLineWithScore101_throwsIllegalArgumentException() {
        List<String> csv = lines("AB1234-7643,BigDave,G-001,Halo,10,101");

        IllegalArgumentException ex = assertThrows(
            IllegalArgumentException.class, () -> parser.parse(csv)
        );
        assertTrue(ex.getMessage().contains("Score out of range"),
            "Message was: " + ex.getMessage());
    }

    // ── 9. Duplicate (playerId, gameId) → IllegalArgumentException ───────────

    @Test
    void parseWithDuplicatePlayerGamePair_throwsIllegalArgumentException() {
        List<String> csv = lines(
            "AB1234-7643,BigDave,G-001,Halo,10,75",
            "AB1234-7643,BigDave,G-001,Halo,5,50"
        );

        IllegalArgumentException ex = assertThrows(
            IllegalArgumentException.class, () -> parser.parse(csv)
        );
        assertTrue(ex.getMessage().contains("Duplicate (playerId, gameId) pair"),
            "Message was: " + ex.getMessage());
    }
}
