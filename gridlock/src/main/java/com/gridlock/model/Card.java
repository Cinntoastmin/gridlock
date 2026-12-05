package com.gridlock.model;

import java.util.UUID;

/**
 * Represents a card, including its type, level, and production behavior.
 */
public final class Card {
    private final UUID id;
    private final CardType type;
    private final CardEffectStrategy effect;
    private int level;

    /**
     * Creates a level-one card of the requested type.
     *
     * @param type card type
     */
    public Card(CardType type) {
        this(UUID.randomUUID(), type, 1);
    }

    private Card(UUID id, CardType type, int level) {
        this.id = id;
        this.type = type;
        this.level = level;
        this.effect = type == CardType.PRODUCTION ? new NeighborEffect() : new IdleBonusEffect();
    }

    /** @return the card's unique identifier */
    public UUID getId() {
        return id;
    }

    /** @return the card type */
    public CardType getType() {
        return type;
    }

    /** @return the display name */
    public String getName() {
        return type.getDisplayName();
    }

    /** @return the current level */
    public int getLevel() {
        return level;
    }

    /** @return base production multiplied by the card level */
    public int getBaseProduction() {
        return type.getBaseProduction() * level;
    }

    /**
     * Calculates production for this card in the supplied context.
     *
     * @param context board and game state used by the effect
     * @return production per second
     */
    public double productionPerSecond(EffectContext context) {
        return getBaseProduction() * effect.calculateProductionMultiplier(this, context);
    }

    /**
     * Raises the level of a building card.
     *
     * @throws IllegalStateException if this card is not upgradeable
     */
    public void upgrade() {
        if (type == CardType.AUGMENT || type == CardType.OVERCLOCK) {
            throw new IllegalStateException("Only building cards can be upgraded.");
        }
        level++;
    }

    /** @return enhancement bonus for an enhancer, otherwise zero */
    public double getEnhancementBonus() {
        return type == CardType.ENHANCER ? 0.5 * level : 0;
    }

    /**    (non-Javadoc)
     * returns a string representation of the card object. overrides the natural toString method.
     * 
     * @see java.lang.Object#toString()
     */
    @Override
    public String toString() {
        return getName() + " (Lv. " + level + ")";
    }
}
