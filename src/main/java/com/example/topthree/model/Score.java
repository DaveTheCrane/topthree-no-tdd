package com.example.topthree.model;

/**
 * A normalised score value in the range [1, 100].
 */
public record Score(int value) {
    public Score {
        if (value < 1 || value > 100)
            throw new IllegalArgumentException("Score out of range [1,100]: " + value);
    }
}
