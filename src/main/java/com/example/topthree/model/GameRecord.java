package com.example.topthree.model;

/**
 * One row of the CSV file: a player's score for a specific game in a given week.
 */
public record GameRecord(Player player, Game game, int hoursPlayed, Score score) {}
