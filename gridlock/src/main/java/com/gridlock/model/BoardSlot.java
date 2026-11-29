package com.gridlock.model;

/**
 * Represents one position on the board.
 */
public final class BoardSlot {
    private final int row;
    private final int column;
    private Card card;

    /** Creates a slot at the supplied zero-based coordinate. */
    BoardSlot(int row, int column) {
        this.row = row;
        this.column = column;
    }

    /** @return the zero-based row */
    public int getRow() {
        return row;
    }

    /** @return the zero-based column */
    public int getColumn() {
        return column;
    }

    /** @return the card in this slot, or {@code null} */
    public Card getCard() {
        return card;
    }

    /** @return {@code true} if this slot contains a card */
    public boolean isOccupied() {
        return card != null;
    }

    void setCard(Card card) {
        this.card = card;
    }
}
