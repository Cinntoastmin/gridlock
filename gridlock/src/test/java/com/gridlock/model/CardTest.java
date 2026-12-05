package com.gridlock.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.Test;

public class CardTest {
    @Test
    public void cardIdentityAndProductionTrackTypeAndLevel() {
        Card production = new Card(CardType.PRODUCTION);
        Card enhancer = new Card(CardType.ENHANCER);

        assertNotEquals(production.getId(), enhancer.getId());
        assertEquals(CardType.PRODUCTION, production.getType());
        assertEquals("Production Building", production.getName());
        assertEquals(1, production.getLevel());
        assertEquals(1, production.getBaseProduction());
        assertEquals("Production Building (Lv. 1)", production.toString());

        production.upgrade();
        assertEquals(2, production.getLevel());
        assertEquals(2, production.getBaseProduction());
    }

    @Test
    public void enhancerAndProductionEffectsCalculateExpectedMultipliers() {
        BoardGrid board = new BoardGrid(2, 2);
        Card production = new Card(CardType.PRODUCTION);
        Card enhancer = new Card(CardType.ENHANCER);
        Card secondEnhancer = new Card(CardType.ENHANCER);
        board.placeCard(production, 0, 0);
        board.placeCard(enhancer, 0, 1);
        board.placeCard(secondEnhancer, 1, 0);
        EffectContext context = new EffectContext(
                null, board.getSlot(0, 0), board.getAdjacentSlots(board.getSlot(0, 0)));

        assertEquals(2.0, production.productionPerSecond(context), 0.0001);
        assertEquals(0.5, enhancer.getEnhancementBonus(), 0.0001);
        enhancer.upgrade();
        assertEquals(1.0, enhancer.getEnhancementBonus(), 0.0001);
        assertEquals(0.0, new Card(CardType.OVERCLOCK)
                .productionPerSecond(new EffectContext(null, null, Collections.<BoardSlot>emptyList())),
                0.0001);
        assertEquals(0.0, production.getEnhancementBonus(), 0.0001);
    }

    @Test
    public void effectContextExposesItsStateAndSlotAndProtectsItsNeighborList() {
        GameState state = new GameState(new java.util.Random(19));
        BoardGrid board = new BoardGrid(2, 2);
        BoardSlot slot = board.getSlot(0, 0);
        List<BoardSlot> neighbors = board.getAdjacentSlots(slot);
        EffectContext context = new EffectContext(state, slot, neighbors);

        assertEquals(state, context.getGameState());
        assertEquals(slot, context.getSlot());
        assertEquals(neighbors, context.getNeighbors());
        assertThrows(UnsupportedOperationException.class, () -> context.getNeighbors().clear());
    }

    @Test
    public void nonBuildingCardsCannotBeUpgraded() {
        for (CardType type : Arrays.asList(CardType.AUGMENT, CardType.OVERCLOCK)) {
            try {
                new Card(type).upgrade();
                fail(type + " should not be upgradeable");
            } catch (IllegalStateException expected) {
                assertTrue(expected.getMessage().contains("Only building cards"));
            }
        }
    }

    @Test
    public void cardTypesAndDifficultiesExposeTheirConfiguredValues() {
        assertEquals("Enhancement Building", CardType.ENHANCER.getDisplayName());
        assertEquals("Adds 50% production to adjacent buildings per level.",
                CardType.ENHANCER.getDescription());
        assertEquals(0, CardType.ENHANCER.getBaseProduction());
        assertEquals("Easy", Difficulty.EASY.getDisplayName());
        assertEquals(1.5, Difficulty.EASY.getQuotaMultiplier(), 0.0001);
        assertEquals(2, Difficulty.EASY.getNextRoundTurns());
        assertEquals("Hard", Difficulty.HARD.toString());
    }
}
