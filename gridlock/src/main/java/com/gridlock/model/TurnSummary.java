package com.gridlock.model;

/**
 * Describes the production and game state resulting from a completed turn.
 */
public final class TurnSummary {
    private final int turn;
    private final double productionAwarded;
    private final double roundProductionBeforeAward;
    private final double roundProductionAfterAward;
    private final double quota;
    private final int turnsRemaining;
    private final GamePhase resultingPhase;

    /**
     * Creates a summary of one completed turn.
     *
     * @param turn completed turn number
     * @param productionAwarded factory production added at turn end
     * @param roundProductionBeforeAward round production before the turn-end award
     * @param roundProductionAfterAward round production after the turn-end award
     * @param quota production required to meet the round quota
     * @param turnsRemaining turns left when the quota remains unmet
     * @param resultingPhase phase after resolving the turn
     */
    public TurnSummary(
            int turn,
            double productionAwarded,
            double roundProductionBeforeAward,
            double roundProductionAfterAward,
            double quota,
            int turnsRemaining,
            GamePhase resultingPhase) {
        this.turn = turn;
        this.productionAwarded = productionAwarded;
        this.roundProductionBeforeAward = roundProductionBeforeAward;
        this.roundProductionAfterAward = roundProductionAfterAward;
        this.quota = quota;
        this.turnsRemaining = turnsRemaining;
        this.resultingPhase = resultingPhase;
    }

    /** @return completed turn number */
    public int getTurn() {
        return turn;
    }

    /** @return factory production awarded at turn end */
    public double getProductionAwarded() {
        return productionAwarded;
    }

    /** @return round production before the turn-end award */
    public double getRoundProductionBeforeAward() {
        return roundProductionBeforeAward;
    }

    /** @return round production after the turn-end award */
    public double getRoundProductionAfterAward() {
        return roundProductionAfterAward;
    }

    /** @return production required to meet the round quota */
    public double getQuota() {
        return quota;
    }

    /** @return turns left when the quota remains unmet */
    public int getTurnsRemaining() {
        return turnsRemaining;
    }

    /** @return game phase after resolving the turn */
    public GamePhase getResultingPhase() {
        return resultingPhase;
    }
}
