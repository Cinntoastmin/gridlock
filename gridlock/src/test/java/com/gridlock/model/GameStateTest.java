package com.gridlock.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import org.junit.Test;

public class GameStateTest {
    @Test
    public void defaultConstructorCreatesACompleteStartingGame() {
        GameState state = new GameState();

        assertEquals(GamePhase.MULLIGAN, state.getPhase());
        assertEquals(4, state.getHand().size());
        assertEquals(10, state.getAllCards().size());
    }

    @Test
    public void startsWithTheSpecifiedDeckAndReplacesMulliganCardsBeforeReturningThem() {
        GameState state = new GameState(new Random(5));
        assertEquals(10, state.getAllCards().size());
        assertEquals(4, state.getHand().size());
        assertEquals(4, countCards(state, CardType.PRODUCTION));
        assertEquals(3, countCards(state, CardType.ENHANCER));
        assertEquals(2, countCards(state, CardType.AUGMENT));
        assertEquals(1, countCards(state, CardType.OVERCLOCK));

        List<UUID> mulligan = new ArrayList<>();
        for (Card card : state.getHand()) {
            mulligan.add(card.getId());
        }

        assertTrue(state.finishMulligan(mulligan));
        assertEquals(GamePhase.PLAYING, state.getPhase());
        assertEquals(4, state.getHand().size());
        assertEquals(10, state.getAllCards().size());
    }

    @Test
    public void missingQuotaAfterTheFinalTurnEndsTheGame() {
        GameState state = new GameState(new Random(5));
        assertTrue(state.finishMulligan(new ArrayList<UUID>()));

        state.endTurn();
        assertEquals(2, state.getTurn());
        state.endTurn();
        assertEquals(3, state.getTurn());
        state.endTurn();

        assertEquals(GamePhase.GAME_OVER, state.getPhase());
        assertEquals(0, state.getRoundProduction(), 0.0001);
        TurnSummary summary = state.consumeTurnSummary();
        assertNotNull(summary);
        assertEquals(3, summary.getTurn());
        assertEquals(0, summary.getTurnsRemaining());
        assertEquals(GamePhase.GAME_OVER, summary.getResultingPhase());
        assertEquals(0, summary.getRoundProductionAfterAward(), 0.0001);
        assertNull(state.consumeTurnSummary());
    }

    @Test
    public void manualTurnEndCreatesAndConsumesASummaryOfTheProductionAward() {
        GameState state = new GameState(new Random(5));
        assertTrue(state.getBoard().placeCard(new Card(CardType.PRODUCTION), 0, 0));
        assertTrue(state.finishMulligan(new ArrayList<UUID>()));

        state.endTurn();

        TurnSummary summary = state.consumeTurnSummary();
        assertNotNull(summary);
        assertEquals(1, summary.getTurn());
        assertEquals(1.0, summary.getProductionAwarded(), 0.0001);
        assertEquals(0.0, summary.getRoundProductionBeforeAward(), 0.0001);
        assertEquals(1.0, summary.getRoundProductionAfterAward(), 0.0001);
        assertEquals(GameState.INITIAL_QUOTA, summary.getQuota(), 0.0001);
        assertEquals(2, summary.getTurnsRemaining());
        assertEquals(GamePhase.PLAYING, summary.getResultingPhase());
        assertNull(state.consumeTurnSummary());
    }

    @Test
    public void exhaustingActionsCreatesASummaryForTheAutomaticallyCompletedTurn() {
        GameState state = stateWithHand(CardType.PRODUCTION, CardType.ENHANCER);
        Card production = cardInHand(state, CardType.PRODUCTION);
        Card enhancer = cardInHand(state, CardType.ENHANCER);
        assertTrue(state.finishMulligan(new ArrayList<UUID>()));

        assertTrue(state.placeCard(production.getId(), 0, 0));
        assertNull(state.consumeTurnSummary());
        assertTrue(state.placeCard(enhancer.getId(), 2, 2));

        double factoryProduction = state.getFactoryProduction();
        TurnSummary summary = state.consumeTurnSummary();
        assertNotNull(summary);
        assertEquals(1, summary.getTurn());
        assertEquals(factoryProduction, summary.getProductionAwarded(), 0.0001);
        assertEquals(0.0, summary.getRoundProductionBeforeAward(), 0.0001);
        assertEquals(factoryProduction, summary.getRoundProductionAfterAward(), 0.0001);
        assertEquals(2, summary.getTurnsRemaining());
        assertEquals(GamePhase.PLAYING, summary.getResultingPhase());
    }

