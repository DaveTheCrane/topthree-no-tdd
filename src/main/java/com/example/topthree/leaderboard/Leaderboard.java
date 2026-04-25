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
        return Collections.emptyList();
    }
}
