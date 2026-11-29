package com.gridlock.model;

/**
 * Identifies the available cards and their base properties.
 */
public enum CardType {
    /** Card that produces factory resources. */
    PRODUCTION("Production Building", "Produces 1 production per turn and level.", 1),
    /** Card that boosts adjacent production buildings. */
    ENHANCER("Enhancement Building", "Adds 50% production to adjacent buildings per level.", 0),
    /** Card that upgrades an existing building. */
    AUGMENT("Augment", "Adds one level to a building on the board.", 0),
    /** Card that immediately converts factory production to round production. */
    OVERCLOCK("Overclock", "Immediately adds current factory production to this round.", 0);

    private final String displayName;
    private final String description;
    private final int baseProduction;

    /**
     * Creates a card type.
     *
     * @param displayName user-facing name
     * @param description short rules description
     * @param baseProduction base production value
     */
    CardType(String displayName, String description, int baseProduction) {
        this.displayName = displayName;
        this.description = description;
        this.baseProduction = baseProduction;
    }

    /** @return user-facing name */
    public String getDisplayName() {
        return displayName;
    }

    /** @return short rules description */
    public String getDescription() {
        return description;
    }

    /** @return base production value */
    public int getBaseProduction() {
        return baseProduction;
    }
}