    @Test
    public void overclockProductionIsNotIncludedInTheTurnEndProductionAward() {
        GameState state = stateWithHand(CardType.OVERCLOCK, CardType.PRODUCTION);
        Card overclock = cardInHand(state, CardType.OVERCLOCK);
        Card production = cardInHand(state, CardType.PRODUCTION);
        assertTrue(state.getBoard().placeCard(new Card(CardType.PRODUCTION), 0, 0));
        assertTrue(state.finishMulligan(new ArrayList<UUID>()));

        assertTrue(state.playOverclock(overclock.getId()));
        assertEquals(1.0, state.getRoundProduction(), 0.0001);
        assertNull(state.consumeTurnSummary());

        double productionBeforeAward = state.getRoundProduction();
        assertTrue(state.placeCard(production.getId(), 0, 1));

        double factoryProduction = state.getFactoryProduction();
        TurnSummary summary = state.consumeTurnSummary();
        assertNotNull(summary);
        assertEquals(factoryProduction, summary.getProductionAwarded(), 0.0001);
        assertEquals(productionBeforeAward, summary.getRoundProductionBeforeAward(), 0.0001);
        assertEquals(productionBeforeAward + factoryProduction,
                summary.getRoundProductionAfterAward(), 0.0001);
    }

    @Test
    public void playAgainStartsAFreshGameAndAllowsDifficultySelection() {
        GameState state = gameOverState();
        assertEquals(3, state.getActionsPerTurn());
        assertEquals(4, state.getBoard().getRows());
        Set<UUID> previousCardIds = new HashSet<>();
        for (Card card : state.getAllCards()) {
            previousCardIds.add(card.getId());
        }

        assertTrue(state.playAgain());

        assertEquals(GamePhase.MULLIGAN, state.getPhase());
        assertEquals(1, state.getRound());
        assertEquals(1, state.getTurn());
        assertEquals(GameState.INITIAL_TURNS, state.getTurnsThisRound());
        assertEquals(GameState.INITIAL_QUOTA, state.getQuota(), 0.0001);
        assertEquals(0.0, state.getRoundProduction(), 0.0001);
        assertEquals(0.0, state.getShopProduction(), 0.0001);
        assertEquals(0, state.getCardsPlayedThisTurn());
        assertEquals(2, state.getActionsPerTurn());
        assertEquals(3, state.getBoard().getRows());
        assertEquals(3, state.getBoard().getColumns());
        assertEquals(10, state.getAllCards().size());
        assertEquals(4, state.getHand().size());
        assertEquals(4, countCards(state, CardType.PRODUCTION));
        assertEquals(3, countCards(state, CardType.ENHANCER));
        assertEquals(2, countCards(state, CardType.AUGMENT));
        assertEquals(1, countCards(state, CardType.OVERCLOCK));
        for (Card card : state.getAllCards()) {
            assertFalse(previousCardIds.contains(card.getId()));
        }
        for (int row = 0; row < state.getBoard().getRows(); row++) {
            for (int column = 0; column < state.getBoard().getColumns(); column++) {
                assertFalse(state.getBoard().getSlot(row, column).isOccupied());
            }
        }

        state.setDifficulty(Difficulty.MEDIUM);
        assertEquals(Difficulty.MEDIUM, state.getDifficulty());
    }

    @Test
    public void playAgainIsUnavailableBeforeGameOver() {
        GameState state = new GameState(new Random(7));

        assertFalse(state.playAgain());
        assertEquals(GamePhase.MULLIGAN, state.getPhase());
        assertTrue(state.finishMulligan(new ArrayList<UUID>()));
        assertFalse(state.playAgain());
        assertEquals(GamePhase.PLAYING, state.getPhase());
    }

