package com.fpms.domain;

public enum PitchSize {
    FIVE_A_SIDE("5-a-side", 10),
    SEVEN_A_SIDE("7-a-side", 14),
    ELEVEN_A_SIDE("11-a-side", 22);

    public static final int MAX_CAPACITY = 30;

    private final String label;
    private final int minPlayers;

    PitchSize(String label, int minPlayers) {
        this.label = label;
        this.minPlayers = minPlayers;
    }

    public String getLabel() {
        return label;
    }

    public int getMinPlayers() {
        return minPlayers;
    }
}
