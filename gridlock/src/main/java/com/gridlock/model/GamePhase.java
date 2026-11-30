package com.gridlock.model;

/**
 * Represents the current phase of a game round.
 */
public enum GamePhase {
    /** Initial card replacement phase. */
    MULLIGAN,
    /** Active card-playing turns. */
    PLAYING,
    /** Post-quota shop and deck upgrades. */
    SHOP,
    /** Phase reached after missing the quota. */
    GAME_OVER
}
