package com.example.topthree.parser;

import com.example.topthree.model.GameRecord;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for CsvParser.
 * Validates: Requirements 1.1, 1.2, 1.3, 1.4, 1.5, 1.6
 */
class CsvParserTest {

    private final CsvParser parser = new CsvParser();

    @Test
    void parseWellFormedCsvWithHeaderRow_returnsCorrectRecordCountAndFieldValues() {
        List<String> lines = List.of(
            "playerId,displayName,gameId,gameDisplayName,hoursPlayed,score",
            "AB123-001,PlayerOne,G-001,GameOne,10,85"
        );

        List<GameRecord> records = parser.parse(lines);

        assertEquals(1, records.size());
        GameRecord record = records.get(0);
        assertEquals("AB123-001", record.player().id());
        assertEquals("PlayerOne", record.player().displayName());
        assertEquals("G-001", record.game().id());
        assertEquals("GameOne", record.game().displayName());
        assertEquals(10, record.hoursPlayed());
        assertEquals(85, record.score().value());
    }

    @Test
    void parseCsvWithoutHeaderRow_allLinesParsed() {
        List<String> lines = List.of(
            "AB123-001,PlayerOne,G-001,GameOne,10,85",
            "CD456-002,PlayerTwo,G-002,GameTwo,20,90"
        );

        List<GameRecord> records = parser.parse(lines);

        assertEquals(2, records.size());
        assertEquals("AB123-001", records.get(0).player().id());
        assertEquals("CD456-002", records.get(1).player().id());
    }

    @Test
    void parseLineWithFewerThanSixFields_throwsIllegalArgumentException() {
        List<String> lines = List.of(
            "AB123-001,PlayerOne,G-001,GameOne,10"
        );

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
            () -> parser.parse(lines));
        assertTrue(ex.getMessage().contains("expected 6 fields, got 5"));
    }

    @Test
    void parseLineWithMoreThanSixFields_throwsIllegalArgumentException() {
        List<String> lines = List.of(
            "AB123-001,PlayerOne,G-001,GameOne,10,85,extraField"
        );

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
            () -> parser.parse(lines));
        assertTrue(ex.getMessage().contains("expected 6 fields, got 7"));
    }

    @Test
    void parseLineWithNonIntegerHoursPlayed_throwsIllegalArgumentException() {
        List<String> lines = List.of(
            "AB123-001,PlayerOne,G-001,GameOne,abc,85"
        );

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
            () -> parser.parse(lines));
        assertTrue(ex.getMessage().contains("hoursPlayed"));
    }

    @Test
    void parseLineWithNonIntegerScore_throwsIllegalArgumentException() {
        List<String> lines = List.of(
            "AB123-001,PlayerOne,G-001,GameOne,10,xyz"
        );

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
            () -> parser.parse(lines));
        assertTrue(ex.getMessage().contains("score"));
    }

    @Test
    void parseLineWithScoreZero_throwsIllegalArgumentException() {
        List<String> lines = List.of(
            "AB123-001,PlayerOne,G-001,GameOne,10,0"
        );

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
            () -> parser.parse(lines));
        assertTrue(ex.getMessage().contains("Score out of range"));
    }

    @Test
    void parseLineWithScore101_throwsIllegalArgumentException() {
        List<String> lines = List.of(
            "AB123-001,PlayerOne,G-001,GameOne,10,101"
        );

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
            () -> parser.parse(lines));
        assertTrue(ex.getMessage().contains("Score out of range"));
    }

    @Test
    void parseLinesWithDuplicatePlayerIdGameId_throwsIllegalArgumentException() {
        List<String> lines = List.of(
            "AB123-001,PlayerOne,G-001,GameOne,10,85",
            "AB123-001,PlayerOne,G-001,GameOne,5,90"
        );

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
            () -> parser.parse(lines));
        assertTrue(ex.getMessage().contains("Duplicate (playerId, gameId) pair"));
    }
}
