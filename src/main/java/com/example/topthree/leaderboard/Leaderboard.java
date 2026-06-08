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
        LinkedHashMap<String, PlayerAggregate> aggregates = new LinkedHashMap<>();
        for (GameRecord record : records) {
            String playerId = record.player().id();
            aggregates.merge(playerId,
                new PlayerAggregate(record.player(), record.score().value()),
                (existing, incoming) -> new PlayerAggregate(existing.player(), existing.totalScore() + incoming.totalScore())
            );
        }
        return new Leaderboard(aggregates);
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

    // Package-private for testing aggregation before topThree() is fully implemented
    int getPlayerScore(String playerId) {
        PlayerAggregate agg = aggregates.get(playerId);
        return agg != null ? agg.totalScore() : -1;
    }

    // Package-private for testing aggregation before topThree() is fully implemented
    String getPlayerDisplayName(String playerId) {
        PlayerAggregate agg = aggregates.get(playerId);
        return agg != null ? agg.player().displayName() : null;
    }

    // Package-private for testing — returns the number of aggregated players
    int playerCount() {
        return aggregates.size();
    }
}
