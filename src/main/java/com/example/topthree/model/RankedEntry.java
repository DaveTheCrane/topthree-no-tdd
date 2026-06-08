package com.example.topthree.model;

/**
 * A result record pairing a Player with their total score, their rank position (1-based),
 * and a boolean isTied flag that is true when at least one other entry shares the same
 * total score at the same rank.
 */
public record RankedEntry(Player player, int totalScore, int rank, boolean isTied) {}