    @Test
    public void meetingQuotaOpensTheShopAndCarriesUnspentProductionIntoTheNextRound() {
        GameState state = new GameState(new Random(5));
        assertTrue(state.finishMulligan(new ArrayList<UUID>()));
        assertTrue(state.getBoard().placeCard(new Card(CardType.PRODUCTION), 0, 0));
        assertTrue(state.getBoard().placeCard(new Card(CardType.PRODUCTION), 0, 1));
        assertTrue(state.getBoard().placeCard(new Card(CardType.PRODUCTION), 0, 2));
        assertTrue(state.getBoard().placeCard(new Card(CardType.PRODUCTION), 1, 0));
        assertTrue(state.getBoard().placeCard(new Card(CardType.ENHANCER), 1, 1));

        state.endTurn();
        assertEquals(GamePhase.PLAYING, state.getPhase());
        state.endTurn();

        assertEquals(GamePhase.SHOP, state.getPhase());
        assertEquals(10, state.getShopProduction(), 0.0001);
        TurnSummary summary = state.consumeTurnSummary();
        assertNotNull(summary);
        assertEquals(GamePhase.SHOP, summary.getResultingPhase());
        assertEquals(0, summary.getTurnsRemaining());
        assertEquals(summary.getRoundProductionAfterAward(), summary.getRoundProductionBeforeAward()
                + summary.getProductionAwarded(), 0.0001);
        assertTrue(state.finishShop());
        assertEquals(GamePhase.MULLIGAN, state.getPhase());
        assertEquals(2, state.getRound());
        assertEquals(9, state.getQuota(), 0.0001);
        assertEquals(10, state.getRoundProduction(), 0.0001);
    }

    @Test
    public void allProductionIsSpendableWhenTheQuotaIsMetExactly() {
        GameState state = shopReadyState(6);

        assertEquals(GamePhase.SHOP, state.getPhase());
        assertEquals(6.0, state.getRoundProduction(), 0.0001);
        assertEquals(6.0, state.getShopProduction(), 0.0001);
        assertTrue(state.upgradeActionsPerTurn());
        assertEquals(0.0, state.getShopProduction(), 0.0001);
    }

    @Test
    public void mulliganRejectsUnknownAndDuplicateCardsAndDifficultyLocksAfterStart() {
        GameState state = new GameState(new Random(13));
        UUID unknownCard = UUID.randomUUID();

        assertFalse(state.finishMulligan(Arrays.asList(unknownCard)));
        assertEquals(GamePhase.MULLIGAN, state.getPhase());
        assertTrue(state.getStatus().contains("no longer in your hand"));

        UUID handCard = state.getHand().get(0).getId();
        assertFalse(state.finishMulligan(Arrays.asList(handCard, handCard)));
        assertTrue(state.getStatus().contains("no longer in your hand"));

        state.setDifficulty(Difficulty.HARD);
        assertEquals(Difficulty.HARD, state.getDifficulty());
        assertTrue(state.finishMulligan(new ArrayList<UUID>()));
        state.setDifficulty(Difficulty.EASY);
        assertEquals(Difficulty.HARD, state.getDifficulty());
        assertTrue(state.getStatus().contains("only be changed"));
    }

    @Test
    public void playActionsValidatePhaseCardTypeAndBoardOccupancy() {
        GameState state = stateWithHand(
                CardType.PRODUCTION, CardType.ENHANCER, CardType.AUGMENT, CardType.OVERCLOCK);
        Card production = cardInHand(state, CardType.PRODUCTION);
        Card augment = cardInHand(state, CardType.AUGMENT);
        Card overclock = cardInHand(state, CardType.OVERCLOCK);

        assertFalse(state.placeCard(production.getId(), 0, 0));
        assertTrue(state.getStatus().contains("Finish the mulligan"));
        state.endTurn();
        assertEquals(GamePhase.MULLIGAN, state.getPhase());
        assertFalse(state.augmentCard(augment.getId(), 0, 0));
        assertFalse(state.playOverclock(overclock.getId()));

        assertTrue(state.finishMulligan(new ArrayList<UUID>()));
        assertFalse(state.playOverclock(production.getId()));
        assertFalse(state.augmentCard(production.getId(), 0, 0));
    }

    @Test
    public void buildingPlacementRejectsInvalidCardsAndOccupiedSlots() {
        GameState state = stateWithHand(
                CardType.PRODUCTION, CardType.ENHANCER, CardType.AUGMENT, CardType.OVERCLOCK);
        Card production = cardInHand(state, CardType.PRODUCTION);
        Card enhancer = cardInHand(state, CardType.ENHANCER);
        Card augment = cardInHand(state, CardType.AUGMENT);

        assertTrue(state.finishMulligan(new ArrayList<UUID>()));
        assertFalse(state.placeCard(UUID.randomUUID(), 0, 0));
        assertFalse(state.placeCard(augment.getId(), 0, 0));
        assertTrue(state.placeCard(production.getId(), 0, 0));
        assertFalse(state.placeCard(enhancer.getId(), 0, 0));
        assertTrue(state.getStatus().contains("occupied"));
        assertEquals(production, state.getBoard().getSlot(0, 0).getCard());
    }

