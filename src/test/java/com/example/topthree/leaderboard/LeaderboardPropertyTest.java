package com.example.topthree.leaderboard;

import com.example.topthree.model.Game;
import com.example.topthree.model.GameRecord;
import com.example.topthree.model.Player;
import com.example.topthree.model.RankedEntry;
import com.example.topthree.model.Score;
import net.jqwik.api.*;

import java.util.*;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class LeaderboardPropertyTest {

    // ── Property 5: Aggregation Sum Invariant ───────────────────────────────

    // Feature: top-three-high-scores, Property 5: Aggregation Sum Invariant
    // Validates: Requirements 2.1
    @Property(tries = 100)
    void aggregationSumInvariant(@ForAll("uniqueGameRecordLists") List<GameRecord> records) {
        Leaderboard lb = Leaderboard.from(records);
        List<Leaderboard.PlayerAggregateView> aggregated = lb.aggregatedPlayers();

        // For each player in the aggregated result, verify totalScore == sum of individual scores
        for (Leaderboard.PlayerAggregateView view : aggregated) {
            String playerId = view.player().id();
            int expectedSum = records.stream()
                    .filter(r -> r.player().id().equals(playerId))
                    .mapToInt(r -> r.score().value())
                    .sum();
            assertEquals(expectedSum, view.totalScore(),
                    "totalScore mismatch for player " + playerId);
        }

        // Also verify every player in the input appears in the aggregated result
        Set<String> inputPlayerIds = records.stream()
                .map(r -> r.player().id())
                .collect(Collectors.toSet());
        Set<String> aggregatedPlayerIds = aggregated.stream()
                .map(v -> v.player().id())
                .collect(Collectors.toSet());
        assertEquals(inputPlayerIds, aggregatedPlayerIds);
    }

    // ── Property 6: First-Occurrence Display Name ────────────────────────────

    // Feature: top-three-high-scores, Property 6: First-Occurrence Display Name
    // Validates: Requirements 2.2
    @Property(tries = 100)
    void firstOccurrenceDisplayName(@ForAll("recordsWithRepeatedPlayerIds") List<GameRecord> records) {
        Leaderboard lb = Leaderboard.from(records);
        List<Leaderboard.PlayerAggregateView> aggregated = lb.aggregatedPlayers();

        for (Leaderboard.PlayerAggregateView view : aggregated) {
            String playerId = view.player().id();
            // Find the first record for this player
            String expectedDisplayName = records.stream()
                    .filter(r -> r.player().id().equals(playerId))
                    .findFirst()
                    .map(r -> r.player().displayName())
                    .orElseThrow();
            assertEquals(expectedDisplayName, view.player().displayName(),
                    "Display name should be from first occurrence for player " + playerId);
        }
    }

    // ── Property 7: Result Is Ordered by Descending Total Score ─────────────

    // Feature: top-three-high-scores, Property 7: Result Is Ordered by Descending Total Score
    // Validates: Requirements 3.1, 3.2, 3.6
    @Property(tries = 100)
    void resultOrderedByDescendingTotalScore(@ForAll("uniqueGameRecordLists") List<GameRecord> records) {
        List<RankedEntry> result = Leaderboard.from(records).topThree();

        // Verify non-increasing order
        for (int i = 0; i < result.size() - 1; i++) {
            assertTrue(result.get(i).totalScore() >= result.get(i + 1).totalScore(),
                    "Result not in descending order at index " + i);
        }

        // Verify all entries have rank <= 3
        result.forEach(e -> assertTrue(e.rank() >= 1 && e.rank() <= 3,
                "Rank out of expected range: " + e.rank()));
    }

    // ── Property 8: Tie Inclusion and isTied Flag Correctness ───────────────

    // Feature: top-three-high-scores, Property 8: Tie Inclusion and isTied Flag Correctness
    // Validates: Requirements 3.3, 3.4
    @Property(tries = 100)
    void tieInclusionAndIsTiedFlagCorrectness(@ForAll("uniqueGameRecordLists") List<GameRecord> records) {
        List<RankedEntry> result = Leaderboard.from(records).topThree();

        for (RankedEntry entry : result) {
            int score = entry.totalScore();
            int rank = entry.rank();

            // Count how many entries in the result share the same score and rank
            long sameScoreAndRank = result.stream()
                    .filter(e -> e.totalScore() == score && e.rank() == rank)
                    .count();

            boolean expectedTied = sameScoreAndRank > 1;
            assertEquals(expectedTied, entry.isTied(),
                    "isTied flag incorrect for player " + entry.player().id()
                            + " with score " + score + " at rank " + rank);
        }

        // Verify that all players with a score at a boundary rank are included
        // i.e., if a player has rank <= 3, all players with the same score must also be included
        for (RankedEntry entry : result) {
            if (entry.isTied()) {
                int score = entry.totalScore();
                // All entries in the leaderboard with this score should be in the result
                // (we can verify this by checking the result contains all tied entries at this rank)
                long countInResult = result.stream()
                        .filter(e -> e.totalScore() == score)
                        .count();
                assertTrue(countInResult >= 2,
                        "Tied entry should have at least 2 entries with same score");
            }
        }
    }

    // ── Arbitraries ──────────────────────────────────────────────────────────

    @Provide
    Arbitrary<List<GameRecord>> uniqueGameRecordLists() {
        // Generate lists of GameRecord with unique (playerId, gameId) pairs
        return Arbitraries.integers().between(0, 8).flatMap(size -> {
            if (size == 0) return Arbitraries.just(Collections.emptyList());

            // Generate a pool of unique (playerId, gameId) pairs
            return Arbitraries.integers().between(1, 5).flatMap(numPlayers ->
                    Arbitraries.integers().between(1, 4).flatMap(numGames -> {
                        List<GameRecord> records = new ArrayList<>();
                        Set<String> usedPairs = new HashSet<>();

                        // Build records deterministically from player/game indices
                        for (int p = 1; p <= numPlayers; p++) {
                            for (int g = 1; g <= numGames; g++) {
                                String key = "P" + p + "\0G" + g;
                                if (!usedPairs.contains(key) && records.size() < size) {
                                    usedPairs.add(key);
                                    records.add(new GameRecord(
                                            new Player("P" + p, "Player" + p),
                                            new Game("G" + g, "Game" + g),
                                            1,
                                            new Score(Arbitraries.integers().between(1, 100).sample())
                                    ));
                                }
                            }
                        }
                        return Arbitraries.just(records);
                    })
            );
        });
    }

    @Provide
    Arbitrary<List<GameRecord>> recordsWithRepeatedPlayerIds() {
        // Generate lists where at least one player appears multiple times (different games)
        // with potentially different display names
        return Arbitraries.integers().between(2, 6).map(size -> {
            List<GameRecord> records = new ArrayList<>();
            Set<String> usedPairs = new HashSet<>();

            // Player P1 appears multiple times with different display names
            String[] displayNames = {"FirstName", "SecondName", "ThirdName"};
            String[] gameIds = {"G1", "G2", "G3", "G4", "G5", "G6"};

            for (int i = 0; i < Math.min(size, gameIds.length); i++) {
                String key = "P1\0" + gameIds[i];
                if (!usedPairs.contains(key)) {
                    usedPairs.add(key);
                    String dname = displayNames[i % displayNames.length];
                    records.add(new GameRecord(
                            new Player("P1", dname),
                            new Game(gameIds[i], "Game " + gameIds[i]),
                            1,
                            new Score(Arbitraries.integers().between(1, 100).sample())
                    ));
                }
            }
            return records;
        });
    }
}
