package com.example.topthree.leaderboard;

import com.example.topthree.model.GameRecord;
import com.example.topthree.model.Player;
import com.example.topthree.model.RankedEntry;

import java.util.LinkedHashMap;
import java.util.List;

/**
 * Aggregates scores by player and computes the top-three ranked result.
 */
public final class Leaderboard {

    private record PlayerAggregate(Player player, int totalScore) {}

    private final LinkedHashMap<String, PlayerAggregate> aggregates;

    private Leaderboard(LinkedHashMap<String, PlayerAggregate> aggregates) {
        this.aggregates = aggregates;
    }

    /**
     * Builds a Leaderboard from a list of GameRecord objects.
     * Aggregates scores by player ID; retains display name from first occurrence.
     *
     * @param records list of game records (must not be null)
     * @return a new Leaderboard instance
     */
    public static Leaderboard from(List<GameRecord> records) {
        return new Leaderboard(new LinkedHashMap<>());
    }

    /**
     * Returns the top-three ranked players, including all tied players at a boundary rank.
     * Result is ordered by descending total score; index 0 = first place.
     *
     * @return ordered list of ranked entries
     */
    public List<RankedEntry> topThree() {
        return List.of();
    }
}
