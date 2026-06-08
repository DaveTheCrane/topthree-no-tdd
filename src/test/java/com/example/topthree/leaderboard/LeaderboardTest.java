package com.example.topthree.leaderboard;

import com.example.topthree.model.Game;
import com.example.topthree.model.GameRecord;
import com.example.topthree.model.Player;
import com.example.topthree.model.RankedEntry;
import com.example.topthree.model.Score;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for Leaderboard aggregation logic.
 * Validates Requirements 2.1, 2.2, 2.3.
 */
class LeaderboardTest {

    // ── Helper ──────────────────────────────────────────────────────────────

    private GameRecord record(String playerId, String displayName, String gameId, int score) {
        return new GameRecord(
            new Player(playerId, displayName),
            new Game(gameId, "Game"),
            10,
            new Score(score)
        );
    }

    // ── Aggregation Tests ───────────────────────────────────────────────────

    @Test
    @DisplayName("Single record → totalScore equals that record's score value")
    void singleRecord_totalScoreEqualsRecordScore() {
        GameRecord r = record("P1", "Alice", "G1", 42);

        Leaderboard board = Leaderboard.from(List.of(r));

        assertEquals(42, board.getPlayerScore("P1"));
    }

    @Test
    @DisplayName("Two records for same player → totalScore equals sum of both scores")
    void twoRecordsSamePlayer_totalScoreIsSum() {
        GameRecord r1 = record("P1", "Alice", "G1", 30);
        GameRecord r2 = record("P1", "Alice", "G2", 50);

        Leaderboard board = Leaderboard.from(List.of(r1, r2));

        assertEquals(80, board.getPlayerScore("P1"));
        assertEquals(1, board.playerCount());
    }

    @Test
    @DisplayName("Two records for different players → two separate aggregates with correct totals")
    void twoRecordsDifferentPlayers_separateAggregates() {
        GameRecord r1 = record("P1", "Alice", "G1", 25);
        GameRecord r2 = record("P2", "Bob", "G1", 60);

        Leaderboard board = Leaderboard.from(List.of(r1, r2));

        assertEquals(2, board.playerCount());
        assertEquals(25, board.getPlayerScore("P1"));
        assertEquals(60, board.getPlayerScore("P2"));
    }

    @Test
    @DisplayName("Display name taken from first occurrence when player appears with different names")
    void displayName_firstOccurrenceRetained() {
        GameRecord r1 = record("P1", "OriginalName", "G1", 20);
        GameRecord r2 = record("P1", "UpdatedName", "G2", 30);

        Leaderboard board = Leaderboard.from(List.of(r1, r2));

        assertEquals("OriginalName", board.getPlayerDisplayName("P1"));
        assertEquals(50, board.getPlayerScore("P1"));
    }

    // ── topThree() Tests ────────────────────────────────────────────────────

