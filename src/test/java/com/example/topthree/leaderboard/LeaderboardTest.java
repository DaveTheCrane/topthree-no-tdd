package com.example.topthree.leaderboard;

import com.example.topthree.model.Game;
import com.example.topthree.model.GameRecord;
import com.example.topthree.model.Player;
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
}
