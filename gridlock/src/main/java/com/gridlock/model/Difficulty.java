package com.gridlock.model;

/**
 * Defines a difficulty level and its round settings.
 */
public enum Difficulty {
    /** Easier quota scaling and turn count. */
    EASY("Easy", 1.5, 2),
    /** Standard quota scaling and turn count. */
    MEDIUM("Medium", 2.0, 1),
    /** Higher quota scaling and turn count. */
    HARD("Hard", 2.5, 2);

    private final String displayName;
    private final double quotaMultiplier;
    private final int nextRoundTurns;

    /**
     * Creates a difficulty level.
     *
     * @param displayName user-facing name
     * @param quotaMultiplier multiplier applied to the next quota
     * @param nextRoundTurns turns available in the next round
     */
    Difficulty(String displayName, double quotaMultiplier, int nextRoundTurns) {
        this.displayName = displayName;
        this.quotaMultiplier = quotaMultiplier;
        this.nextRoundTurns = nextRoundTurns;
    }

    /** @return user-facing name */
    public String getDisplayName() {
        return displayName;
    }

    /** @return multiplier applied to the next quota */
    public double getQuotaMultiplier() {
        return quotaMultiplier;
    }

    /** @return turns available in the next round */
    public int getNextRoundTurns() {
        return nextRoundTurns;
    }

    @Override
    /**    (non-Javadoc)
     * overrides the default to string to return the displayName of the difficulty
     * 
     * @see java.lang.Enum.toString()
     */
    public String toString() {
        return displayName;
    }
}
