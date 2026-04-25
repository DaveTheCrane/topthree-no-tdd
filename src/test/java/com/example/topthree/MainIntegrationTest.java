package com.example.topthree;

import com.example.topthree.leaderboard.Leaderboard;
import com.example.topthree.model.RankedEntry;
import com.example.topthree.parser.CsvParser;
import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class MainIntegrationTest {

    private List<String> loadFixture() throws Exception {
        InputStream is = getClass().getResourceAsStream("/sample.csv");
        assertNotNull(is, "sample.csv fixture not found on classpath");
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            return reader.lines().collect(Collectors.toList());
        }
    }

    @Test
    void resultIsNonEmpty() throws Exception {
        List<String> lines = loadFixture();
        List<RankedEntry> result = Leaderboard.from(new CsvParser().parse(lines)).topThree();
        assertFalse(result.isEmpty(), "topThree() should return at least one entry");
    }

    @Test
    void firstEntryHasRankOne() throws Exception {
        List<String> lines = loadFixture();
        List<RankedEntry> result = Leaderboard.from(new CsvParser().parse(lines)).topThree();
        assertEquals(1, result.get(0).rank(), "First entry must have rank 1");
    }

    @Test
    void isTiedFlagsAreConsistent() throws Exception {
        List<String> lines = loadFixture();
        List<RankedEntry> result = Leaderboard.from(new CsvParser().parse(lines)).topThree();

        for (RankedEntry entry : result) {
            long sameScoreAndRank = result.stream()
                    .filter(e -> e.totalScore() == entry.totalScore() && e.rank() == entry.rank())
                    .count();
            boolean expectedTied = sameScoreAndRank > 1;
            assertEquals(expectedTied, entry.isTied(),
                    "isTied flag inconsistent for player " + entry.player().id()
                    + " (totalScore=" + entry.totalScore() + ", rank=" + entry.rank() + ")");
        }
    }

    @Test
    void tiedPlayersAtRankThreeAreIncluded() throws Exception {
        // The fixture has Carol and Dave both with totalScore=130 at rank 3
        List<String> lines = loadFixture();
        List<RankedEntry> result = Leaderboard.from(new CsvParser().parse(lines)).topThree();

        long rank3Count = result.stream().filter(e -> e.rank() == 3).count();
        assertTrue(rank3Count >= 2, "Both tied players at rank 3 should be included");

        result.stream()
              .filter(e -> e.rank() == 3)
              .forEach(e -> assertTrue(e.isTied(), "Rank-3 tied entry should have isTied=true"));
    }
}
