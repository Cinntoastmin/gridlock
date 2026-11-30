package com.gridlock.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Stores the board slots and building placement rules.
 */
public final class BoardGrid {
    private int rows;
    private int columns;
    private BoardSlot[][] slots;

    /**
     * Creates a board with the requested positive dimensions.
     *
     * @param rows number of board rows
     * @param columns number of board columns
     * @throws IllegalArgumentException if a dimension is not positive
     */
    public BoardGrid(int rows, int columns) {
        reset(rows, columns);
    }

    /**
     * Resets the board to the requested dimensions and clears all slots.
     *
     * @param rows number of board rows
     * @param columns number of board columns
     * @throws IllegalArgumentException if a dimension is not positive
     */
    public void reset(int rows, int columns) {
        if (rows < 1 || columns < 1) {
            throw new IllegalArgumentException("Board dimensions must be positive.");
        }
        this.rows = rows;
        this.columns = columns;
        this.slots = new BoardSlot[rows][columns];
        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                slots[row][column] = new BoardSlot(row, column);
            }
        }
    }

    /**
     * @return number of rows
     */
    public int getRows() {
        return rows;
    }

    /**
     * @return number of columns
     */
    public int getColumns() {
        return columns;
    }

    /**
     * Adds one row and one column while retaining existing slots.
     */
    public void expand() {
        BoardSlot[][] expandedSlots = new BoardSlot[rows + 1][columns + 1];
        for (int row = 0; row <= rows; row++) {
            for (int column = 0; column <= columns; column++) {
                if (row < rows && column < columns) {
                    expandedSlots[row][column] = slots[row][column];
                } else {
                    expandedSlots[row][column] = new BoardSlot(row, column);
                }
            }
        }
        slots = expandedSlots;
        rows++;
        columns++;
    }

    /**
     * Gets a slot at a board coordinate.
     *
     * @param row zero-based row
     * @param column zero-based column
     * @return the slot at the coordinate
     * @throws IndexOutOfBoundsException if the coordinate is outside the board
     */
    public BoardSlot getSlot(int row, int column) {
        if (row < 0 || row >= rows || column < 0 || column >= columns) {
            throw new IndexOutOfBoundsException("Slot is outside the board.");
        }
        return slots[row][column];
    }

    /**
     * @return an unmodifiable snapshot of every board slot
     */
    public List<BoardSlot> getSlots() {
        List<BoardSlot> allSlots = new ArrayList<>();
        for (BoardSlot[] row : slots) {
            Collections.addAll(allSlots, row);
        }
        return Collections.unmodifiableList(allSlots);
    }

    /**
     * Gets orthogonally adjacent slots.
     *
     * @param slot the center slot
     * @return an unmodifiable list of neighboring slots
     */
    public List<BoardSlot> getAdjacentSlots(BoardSlot slot) {
        List<BoardSlot> neighbors = new ArrayList<>(4);
        addIfInBounds(neighbors, slot.getRow() - 1, slot.getColumn());
        addIfInBounds(neighbors, slot.getRow() + 1, slot.getColumn());
        addIfInBounds(neighbors, slot.getRow(), slot.getColumn() - 1);
        addIfInBounds(neighbors, slot.getRow(), slot.getColumn() + 1);
        return Collections.unmodifiableList(neighbors);
    }

    /**
     * Places a production or enhancement card in an empty slot.
     *
     * @param card card to place
     * @param row destination row
     * @param column destination column
     * @return {@code true} when the card was placed
     */
    public boolean placeCard(Card card, int row, int column) {
        BoardSlot slot = getSlot(row, column);
        if (slot.isOccupied() || !isBuilding(card)) {
            return false;
        }
        slot.setCard(card);
        return true;
    }

    /**
     * Upgrades the building in an occupied slot.
     *
     * @param row target row
     * @param column target column
     * @return {@code true} when a building was upgraded
     */
    public boolean augmentCard(int row, int column) {
        BoardSlot slot = getSlot(row, column);
        if (!slot.isOccupied() || !isBuilding(slot.getCard())) {
            return false;
        }
        slot.getCard().upgrade();
        return true;
    }

    /**
     * Removes the card from a slot.
     *
     * @param row target row
     * @param column target column
     * @return the removed card, or {@code null}
     */
    public Card removeCard(int row, int column) {
        BoardSlot slot = getSlot(row, column);
        Card card = slot.getCard();
        slot.setCard(null);
        return card;
    }

    /**
     * Removes and returns all cards on the board.
     *
     * @return cards removed from the board
     */
    public List<Card> clear() {
        List<Card> cards = new ArrayList<>();
        for (BoardSlot[] row : slots) {
            for (BoardSlot slot : row) {
                if (slot.getCard() != null) {
                    cards.add(removeCard(slot.getRow(), slot.getColumn()));
                }
            }
        }
        return cards;
    }

    /**
     * Calculates the adjacency multiplier for a slot.
     *
     * @param slot the slot whose neighboring enhancers are considered
     * @return the synergy multiplier
     */
    public double calculateSynergyMultiplier(BoardSlot slot) {
        double multiplier = 1;
        for (BoardSlot neighbor : getAdjacentSlots(slot)) {
            Card card = neighbor.getCard();
            if (card != null && card.getType() == CardType.ENHANCER) {
                multiplier += card.getEnhancementBonus();
            }
        }
        return multiplier;
    }

    private void addIfInBounds(List<BoardSlot> neighbors, int row, int column) {
        if (row >= 0 && row < rows && column >= 0 && column < columns) {
            neighbors.add(slots[row][column]);
        }
    }

    private boolean isBuilding(Card card) {
        return card != null
                && (card.getType() == CardType.PRODUCTION || card.getType() == CardType.ENHANCER);
    }
}
