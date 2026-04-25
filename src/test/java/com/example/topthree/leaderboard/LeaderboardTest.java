package com.example.topthree.leaderboard;

import com.example.topthree.model.Game;
import com.example.topthree.model.GameRecord;
import com.example.topthree.model.Player;
import com.example.topthree.model.RankedEntry;
import com.example.topthree.model.Score;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class LeaderboardTest {

    private static GameRecord record(String playerId, String displayName, String gameId, int score) {
        return new GameRecord(
                new Player(playerId, displayName),
                new Game(gameId, "Game " + gameId),
                1,
                new Score(score)
        );
    }

    // Single record → totalScore equals that record's score value
    @Test
    void singleRecord_totalScoreEqualsRecordScore() {
        GameRecord rec = record("P1", "Alice", "G1", 42);
        Leaderboard lb = Leaderboard.from(List.of(rec));

        List<Leaderboard.PlayerAggregateView> players = lb.aggregatedPlayers();
        assertEquals(1, players.size());
        assertEquals(42, players.get(0).totalScore());
    }

    // Two records for same player → totalScore equals sum of both scores
    @Test
    void twoRecordsSamePlayer_totalScoreIsSum() {
        Leaderboard lb = Leaderboard.from(List.of(
                record("P1", "Alice", "G1", 30),
                record("P1", "Alice", "G2", 50)
        ));

        List<Leaderboard.PlayerAggregateView> players = lb.aggregatedPlayers();
        assertEquals(1, players.size());
        assertEquals(80, players.get(0).totalScore());
    }

    // Two records for different players → two separate aggregates with correct totals
    @Test
    void twoRecordsDifferentPlayers_twoAggregatesWithCorrectTotals() {
        Leaderboard lb = Leaderboard.from(List.of(
                record("P1", "Alice", "G1", 40),
                record("P2", "Bob",   "G1", 60)
        ));

        List<Leaderboard.PlayerAggregateView> players = lb.aggregatedPlayers();
        assertEquals(2, players.size());

        Leaderboard.PlayerAggregateView alice = players.stream()
                .filter(p -> p.player().id().equals("P1")).findFirst().orElseThrow();
        Leaderboard.PlayerAggregateView bob = players.stream()
                .filter(p -> p.player().id().equals("P2")).findFirst().orElseThrow();

        assertEquals(40, alice.totalScore());
        assertEquals(60, bob.totalScore());
    }

    // Display name taken from first occurrence when player appears with different names
    @Test
    void displayNameFromFirstOccurrence() {
        Leaderboard lb = Leaderboard.from(List.of(
                record("P1", "FirstName", "G1", 10),
                record("P1", "SecondName", "G2", 20)
        ));

        List<Leaderboard.PlayerAggregateView> players = lb.aggregatedPlayers();
        assertEquals(1, players.size());
        assertEquals("FirstName", players.get(0).player().displayName());
        assertEquals(30, players.get(0).totalScore());
    }

    // ── topThree() unit tests ────────────────────────────────────────────────

    // 0 players → empty list
    @Test
    void topThree_noPlayers_returnsEmptyList() {
        Leaderboard lb = Leaderboard.from(List.of());
        assertTrue(lb.topThree().isEmpty());
    }

    // 1 player → list of one entry, rank = 1, isTied = false
    @Test
    void topThree_onePlayer_rankOneNotTied() {
        Leaderboard lb = Leaderboard.from(List.of(record("P1", "Alice", "G1", 50)));
        List<RankedEntry> result = lb.topThree();
        assertEquals(1, result.size());
        assertEquals(1, result.get(0).rank());
        assertFalse(result.get(0).isTied());
        assertEquals(50, result.get(0).totalScore());
    }

    // 2 players, distinct scores → two entries, correct ranks, isTied = false
    @Test
    void topThree_twoPlayersDistinctScores_correctRanksNotTied() {
        Leaderboard lb = Leaderboard.from(List.of(
                record("P1", "Alice", "G1", 70),
                record("P2", "Bob",   "G1", 40)
        ));
        List<RankedEntry> result = lb.topThree();
        assertEquals(2, result.size());
        assertEquals(1, result.get(0).rank());
        assertFalse(result.get(0).isTied());
        assertEquals(2, result.get(1).rank());
        assertFalse(result.get(1).isTied());
        assertTrue(result.get(0).totalScore() > result.get(1).totalScore());
    }

    // 3 players, distinct scores → exactly three entries, ranks 1/2/3, isTied = false
    @Test
    void topThree_threePlayersDistinctScores_ranksOneTwoThreeNotTied() {
        Leaderboard lb = Leaderboard.from(List.of(
                record("P1", "Alice",   "G1", 90),
                record("P2", "Bob",     "G1", 60),
                record("P3", "Charlie", "G1", 30)
        ));
        List<RankedEntry> result = lb.topThree();
        assertEquals(3, result.size());
        assertEquals(1, result.get(0).rank());
        assertEquals(2, result.get(1).rank());
        assertEquals(3, result.get(2).rank());
        result.forEach(e -> assertFalse(e.isTied()));
    }

    // 4 players, distinct scores → exactly three entries (4th excluded)
    @Test
    void topThree_fourPlayersDistinctScores_onlyTopThreeReturned() {
        Leaderboard lb = Leaderboard.from(List.of(
                record("P1", "Alice",   "G1", 90),
                record("P2", "Bob",     "G1", 70),
                record("P3", "Charlie", "G1", 50),
                record("P4", "Dave",    "G1", 20)
        ));
        List<RankedEntry> result = lb.topThree();
        assertEquals(3, result.size());
        assertTrue(result.stream().noneMatch(e -> e.player().id().equals("P4")));
    }

    // Tie at rank 3 boundary → all tied players included, isTied = true for tied entries
    @Test
    void topThree_tieAtRankThreeBoundary_allTiedPlayersIncluded() {
        Leaderboard lb = Leaderboard.from(List.of(
                record("P1", "Alice",   "G1", 90),
                record("P2", "Bob",     "G1", 70),
                record("P3", "Charlie", "G1", 50),
                record("P4", "Dave",    "G1", 50)  // ties with P3 at rank 3
        ));
        List<RankedEntry> result = lb.topThree();
        // P3 and P4 both have rank 3, so all 4 players are included
        assertEquals(4, result.size());
        assertEquals(1, result.get(0).rank());
        assertFalse(result.get(0).isTied());
        assertEquals(2, result.get(1).rank());
        assertFalse(result.get(1).isTied());
        // Both rank-3 entries should be tied
        List<RankedEntry> rank3 = result.stream().filter(e -> e.rank() == 3).toList();
        assertEquals(2, rank3.size());
        rank3.forEach(e -> assertTrue(e.isTied()));
    }

    // Tie at rank 1 (all players share same score) → all included, all isTied = true
    @Test
    void topThree_allPlayersShareSameScore_allIncludedAllTied() {
        Leaderboard lb = Leaderboard.from(List.of(
                record("P1", "Alice",   "G1", 50),
                record("P2", "Bob",     "G1", 50),
                record("P3", "Charlie", "G1", 50)
        ));
        List<RankedEntry> result = lb.topThree();
        assertEquals(3, result.size());
        result.forEach(e -> {
            assertEquals(1, e.rank());
            assertTrue(e.isTied());
        });
    }

    // No secondary sort applied — ordering among tied entries is unspecified;
    // just verify all tied entries are present
    @Test
    void topThree_tiedEntries_allPresentRegardlessOfOrder() {
        Leaderboard lb = Leaderboard.from(List.of(
                record("P1", "Alice", "G1", 80),
                record("P2", "Bob",   "G1", 80),
                record("P3", "Carol", "G1", 80)
        ));
        List<RankedEntry> result = lb.topThree();
        assertEquals(3, result.size());
        List<String> ids = result.stream().map(e -> e.player().id()).toList();
        assertTrue(ids.containsAll(List.of("P1", "P2", "P3")));
    }
}
