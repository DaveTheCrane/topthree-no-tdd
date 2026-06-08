package com.example.topthree.leaderboard;

import com.example.topthree.model.Game;
import com.example.topthree.model.GameRecord;
import com.example.topthree.model.Player;
import com.example.topthree.model.RankedEntry;
import com.example.topthree.model.Score;
import net.jqwik.api.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Property-based tests for Leaderboard using jqwik.
 */
class LeaderboardPropertyTest {

    // Feature: top-three-high-scores, Property 5: Aggregation Sum Invariant
    /**
     * Validates: Requirements 2.1
     *
     * For any list of GameRecord objects, the totalScore stored in the Leaderboard
     * for each player ID shall equal the arithmetic sum of the score.value() fields
     * across all records with that player ID.
     */
    @Property(tries = 100)
    void aggregationSumInvariant(@ForAll("gameRecordLists") List<GameRecord> records) {
        Leaderboard board = Leaderboard.from(records);

        // Compute expected totals per player
        Map<String, Integer> expectedTotals = new HashMap<>();
        for (GameRecord r : records) {
            expectedTotals.merge(r.player().id(), r.score().value(), Integer::sum);
        }

        // Verify each player's total matches
        for (Map.Entry<String, Integer> entry : expectedTotals.entrySet()) {
            assertEquals(entry.getValue(), board.getPlayerScore(entry.getKey()),
                "Total score mismatch for player " + entry.getKey());
        }
    }

    @Provide
    Arbitrary<List<GameRecord>> gameRecordLists() {
        return Arbitraries.integers().between(1, 10).flatMap(size ->
            validGameRecord().list().ofSize(size)
        );
    }

    Arbitrary<GameRecord> validGameRecord() {
        Arbitrary<String> playerId = Arbitraries.oneOf(
            Arbitraries.just("P1"), Arbitraries.just("P2"),
            Arbitraries.just("P3"), Arbitraries.just("P4"), Arbitraries.just("P5"));
        Arbitrary<String> gameId = Arbitraries.oneOf(
            Arbitraries.just("G1"), Arbitraries.just("G2"),
            Arbitraries.just("G3"), Arbitraries.just("G4"), Arbitraries.just("G5"));
        Arbitrary<Integer> score = Arbitraries.integers().between(1, 100);
        Arbitrary<Integer> hours = Arbitraries.integers().between(1, 100);

        return Combinators.combine(playerId, gameId, score, hours)
            .as((pid, gid, s, h) -> new GameRecord(
                new Player(pid, "Player" + pid),
                new Game(gid, "Game" + gid),
                h,
                new Score(s)));
    }

    // Feature: top-three-high-scores, Property 6: First-Occurrence Display Name
    /**
     * Validates: Requirements 2.2
     *
     * For any list of GameRecord objects where a player ID appears more than once
     * with differing display names, the display name stored in the Leaderboard for
     * that player shall equal the display name from the first record in the list
     * that carries that player ID.
     */
    @Property(tries = 100)
    void firstOccurrenceDisplayName(@ForAll("multipleNameRecords") List<GameRecord> records) {
        Leaderboard board = Leaderboard.from(records);

        // The first record determines the display name for the player
        Map<String, String> expectedNames = new HashMap<>();
        for (GameRecord r : records) {
            expectedNames.putIfAbsent(r.player().id(), r.player().displayName());
        }

        for (Map.Entry<String, String> entry : expectedNames.entrySet()) {
            assertEquals(entry.getValue(), board.getPlayerDisplayName(entry.getKey()),
                "Display name mismatch for player " + entry.getKey());
        }
    }

    @Provide
    Arbitrary<List<GameRecord>> multipleNameRecords() {
        // Generate 2-5 records for the same player with different display names
        Arbitrary<String> playerId = Arbitraries.just("P1-001");
        Arbitrary<List<String>> displayNames = Arbitraries.strings()
            .withCharRange('a', 'z').ofMinLength(3).ofMaxLength(10)
            .list().ofMinSize(2).ofMaxSize(5);
        Arbitrary<Integer> score = Arbitraries.integers().between(1, 100);

        return Combinators.combine(playerId, displayNames, score)
            .as((pid, names, s) -> {
                List<GameRecord> records = new ArrayList<>();
                for (int i = 0; i < names.size(); i++) {
                    records.add(new GameRecord(
                        new Player(pid, names.get(i)),
                        new Game("G" + i, "Game" + i),
                        10,
                        new Score(s)));
                }
                return records;
            });
    }