    @Test
    @DisplayName("topThree: 0 players → empty list")
    void topThree_zeroPlayers_emptyList() {
        Leaderboard board = Leaderboard.from(List.of());

        List<RankedEntry> result = board.topThree();

        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("topThree: 1 player → list of one entry, rank = 1, isTied = false")
    void topThree_onePlayer_singleEntryRankOne() {
        Leaderboard board = Leaderboard.from(List.of(
            record("P1", "Alice", "G1", 50)
        ));

        List<RankedEntry> result = board.topThree();

        assertEquals(1, result.size());
        assertEquals(1, result.get(0).rank());
        assertFalse(result.get(0).isTied());
        assertEquals("P1", result.get(0).player().id());
        assertEquals(50, result.get(0).totalScore());
    }

    @Test
    @DisplayName("topThree: 2 players, distinct scores → two entries, correct ranks, isTied = false")
    void topThree_twoPlayersDistinctScores_correctRanks() {
        Leaderboard board = Leaderboard.from(List.of(
            record("P1", "Alice", "G1", 30),
            record("P2", "Bob", "G1", 70)
        ));

        List<RankedEntry> result = board.topThree();

        assertEquals(2, result.size());
        // First place
        assertEquals(1, result.get(0).rank());
        assertEquals(70, result.get(0).totalScore());
        assertFalse(result.get(0).isTied());
        // Second place
        assertEquals(2, result.get(1).rank());
        assertEquals(30, result.get(1).totalScore());
        assertFalse(result.get(1).isTied());
    }

    @Test
    @DisplayName("topThree: 3 players, distinct scores → exactly three entries, ranks 1/2/3, isTied = false")
    void topThree_threePlayersDistinctScores_threeEntriesCorrectRanks() {
        Leaderboard board = Leaderboard.from(List.of(
            record("P1", "Alice", "G1", 90),
            record("P2", "Bob", "G1", 60),
            record("P3", "Carol", "G1", 30)
        ));

        List<RankedEntry> result = board.topThree();

        assertEquals(3, result.size());
        assertEquals(1, result.get(0).rank());
        assertEquals(90, result.get(0).totalScore());
        assertFalse(result.get(0).isTied());
        assertEquals(2, result.get(1).rank());
        assertEquals(60, result.get(1).totalScore());
        assertFalse(result.get(1).isTied());
        assertEquals(3, result.get(2).rank());
        assertEquals(30, result.get(2).totalScore());
        assertFalse(result.get(2).isTied());
    }

    @Test
    @DisplayName("topThree: 4 players, distinct scores → exactly three entries (4th excluded)")
    void topThree_fourPlayersDistinctScores_fourthExcluded() {
        Leaderboard board = Leaderboard.from(List.of(
            record("P1", "Alice", "G1", 80),
            record("P2", "Bob", "G1", 60),
            record("P3", "Carol", "G1", 40),
            record("P4", "Dave", "G1", 20)
        ));

        List<RankedEntry> result = board.topThree();

        assertEquals(3, result.size());
        assertEquals(1, result.get(0).rank());
        assertEquals(2, result.get(1).rank());
        assertEquals(3, result.get(2).rank());
        // Verify 4th player is not included
        assertTrue(result.stream().noneMatch(e -> e.player().id().equals("P4")));
    }

    @Test
    @DisplayName("topThree: tie at rank 3 boundary → all tied players included, isTied = true for tied entries")
    void topThree_tieAtRankThreeBoundary_allTiedIncluded() {
        Leaderboard board = Leaderboard.from(List.of(
            record("P1", "Alice", "G1", 90),
            record("P2", "Bob", "G1", 70),
            record("P3", "Carol", "G1", 50),
            record("P4", "Dave", "G1", 50)
        ));

        List<RankedEntry> result = board.topThree();

        assertEquals(4, result.size());
        // First and second place are not tied
        assertEquals(1, result.get(0).rank());
        assertFalse(result.get(0).isTied());
        assertEquals(2, result.get(1).rank());
        assertFalse(result.get(1).isTied());
        // Third place is tied
        assertEquals(3, result.get(2).rank());
        assertTrue(result.get(2).isTied());
        assertEquals(50, result.get(2).totalScore());
        assertEquals(3, result.get(3).rank());
        assertTrue(result.get(3).isTied());
        assertEquals(50, result.get(3).totalScore());
    }

    @Test
    @DisplayName("topThree: tie at rank 1 (all players share same score) → all included, all isTied = true")
    void topThree_tieAtRankOne_allIncludedAllTied() {
        Leaderboard board = Leaderboard.from(List.of(
            record("P1", "Alice", "G1", 50),
            record("P2", "Bob", "G1", 50),
            record("P3", "Carol", "G1", 50)
        ));

        List<RankedEntry> result = board.topThree();

        assertEquals(3, result.size());
        for (RankedEntry entry : result) {
            assertEquals(1, entry.rank());
            assertEquals(50, entry.totalScore());
            assertTrue(entry.isTied());
        }
    }

    @Test
    @DisplayName("topThree: no secondary sort — tied entries exist but ordering among them is unspecified")
    void topThree_noSecondarySort_tiedEntriesExistOrderUnspecified() {
        Leaderboard board = Leaderboard.from(List.of(
            record("P1", "Alice", "G1", 80),
            record("P2", "Bob", "G1", 50),
            record("P3", "Carol", "G1", 50)
        ));

        List<RankedEntry> result = board.topThree();

        assertEquals(3, result.size());
        // First place is Alice
        assertEquals(1, result.get(0).rank());
        assertEquals(80, result.get(0).totalScore());
        // Two tied entries at rank 2 exist — verify both are present without asserting order
        List<RankedEntry> tiedEntries = result.stream()
            .filter(e -> e.rank() == 2)
            .toList();
        assertEquals(2, tiedEntries.size());
        assertTrue(tiedEntries.stream().allMatch(RankedEntry::isTied));
        assertTrue(tiedEntries.stream().allMatch(e -> e.totalScore() == 50));
        // Both P2 and P3 are present (unspecified order)
        assertTrue(tiedEntries.stream().anyMatch(e -> e.player().id().equals("P2")));
        assertTrue(tiedEntries.stream().anyMatch(e -> e.player().id().equals("P3")));
    }
}
