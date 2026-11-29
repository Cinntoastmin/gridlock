package com.gridlock.model;

/**
 * Effect that leaves card production unchanged.
 */
public final class IdleBonusEffect implements CardEffectStrategy {
    @Override
    public double calculateProductionMultiplier(Card card, EffectContext context) {
        return 1;
    }
}
