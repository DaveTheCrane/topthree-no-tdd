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
        return new Leaderboard(new LinkedHashMap<>());
    }

    public List<RankedEntry> topThree() {
        return Collections.emptyList();
    }
}
