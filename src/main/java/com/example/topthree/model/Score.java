package com.example.topthree.model;

public record Score(int value) {
    public Score {
        if (value < 1 || value > 100)
            throw new IllegalArgumentException("Score out of range [1,100]: " + value);
    }
}
