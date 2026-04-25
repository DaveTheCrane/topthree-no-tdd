package com.example.topthree.leaderboard;

import com.example.topthree.model.Game;
import com.example.topthree.model.GameRecord;
import com.example.topthree.model.Player;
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
}