    @Test
    public void augmentAndOverclockApplyTheirEffects() {
        GameState augmentState = stateWithHand(CardType.AUGMENT);
        Card augment = cardInHand(augmentState, CardType.AUGMENT);
        Card building = new Card(CardType.PRODUCTION);
        augmentState.getBoard().placeCard(building, 0, 0);
        assertTrue(augmentState.finishMulligan(new ArrayList<UUID>()));
        assertFalse(augmentState.augmentCard(augment.getId(), 1, 1));
        assertTrue(augmentState.augmentCard(augment.getId(), 0, 0));
        assertEquals(2, building.getLevel());
        assertFalse(augmentState.getHand().contains(augment));

        GameState overclockState = stateWithHand(CardType.OVERCLOCK, CardType.PRODUCTION);
        Card overclock = cardInHand(overclockState, CardType.OVERCLOCK);
        Card production = new Card(CardType.PRODUCTION);
        overclockState.getBoard().placeCard(production, 0, 0);
        assertTrue(overclockState.finishMulligan(new ArrayList<UUID>()));
        assertFalse(overclockState.playOverclock(cardInHand(overclockState, CardType.PRODUCTION).getId()));
        assertTrue(overclockState.playOverclock(overclock.getId()));
        assertEquals(1.0, overclockState.getRoundProduction(), 0.0001);
        assertFalse(overclockState.getHand().contains(overclock));
    }

    @Test
    public void shopPurchasesUpdateDeckAndSpendProduction() {
        GameState state = shopReadyState(40);
        assertEquals(GamePhase.SHOP, state.getPhase());
        assertEquals(40.0, state.getShopProduction(), 0.0001);

        Card building = buildingCardOwnedBy(state);
        UUID buildingId = building.getId();
        assertTrue(state.upgradeCard(buildingId));
        assertEquals(2, building.getLevel());
        assertEquals(32.0, state.getShopProduction(), 0.0001);

        int cardCount = state.getAllCards().size();
        assertTrue(state.addProductionCard());
        assertEquals(cardCount + 1, state.getAllCards().size());
        assertEquals(20.0, state.getShopProduction(), 0.0001);

        UUID removeId = state.getAllCards().get(0).getId();
        assertTrue(state.removeCard(removeId));
        assertEquals(cardCount, state.getAllCards().size());
        assertEquals(14.0, state.getShopProduction(), 0.0001);
    }

    @Test
    public void shopRejectsUnavailablePurchasesAndCanAdvanceRound() {
        GameState state = new GameState(new Random(17));
        assertFalse(state.upgradeCard(UUID.randomUUID()));
        assertFalse(state.addProductionCard());
        assertFalse(state.removeCard(UUID.randomUUID()));
        assertFalse(state.finishShop());

        state = shopReadyState(7);
        Card building = buildingCardOwnedBy(state);
        assertFalse(state.upgradeCard(building.getId()));
        assertFalse(state.addProductionCard());
        assertTrue(state.getStatus().contains("Not enough"));
        assertFalse(state.removeCard(UUID.randomUUID()));
        assertTrue(state.removeCard(state.getAllCards().get(0).getId()));
    }

    @Test
    public void shopUpgradeRejectsOwnedNonBuildingCardsAndBoardCardsRemainOwned() {
        GameState state = new GameState(new Random(37));
        Card boardCard = new Card(CardType.PRODUCTION);
        assertTrue(state.getBoard().placeCard(boardCard, 0, 0));
        assertTrue(state.getAllCards().contains(boardCard));

        state = shopReadyState(40);
        Card nonBuilding = null;
        for (Card card : state.getAllCards()) {
            if (card.getType() == CardType.AUGMENT || card.getType() == CardType.OVERCLOCK) {
                nonBuilding = card;
                break;
            }
        }
        assertNotNull(nonBuilding);
        assertFalse(state.upgradeCard(nonBuilding.getId()));
        assertTrue(state.getStatus().contains("building card"));
    }

    @Test
    public void boardExpansionIsOnlyAvailableInTheShopAndCostsTheCurrentQuota() {
        GameState state = new GameState(new Random(29));
        assertFalse(state.expandBoard());
        assertEquals(3, state.getBoard().getRows());
        assertEquals(3, state.getBoard().getColumns());

        state = shopReadyState(40);
        double previousRoundQuota = state.getQuota();
        double productionBeforeExpansion = state.getShopProduction();

        assertTrue(state.expandBoard());
        assertEquals(4, state.getBoard().getRows());
        assertEquals(4, state.getBoard().getColumns());
        assertEquals(productionBeforeExpansion - previousRoundQuota,
                state.getShopProduction(), 0.0001);
    }

