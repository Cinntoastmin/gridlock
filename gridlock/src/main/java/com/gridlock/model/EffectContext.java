package com.gridlock.model;

import java.util.Collections;
import java.util.List;

/**
 * Supplies a card effect with the relevant game and board state.
 */
public final class EffectContext {
    private final GameState gameState;
    private final BoardSlot slot;
    private final List<BoardSlot> neighbors;

    /**
     * Creates an immutable effect context.
     *
     * @param gameState current game state
     * @param slot slot containing the affected card
     * @param neighbors adjacent slots
     */
    public EffectContext(GameState gameState, BoardSlot slot, List<BoardSlot> neighbors) {
        this.gameState = gameState;
        this.slot = slot;
        this.neighbors = Collections.unmodifiableList(neighbors);
    }

    /** @return current game state */
    public GameState getGameState() {
        return gameState;
    }

    /** @return slot containing the affected card */
    public BoardSlot getSlot() {
        return slot;
    }

    /** @return unmodifiable adjacent-slot snapshot */
    public List<BoardSlot> getNeighbors() {
        return neighbors;
    }
}
