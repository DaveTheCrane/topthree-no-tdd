package com.example.topthree.leaderboard;

import com.example.topthree.model.GameRecord;
import com.example.topthree.model.Player;
import com.example.topthree.model.RankedEntry;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;

public final class Leaderboard {

    private record PlayerAggregate(Player player, int totalScore) {}

    private final LinkedHashMap<String, PlayerAggregate> aggregates;

    private Leaderboard(LinkedHashMap<String, PlayerAggregate> aggregates) {
        this.aggregates = aggregates;
    }

    public static Leaderboard from(List<GameRecord> records) {
        LinkedHashMap<String, PlayerAggregate> aggregates = new LinkedHashMap<>();
        for (GameRecord record : records) {
            String playerId = record.player().id();
            PlayerAggregate existing = aggregates.get(playerId);
            if (existing == null) {
                aggregates.put(playerId, new PlayerAggregate(record.player(), record.score().value()));
            } else {
                aggregates.put(playerId, new PlayerAggregate(existing.player(), existing.totalScore() + record.score().value()));
            }
        }
        return new Leaderboard(aggregates);
    }

    /** Package-private accessor for testing aggregation results. */
    LinkedHashMap<String, PlayerAggregate> aggregates() {
        return aggregates;
    }

    /** Package-private accessor to expose PlayerAggregate for tests. */
    record PlayerAggregateView(Player player, int totalScore) {}

    List<PlayerAggregateView> aggregatedPlayers() {
        List<PlayerAggregateView> result = new java.util.ArrayList<>();
        for (PlayerAggregate agg : aggregates.values()) {
            result.add(new PlayerAggregateView(agg.player(), agg.totalScore()));
        }
        return result;
    }

    public List<RankedEntry> topThree() {
        // 1. Sort aggregates by descending totalScore
        List<PlayerAggregate> sorted = aggregates.values().stream()
                .sorted((a, b) -> Integer.compare(b.totalScore(), a.totalScore()))
                .toList();

        if (sorted.isEmpty()) {
            return Collections.emptyList();
        }

        // 2. Assign 1-based ranks (tied players share the same rank)
        //    Include all players whose rank <= 3
        List<PlayerAggregate> included = new java.util.ArrayList<>();
        int rank = 0;
        int prevScore = Integer.MAX_VALUE;
        int currentRank = 0;
        for (PlayerAggregate agg : sorted) {
            rank++;
            if (agg.totalScore() != prevScore) {
                currentRank = rank;
                prevScore = agg.totalScore();
            }
            if (currentRank > 3) {
                break;
            }
            included.add(agg);
        }

        // 3. Assign ranks and determine isTied
        //    isTied = true iff at least one other entry in the result shares the same totalScore
        List<RankedEntry> result = new java.util.ArrayList<>();
        int r = 0;
        int prev = Integer.MAX_VALUE;
        int assignedRank = 0;
        for (int i = 0; i < included.size(); i++) {
            r++;
            PlayerAggregate agg = included.get(i);
            if (agg.totalScore() != prev) {
                assignedRank = r;
                prev = agg.totalScore();
            }
            // Count how many entries share this totalScore in the included list
            final int score = agg.totalScore();
            long sameScoreCount = included.stream().filter(a -> a.totalScore() == score).count();
            boolean isTied = sameScoreCount > 1;
            result.add(new RankedEntry(agg.player(), agg.totalScore(), assignedRank, isTied));
        }

        return Collections.unmodifiableList(result);
    }
}