    @Test
    public void boardExpansionCanBeRepeatedWhileAffordableAndPersistsIntoNextRound() {
        GameState state = shopReadyState(40);
        for (int purchase = 0; purchase < 6; purchase++) {
            assertTrue(state.expandBoard());
        }

        assertEquals(9, state.getBoard().getRows());
        assertEquals(9, state.getBoard().getColumns());
        assertEquals(4.0, state.getShopProduction(), 0.0001);
        assertFalse(state.expandBoard());
        assertEquals(9, state.getBoard().getRows());
        assertEquals(4.0, state.getShopProduction(), 0.0001);

        assertTrue(state.finishShop());
        assertEquals(9, state.getBoard().getRows());
        assertEquals(9, state.getBoard().getColumns());
    }

    @Test
    public void boardExpansionCostTracksThePreviousRoundsQuota() {
        GameState state = shopReadyState(40);
        assertTrue(state.expandBoard());
        assertTrue(state.finishShop());
        assertEquals(9.0, state.getQuota(), 0.0001);

        Card production = new Card(CardType.PRODUCTION);
        for (int level = 1; level < 40; level++) {
            production.upgrade();
        }
        assertTrue(state.getBoard().placeCard(production, 0, 0));
        assertTrue(state.finishMulligan(new ArrayList<UUID>()));
        state.endTurn();
        assertEquals(GamePhase.SHOP, state.getPhase());

        double productionBeforeExpansion = state.getShopProduction();
        assertTrue(state.expandBoard());
        assertEquals(productionBeforeExpansion - 9.0, state.getShopProduction(), 0.0001);
    }

    @Test
    public void actionUpgradesAreOnlyAvailableInTheShopAndRequireTheCurrentQuota() {
        GameState state = new GameState(new Random(31));
        assertEquals(2, state.getActionsPerTurn());
        assertFalse(state.upgradeActionsPerTurn());
        assertEquals(2, state.getActionsPerTurn());

        state = shopReadyState(11);
        assertEquals(11.0, state.getShopProduction(), 0.0001);
        assertTrue(state.upgradeActionsPerTurn());
        assertEquals(3, state.getActionsPerTurn());
        assertEquals(5.0, state.getShopProduction(), 0.0001);
    }

    @Test
    public void actionUpgradeCostsTheSameAsBoardExpansion() {
        GameState state = shopReadyState(40);
        double quota = state.getQuota();
        double productionBeforePurchases = state.getShopProduction();

        assertTrue(state.upgradeActionsPerTurn());
        assertEquals(3, state.getActionsPerTurn());
        assertEquals(productionBeforePurchases - quota, state.getShopProduction(), 0.0001);

        assertTrue(state.expandBoard());
        assertEquals(productionBeforePurchases - 2 * quota, state.getShopProduction(), 0.0001);
    }

    @Test
    public void actionUpgradesCanBeRepeatedWhileAffordableAndPersistIntoTheNextRound() {
        GameState state = shopReadyState(40);

        for (int purchase = 0; purchase < 6; purchase++) {
            assertTrue(state.upgradeActionsPerTurn());
        }

        assertEquals(8, state.getActionsPerTurn());
        assertEquals(4.0, state.getShopProduction(), 0.0001);
        assertFalse(state.upgradeActionsPerTurn());
        assertEquals(8, state.getActionsPerTurn());
        assertEquals(4.0, state.getShopProduction(), 0.0001);

        assertTrue(state.finishShop());
        assertEquals(8, state.getActionsPerTurn());
    }

    @Test
    public void upgradedActionLimitAllowsThreeCardsToBePlayedInOneTurn() {
        GameState state = gameWithUpgradedActionsAndThreeProductionCardsInHand();
        assertEquals(3, state.getActionsPerTurn());
        assertTrue(state.finishMulligan(new ArrayList<UUID>()));

        int placed = 0;
        for (Card card : state.getHand()) {
            if (card.getType() == CardType.PRODUCTION) {
                assertTrue(state.placeCard(card.getId(), 0, placed));
                placed++;
            }
        }

        assertEquals(3, placed);
        assertEquals(2, state.getTurn());
        assertEquals(GamePhase.PLAYING, state.getPhase());
        assertEquals(0, state.getCardsPlayedThisTurn());
        assertEquals(3.0, state.getRoundProduction(), 0.0001);
    }