    // Feature: top-three-high-scores, Property 7: Result Is Ordered by Descending Total Score
    /**
     * Validates: Requirements 3.1, 3.2, 3.6
     *
     * For any Leaderboard, the List<RankedEntry> returned by topThree() shall be sorted
     * in non-increasing order of totalScore — that is, for every adjacent pair of entries
     * at indices i and i+1, entries.get(i).totalScore() >= entries.get(i+1).totalScore().
     * Also verifies: when fewer than 3 distinct players exist, all are returned in descending order.
     */
    @Property(tries = 100)
    void resultIsOrderedByDescendingTotalScore(@ForAll("gameRecordLists") List<GameRecord> records) {
        Leaderboard board = Leaderboard.from(records);
        List<RankedEntry> result = board.topThree();

        for (int i = 0; i < result.size() - 1; i++) {
            assertTrue(result.get(i).totalScore() >= result.get(i + 1).totalScore(),
                "Entries not in descending order at index " + i + ": " +
                result.get(i).totalScore() + " < " + result.get(i + 1).totalScore());
        }
    }

    // Feature: top-three-high-scores, Property 8: Tie Inclusion and isTied Flag Correctness
    /**
     * Validates: Requirements 3.3, 3.4
     *
     * For any Leaderboard where two or more players share the same total score at a rank
     * boundary, topThree() shall include all such tied players in the result, and the isTied
     * flag on every RankedEntry shall be true if and only if at least one other entry in the
     * result shares the same totalScore and rank.
     */
    @Property(tries = 100)
    void tieInclusionAndIsTiedFlagCorrectness(@ForAll("tiedRecordLists") List<GameRecord> records) {
        Leaderboard board = Leaderboard.from(records);
        List<RankedEntry> result = board.topThree();

        // For each entry, isTied should be true iff another entry shares same rank and totalScore
        for (int i = 0; i < result.size(); i++) {
            RankedEntry entry = result.get(i);
            boolean hasMatch = false;
            for (int j = 0; j < result.size(); j++) {
                if (i != j && result.get(j).rank() == entry.rank()
                    && result.get(j).totalScore() == entry.totalScore()) {
                    hasMatch = true;
                    break;
                }
            }
            assertEquals(hasMatch, entry.isTied(),
                "isTied flag incorrect for entry at rank " + entry.rank()
                + " with totalScore " + entry.totalScore());
        }

        // Verify all tied players at rank boundaries are included:
        // Compute expected aggregates
        Map<String, Integer> expectedTotals = new HashMap<>();
        for (GameRecord r : records) {
            expectedTotals.merge(r.player().id(), r.score().value(), Integer::sum);
        }

        // Sort all player scores descending to determine ranks
        List<Integer> allScoresSorted = expectedTotals.values().stream()
            .sorted((a, b) -> Integer.compare(b, a))
            .toList();

        // Determine which scores qualify for rank <= 3 using standard competition ranking
        // Rank is determined by position (1-indexed), ties share rank, next rank skips
        int cutoffScore = Integer.MAX_VALUE;
        int rank = 1;
        for (int i = 0; i < allScoresSorted.size(); i++) {
            if (i > 0 && !allScoresSorted.get(i).equals(allScoresSorted.get(i - 1))) {
                rank = i + 1;
            }
            if (rank > 3) break;
            cutoffScore = allScoresSorted.get(i);
        }

        // Every player whose total score >= cutoffScore (and whose rank <= 3) should be in result
        final int finalCutoff = cutoffScore;
        for (Map.Entry<String, Integer> e : expectedTotals.entrySet()) {
            if (e.getValue() >= finalCutoff && cutoffScore != Integer.MAX_VALUE) {
                boolean found = result.stream()
                    .anyMatch(re -> re.player().id().equals(e.getKey()));
                assertTrue(found,
                    "Player " + e.getKey() + " with totalScore " + e.getValue()
                    + " should be in top-three result (cutoff=" + finalCutoff + ")");
            }
        }
    }

    @Provide
    Arbitrary<List<GameRecord>> tiedRecordLists() {
        // Generate 3-6 players where at least 2 share the same score to create deliberate ties
        return Arbitraries.integers().between(3, 6).flatMap(numPlayers -> {
            Arbitrary<Integer> tiedScore = Arbitraries.integers().between(1, 100);
            Arbitrary<Integer> numTied = Arbitraries.integers().between(2, numPlayers);

            return Combinators.combine(tiedScore, numTied).flatAs((score, tied) -> {
                List<GameRecord> records = new ArrayList<>();
                for (int i = 0; i < numPlayers; i++) {
                    int playerScore;
                    if (i < tied) {
                        playerScore = score;
                    } else {
                        playerScore = Math.max(1, Math.min(100, score - (i - tied + 1) * 10));
                    }
                    records.add(new GameRecord(
                        new Player("P" + i, "Player" + i),
                        new Game("G" + i, "Game" + i),
                        10,
                        new Score(playerScore)));
                }
                return Arbitraries.just(records);
            });
        });
    }
}
