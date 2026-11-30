package com.gridlock.model;

/**
 * Defines card production behavior.
 */
public interface CardEffectStrategy {
    /**
     * Calculates a card's production multiplier.
     *
     * @param card the card producing energy
     * @param context surrounding game and board state
     * @return the production multiplier
     */
    double calculateProductionMultiplier(Card card, EffectContext context);
}