    @Test
    public void cardCollectionsAreSnapshotsAndCannotBeModified() {
        GameState state = new GameState(new Random(21));
        List<Card> hand = state.getHand();
        List<Card> allCards = state.getAllCards();
        assertEquals(4, hand.size());
        assertEquals(10, allCards.size());

        try {
            hand.clear();
            org.junit.Assert.fail("Hand snapshot should be unmodifiable");
        } catch (UnsupportedOperationException expected) {
            // Expected: callers cannot mutate hand snapshots.
        }
        try {
            allCards.clear();
            org.junit.Assert.fail("Card snapshot should be unmodifiable");
        } catch (UnsupportedOperationException expected) {
            // Expected: callers cannot mutate card snapshots.
        }
    }

    private GameState stateWithHand(CardType... requiredTypes) {
        for (int seed = 0; seed < 1000; seed++) {
            GameState state = new GameState(new Random(seed));
            Set<CardType> present = new HashSet<>();
            for (Card card : state.getHand()) {
                present.add(card.getType());
            }
            if (present.containsAll(Arrays.asList(requiredTypes))) {
                return state;
            }
        }
        throw new AssertionError("Could not find a deterministic hand with the requested card types");
    }

    private Card cardInHand(GameState state, CardType type) {
        for (Card card : state.getHand()) {
            if (card.getType() == type) {
                return card;
            }
        }
        throw new AssertionError("No " + type + " card in hand");
    }

    private Card buildingCardOwnedBy(GameState state) {
        for (Card card : state.getAllCards()) {
            if (card.getType() == CardType.PRODUCTION || card.getType() == CardType.ENHANCER) {
                return card;
            }
        }
        throw new AssertionError("No building card in deck");
    }

    private GameState gameWithUpgradedActionsAndThreeProductionCardsInHand() {
        for (int seed = 0; seed < 1000; seed++) {
            GameState state = new GameState(new Random(seed));
            Card production = new Card(CardType.PRODUCTION);
            for (int level = 1; level < 6; level++) {
                production.upgrade();
            }
            assertTrue(state.getBoard().placeCard(production, 0, 0));
            assertTrue(state.finishMulligan(new ArrayList<UUID>()));
            state.endTurn();
            assertEquals(GamePhase.SHOP, state.getPhase());
            assertTrue(state.upgradeActionsPerTurn());
            assertEquals(0.0, state.getShopProduction(), 0.0001);
            assertTrue(state.finishShop());

            int productionCards = 0;
            for (Card card : state.getHand()) {
                if (card.getType() == CardType.PRODUCTION) {
                    productionCards++;
                }
            }
            if (productionCards >= 3) {
                return state;
            }
        }
        throw new AssertionError("Could not find a hand with three production cards");
    }

    private GameState shopReadyState(int productionLevel) {
        GameState state = new GameState(new Random(23));
        Card production = new Card(CardType.PRODUCTION);
        for (int level = 1; level < productionLevel; level++) {
            production.upgrade();
        }
        state.getBoard().placeCard(production, 0, 0);
        assertTrue(state.finishMulligan(new ArrayList<UUID>()));
        state.endTurn();
        return state;
    }

    private GameState gameOverState() {
        GameState state = new GameState(new Random(5));
        state.setDifficulty(Difficulty.HARD);
        Card production = new Card(CardType.PRODUCTION);
        for (int level = 1; level < 18; level++) {
            production.upgrade();
        }
        assertTrue(state.getBoard().placeCard(production, 0, 0));
        assertTrue(state.finishMulligan(new ArrayList<UUID>()));
        state.endTurn();
        assertEquals(GamePhase.SHOP, state.getPhase());
        assertTrue(state.upgradeActionsPerTurn());
        assertTrue(state.expandBoard());
        assertTrue(state.finishShop());
        assertTrue(state.finishMulligan(new ArrayList<UUID>()));
        state.endTurn();
        state.endTurn();
        assertEquals(GamePhase.GAME_OVER, state.getPhase());
        return state;
    }

    private int countCards(GameState state, CardType type) {
        int count = 0;
        for (Card card : state.getAllCards()) {
            if (card.getType() == type) {
                count++;
            }
        }
        return count;
    }
}
