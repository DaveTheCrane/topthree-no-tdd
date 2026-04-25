package com.example.topthree;

import com.example.topthree.leaderboard.Leaderboard;
import com.example.topthree.model.RankedEntry;
import com.example.topthree.parser.CsvParser;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public final class Main {
    public static void main(String[] args) {
        if (args.length < 1) {
            System.err.println("Error: no input file specified");
            System.exit(1);
        }
        try {
            List<String> lines = Files.readAllLines(Path.of(args[0]));
            List<RankedEntry> winners = Leaderboard.from(new CsvParser().parse(lines)).topThree();
            winners.forEach(System.out::println);
        } catch (IllegalArgumentException e) {
            System.err.println("Error: " + e.getMessage());
            System.exit(1);
        } catch (IOException e) {
            System.err.println("Error: could not read file: " + e.getMessage());
            System.exit(1);
        }
    }
}
