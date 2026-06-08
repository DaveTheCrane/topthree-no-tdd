package com.example.topthree;

import com.example.topthree.leaderboard.Leaderboard;
import com.example.topthree.model.GameRecord;
import com.example.topthree.model.RankedEntry;
import com.example.topthree.parser.CsvParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MainIntegrationTest {

    @Test
    void endToEndSmokeTest() throws IOException {
        // Read the fixture
        Path fixturePath = Path.of("src/test/resources/sample.csv");
        List<String> lines = Files.readAllLines(fixturePath);

        // Parse and compute
        List<GameRecord> records = new CsvParser().parse(lines);
        List<RankedEntry> result = Leaderboard.from(records).topThree();

        // Assert non-empty
        assertFalse(result.isEmpty(), "Result should not be empty");

        // First entry has rank 1
        assertEquals(1, result.get(0).rank(), "First entry should have rank 1");

        // All isTied flags are consistent
        for (int i = 0; i < result.size(); i++) {
            RankedEntry entry = result.get(i);
            boolean hasTiedPeer = result.stream()
                .anyMatch(other -> other != entry
                    && other.rank() == entry.rank()
                    && other.totalScore() == entry.totalScore());
            assertEquals(hasTiedPeer, entry.isTied(),
                "isTied flag inconsistent for entry at rank " + entry.rank());
        }
    }
}
