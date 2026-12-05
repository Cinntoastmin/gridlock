package com.gridlock.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.util.List;

import org.junit.Test;

public class BoardGridTest {
    @Test
    public void adjacentEnhancersMultiplyProductionAndAugmentsIncreaseBuildingLevels() {
        BoardGrid board = new BoardGrid(3, 3);
        Card production = new Card(CardType.PRODUCTION);
        Card enhancer = new Card(CardType.ENHANCER);

        assertTrue(board.placeCard(production, 1, 1));
        assertTrue(board.placeCard(enhancer, 1, 2));
        assertEquals(1.5, productionAt(board, production, 1, 1), 0.0001);

        enhancer.upgrade();
        production.upgrade();
        assertEquals(4.0, productionAt(board, production, 1, 1), 0.0001);
    }

    @Test
    public void placementRejectsOccupiedSlotsAndNonBuildingCards() {
        BoardGrid board = new BoardGrid(3, 3);

        assertTrue(board.placeCard(new Card(CardType.PRODUCTION), 0, 0));
        assertFalse(board.placeCard(new Card(CardType.ENHANCER), 0, 0));
        assertFalse(board.placeCard(new Card(CardType.AUGMENT), 0, 1));
        assertFalse(board.placeCard(null, 0, 1));
    }

    @Test
    public void boardRejectsInvalidDimensionsAndCoordinates() {
        assertIllegalDimensions(0, 1);
        assertIllegalDimensions(1, 0);

        BoardGrid board = new BoardGrid(2, 3);
        assertEquals(2, board.getRows());
        assertEquals(3, board.getColumns());
        assertIndexOutOfBounds(board, -1, 0);
        assertIndexOutOfBounds(board, 0, 3);
        assertIndexOutOfBounds(board, 2, 0);
        assertIndexOutOfBounds(board, 0, -1);
    }

    @Test
    public void neighboringSlotsRespectEdgesAndSlotListsAreUnmodifiable() {
        BoardGrid board = new BoardGrid(3, 3);
        assertEquals(2, board.getAdjacentSlots(board.getSlot(0, 0)).size());
        assertEquals(4, board.getAdjacentSlots(board.getSlot(1, 1)).size());
        assertEquals(9, board.getSlots().size());

        assertUnmodifiable(board.getSlots());
        assertUnmodifiable(board.getAdjacentSlots(board.getSlot(0, 0)));
    }

    @Test
    public void removalAndClearReturnCardsAndVacateTheirSlots() {
        BoardGrid board = new BoardGrid(2, 2);
        Card first = new Card(CardType.PRODUCTION);
        Card second = new Card(CardType.ENHANCER);
        assertTrue(board.placeCard(first, 0, 0));
        assertTrue(board.placeCard(second, 1, 1));

        assertEquals(first, board.removeCard(0, 0));
        assertEquals(null, board.removeCard(0, 0));
        List<Card> removed = board.clear();
        assertEquals(1, removed.size());
        assertEquals(second, removed.get(0));
        assertFalse(board.getSlot(1, 1).isOccupied());
        assertTrue(board.clear().isEmpty());
    }

    @Test
    public void augmentationOnlyUpgradesOccupiedBuildingSlots() {
        BoardGrid board = new BoardGrid(1, 2);
        assertFalse(board.augmentCard(0, 0));
        assertTrue(board.placeCard(new Card(CardType.PRODUCTION), 0, 0));
        assertTrue(board.augmentCard(0, 0));
        assertEquals(2, board.getSlot(0, 0).getCard().getLevel());
    }

    @Test
    public void synergyMultiplierIncludesOnlyAdjacentEnhancers() {
        BoardGrid board = new BoardGrid(3, 3);
        BoardSlot target = board.getSlot(1, 1);
        assertTrue(board.placeCard(new Card(CardType.ENHANCER), 0, 1));
        assertTrue(board.placeCard(new Card(CardType.ENHANCER), 2, 1));
        assertTrue(board.placeCard(new Card(CardType.PRODUCTION), 1, 0));
        assertTrue(board.placeCard(new Card(CardType.ENHANCER), 0, 0));

        assertEquals(2.0, board.calculateSynergyMultiplier(target), 0.0001);
    }

    @Test
    public void expansionAddsARowAndColumnWithoutMovingExistingCards() {
        BoardGrid board = new BoardGrid(3, 3);
        Card existing = new Card(CardType.PRODUCTION);
        assertTrue(board.placeCard(existing, 2, 1));

        board.expand();

        assertEquals(4, board.getRows());
        assertEquals(4, board.getColumns());
        assertEquals(16, board.getSlots().size());
        assertSame(existing, board.getSlot(2, 1).getCard());
        assertFalse(board.getSlot(3, 3).isOccupied());
    }

    private void assertIllegalDimensions(int rows, int columns) {
        try {
            new BoardGrid(rows, columns);
            fail("Invalid board dimensions should be rejected");
        } catch (IllegalArgumentException expected) {
            assertTrue(expected.getMessage().contains("positive"));
        }
    }

    private void assertIndexOutOfBounds(BoardGrid board, int row, int column) {
        try {
            board.getSlot(row, column);
            fail("Invalid coordinate should be rejected");
        } catch (IndexOutOfBoundsException expected) {
            assertTrue(expected.getMessage().contains("outside"));
        }
    }

    private void assertUnmodifiable(List<?> values) {
        try {
            values.clear();
            fail("Returned board lists should be unmodifiable");
        } catch (UnsupportedOperationException expected) {
            // Expected: callers cannot mutate board snapshots.
        }
    }

    private double productionAt(BoardGrid board, Card card, int row, int column) {
        BoardSlot slot = board.getSlot(row, column);
        return card.productionPerSecond(
                new EffectContext(null, slot, board.getAdjacentSlots(slot)));
    }
}
