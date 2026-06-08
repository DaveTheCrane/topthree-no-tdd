package com.example.topthree;

import com.example.topthree.leaderboard.Leaderboard;
import com.example.topthree.model.GameRecord;
import com.example.topthree.model.RankedEntry;
import com.example.topthree.parser.CsvParser;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Entry point for the Top Three High Scores application.
 */
public final class Main {

    public static void main(String[] args) {
        if (args.length < 1) {
            System.err.println("Usage: java Main <csv-file-path>");
            System.exit(1);
        }

        try {
            List<String> lines = Files.readAllLines(Path.of(args[0]));
            List<GameRecord> records = new CsvParser().parse(lines);
            List<RankedEntry> winners = Leaderboard.from(records).topThree();
            winners.forEach(System.out::println);
        } catch (IllegalArgumentException e) {
            System.err.println("Error: " + e.getMessage());
            System.exit(1);
        } catch (IOException e) {
            System.err.println("Error reading file: " + e.getMessage());
            System.exit(1);
        }
    }
}
