package com.example.topthree.leaderboard;

import com.example.topthree.model.GameRecord;
import com.example.topthree.model.Player;
import com.example.topthree.model.RankedEntry;

import java.util.ArrayList;
import java.util.Collections;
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
        if (aggregates.isEmpty()) {
            return List.of();
        }

        // Sort by descending totalScore
        List<PlayerAggregate> sorted = aggregates.values().stream()
            .sorted((a, b) -> Integer.compare(b.totalScore(), a.totalScore()))
            .toList();

        // Assign ranks and determine which entries to include (rank <= 3)
        List<RankedEntry> result = new ArrayList<>();
        int rank = 1;
        for (int i = 0; i < sorted.size(); i++) {
            // If not the first entry and score differs from previous, update rank
            if (i > 0 && sorted.get(i).totalScore() != sorted.get(i - 1).totalScore()) {
                rank = i + 1;
            }
            if (rank > 3) break;
            result.add(new RankedEntry(sorted.get(i).player(), sorted.get(i).totalScore(), rank, false));
        }

        // Set isTied flag: true if another entry shares same rank and totalScore
        for (int i = 0; i < result.size(); i++) {
            boolean tied = false;
            for (int j = 0; j < result.size(); j++) {
                if (i != j && result.get(i).rank() == result.get(j).rank()
                    && result.get(i).totalScore() == result.get(j).totalScore()) {
                    tied = true;
                    break;
                }
            }
            if (tied) {
                result.set(i, new RankedEntry(result.get(i).player(), result.get(i).totalScore(), result.get(i).rank(), true));
            }
        }

        return Collections.unmodifiableList(result);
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
