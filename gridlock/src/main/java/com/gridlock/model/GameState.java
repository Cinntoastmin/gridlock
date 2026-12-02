package com.gridlock.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.UUID;

/**
 * Owns the complete state and rules of a Gridlock game.
 */
public final class GameState {
    /** Board height. */
    public static final int BOARD_ROWS = 3;
    /** Board width. */
    public static final int BOARD_COLUMNS = 3;
    /** Maximum cards held in hand. */
    public static final int HAND_SIZE = 4;
    /** Initial number of actions available per turn. */
    public static final int CARDS_PER_TURN = 2;
    /** Number of turns in the initial round. */
    public static final int INITIAL_TURNS = 3;
    /** Production required in the initial round. */
    public static final double INITIAL_QUOTA = 6;
    /** Shop cost to upgrade a building. */
    public static final double UPGRADE_COST = 8;
    /** Shop cost to add a production card. */
    public static final double ADD_CARD_COST = 12;
    /** Shop cost to remove a card. */
    public static final double REMOVE_CARD_COST = 6;

    private final Random random;
    private final List<Card> drawPile = new ArrayList<>();
    private final List<Card> discardPile = new ArrayList<>();
    private final List<Card> hand = new ArrayList<>();
    private final BoardGrid board = new BoardGrid(BOARD_ROWS, BOARD_COLUMNS);
    private GamePhase phase = GamePhase.MULLIGAN;
    private Difficulty difficulty = Difficulty.EASY;
    private int round = 1;
    private int turn = 1;
    private int turnsTaken;
    private int turnsThisRound = INITIAL_TURNS;
    private int cardsPlayedThisTurn;
    private int actionsPerTurn = CARDS_PER_TURN;
    private double quota = INITIAL_QUOTA;
    private double roundProduction;
    private double shopProduction;
    private TurnSummary completedTurnSummary;
    private String status = "Choose any cards to mulligan, then start the round.";

    /** Creates a game with a non-deterministic random deck shuffle. */
    public GameState() {
        this(new Random());
    }

    /**
     * Creates a game using the supplied random source.
     *
     * @param random random source used to shuffle decks
     */
    public GameState(Random random) {
        this.random = random;
        createStartingDeck();
        Collections.shuffle(drawPile, random);
        drawToHandSize();
    }

    /** @return current game phase */
    public GamePhase getPhase() {
        return phase;
    }

    /** @return selected difficulty */
    public Difficulty getDifficulty() {
        return difficulty;
    }

    /** @return current round number */
    public int getRound() {
        return round;
    }

    /** @return current turn number */
    public int getTurn() {
        return turn;
    }

    /**
     * Returns and clears the summary for the most recently completed turn.
     *
     * @return the completed turn summary, or {@code null} if no turn has completed
     */
    public TurnSummary consumeTurnSummary() {
        TurnSummary summary = completedTurnSummary;
        completedTurnSummary = null;
        return summary;
    }

    /** @return number of turns in the current round */
    public int getTurnsThisRound() {
        return turnsThisRound;
    }

    /** @return cards played during the current turn */
    public int getCardsPlayedThisTurn() {
        return cardsPlayedThisTurn;
    }

    /** @return number of actions available each turn */
    public int getActionsPerTurn() {
        return actionsPerTurn;
    }

    /** @return production quota for the current round */
    public double getQuota() {
        return quota;
    }

    /** @return cumulative production for the current round */
    public double getRoundProduction() {
        return roundProduction;
    }

    /** @return unspent production available in the shop */
    public double getShopProduction() {
        return shopProduction;
    }

    /** @return user-facing status message */
    public String getStatus() {
        return status;
    }

    /** @return the game board */
    public BoardGrid getBoard() {
        return board;
    }

    /** @return an unmodifiable snapshot of cards in hand */
    public List<Card> getHand() {
        return Collections.unmodifiableList(new ArrayList<>(hand));
    }

    /** @return an unmodifiable snapshot of every card owned or available in the deck */
    public List<Card> getAllCards() {
        List<Card> cards = new ArrayList<>(drawPile);
        cards.addAll(discardPile);
        cards.addAll(hand);
        for (BoardSlot slot : board.getSlots()) {
            if (slot.getCard() != null) {
                cards.add(slot.getCard());
            }
        }
        return Collections.unmodifiableList(cards);
    }

    /** @return total factory production for a turn */
    public double getFactoryProduction() {
        double production = 0;
        for (BoardSlot slot : board.getSlots()) {
            Card card = slot.getCard();
            if (card != null && card.getType() == CardType.PRODUCTION) {
                EffectContext context = new EffectContext(this, slot, board.getAdjacentSlots(slot));
                production += card.productionPerSecond(context);
            }
        }
        return production;
    }

    /**
     * Changes difficulty before the first turn.
     *
     * @param difficulty new difficulty
     */
    public void setDifficulty(Difficulty difficulty) {
        if (phase != GamePhase.MULLIGAN || round != 1 || turnsTaken != 0) {
            status = "Difficulty can only be changed before the first turn.";
            return;
        }
        this.difficulty = difficulty;
        status = "Difficulty set to " + difficulty.getDisplayName() + ". Choose cards to mulligan.";
    }

    /**
     * Replaces selected cards and starts the round.
     *
     * @param cardIds identifiers of cards to mulligan
     * @return {@code true} when the mulligan succeeds
     */
    public boolean finishMulligan(List<UUID> cardIds) {
        if (phase != GamePhase.MULLIGAN) {
            status = "You can only mulligan at the start of a round.";
            return false;
        }
        List<Card> selected = new ArrayList<>();
        for (UUID id : cardIds) {
            Card card = findInHand(id);
            if (card == null || containsCard(selected, id)) {
                status = "The selected mulligan cards are no longer in your hand.";
                return false;
            }
            selected.add(card);
        }

        hand.removeAll(selected);
        drawToHandSize();
        drawPile.addAll(selected);
        Collections.shuffle(drawPile, random);
        phase = GamePhase.PLAYING;
        status = "Round " + round + " started. Play up to " + actionsPerTurn + " cards this turn.";
        return true;
    }

    /**
     * Places a building card on the board.
     *
     * @param cardId identifier of a card in hand
     * @param row destination row
     * @param column destination column
     * @return {@code true} when the card is placed
     */
    public boolean placeCard(UUID cardId, int row, int column) {
        completedTurnSummary = null;
        if (!canPlayCard()) {
            return false;
        }
        Card card = findInHand(cardId);
        if (card == null || (card.getType() != CardType.PRODUCTION && card.getType() != CardType.ENHANCER)) {
            status = "Select a production or enhancement building to place.";
            return false;
        }
        if (!board.placeCard(card, row, column)) {
            status = "That slot is occupied.";
            return false;
        }
        hand.remove(card);
        cardsPlayedThisTurn++;
        status = card.getName() + " placed.";
        finishTurnAfterLastPlay();
        return true;
    }

    /**
     * Uses an augment on an occupied building.
     *
     * @param cardId identifier of the augment card
     * @param row target building row
     * @param column target building column
     * @return {@code true} when the building is upgraded
     */
    public boolean augmentCard(UUID cardId, int row, int column) {
        completedTurnSummary = null;
        if (!canPlayCard()) {
            return false;
        }
        Card augment = findInHand(cardId);
        if (augment == null || augment.getType() != CardType.AUGMENT) {
            status = "Select an augment card first.";
            return false;
        }
        BoardSlot target = board.getSlot(row, column);
        if (!target.isOccupied()) {
            status = "Place an augment on an occupied building.";
            return false;
        }
        target.getCard().upgrade();
        hand.remove(augment);
        discardPile.add(augment);
        cardsPlayedThisTurn++;
        status = target.getCard().getName() + " upgraded to level " + target.getCard().getLevel() + ".";
        finishTurnAfterLastPlay();
        return true;
    }

    /**
     * Uses an Overclock card to add factory production.
     *
     * @param cardId identifier of the Overclock card
     * @return {@code true} when the card is played
     */
    public boolean playOverclock(UUID cardId) {
        completedTurnSummary = null;
        if (!canPlayCard()) {
            return false;
        }
        Card card = findInHand(cardId);
        if (card == null || card.getType() != CardType.OVERCLOCK) {
            status = "Select an Overclock card first.";
            return false;
        }
        double gain = getFactoryProduction();
        roundProduction += gain;
        hand.remove(card);
        discardPile.add(card);
        cardsPlayedThisTurn++;
        status = "Overclock added " + format(gain) + " production.";
        finishTurnAfterLastPlay();
        return true;
    }

    /** Ends the active turn, regardless of cards already played. */
    public void endTurn() {
        completedTurnSummary = null;
        if (phase != GamePhase.PLAYING) {
            status = "There is no active turn to end.";
            return;
        }
        finishTurn();
    }

    /**
     * Upgrades an owned building from shop production.
     *
     * @param cardId identifier of the building card
     * @return {@code true} when the upgrade succeeds
     */
    public boolean upgradeCard(UUID cardId) {
        if (!canShop()) {
            return false;
        }
        Card card = findOwnedCard(cardId);
        if (card == null || (card.getType() != CardType.PRODUCTION && card.getType() != CardType.ENHANCER)) {
            status = "Choose a building card to upgrade.";
            return false;
        }
        if (shopProduction < UPGRADE_COST) {
            status = "Not enough unspent production to upgrade a card.";
            return false;
        }
        card.upgrade();
        shopProduction -= UPGRADE_COST;
        status = card.getName() + " upgraded to level " + card.getLevel() + ".";
        return true;
    }

    /**
     * Adds one action to the per-turn limit using the current round's quota.
     *
     * @return {@code true} when the action upgrade succeeds
     */
    public boolean upgradeActionsPerTurn() {
        if (!canShop()) {
            return false;
        }
        if (shopProduction < quota) {
            status = "Not enough unspent production to upgrade actions per turn.";
            return false;
        }
        actionsPerTurn++;
        shopProduction -= quota;
        status = "Actions per turn upgraded to " + actionsPerTurn + ".";
        return true;
    }

    /**
     * Adds a production card to the deck while in the shop.
     *
     * @return {@code true} when the card is added
     */
    public boolean addProductionCard() {
        if (!canShop()) {
            return false;
        }
        if (shopProduction < ADD_CARD_COST) {
            status = "Not enough unspent production to add a card.";
            return false;
        }
        discardPile.add(new Card(CardType.PRODUCTION));
        shopProduction -= ADD_CARD_COST;
        status = "Added a production building to your deck.";
        return true;
    }

    /**
     * Removes a card from the deck while in the shop.
     *
     * @param cardId identifier of the card to remove
     * @return {@code true} when the card is removed
     */
    public boolean removeCard(UUID cardId) {
        if (!canShop()) {
            return false;
        }
        Card card = findOwnedCard(cardId);
        if (card == null) {
            status = "Choose a card in your deck to remove.";
            return false;
        }
        if (shopProduction < REMOVE_CARD_COST) {
            status = "Not enough unspent production to remove a card.";
            return false;
        }
        removeFromPiles(card);
        shopProduction -= REMOVE_CARD_COST;
        status = card.getName() + " removed from your deck.";
        return true;
    }

    /**
     * Expands the board by one row and column using the current round's quota.
     *
     * @return {@code true} when the expansion is purchased
     */
    public boolean expandBoard() {
        if (!canShop()) {
            return false;
        }
        if (shopProduction < quota) {
            status = "Not enough unspent production to expand the board.";
            return false;
        }
        board.expand();
        shopProduction -= quota;
        status = "Board expanded to " + board.getRows() + " x " + board.getColumns() + ".";
        return true;
    }

    /**
     * Starts the next round after shop purchases.
     *
     * @return {@code true} when the next round begins
     */
    public boolean finishShop() {
        if (!canShop()) {
            return false;
        }
        round++;
        quota = Math.ceil(quota * difficulty.getQuotaMultiplier());
        turnsThisRound = difficulty.getNextRoundTurns();
        turnsTaken = 0;
        turn = 1;
        cardsPlayedThisTurn = 0;
        roundProduction = shopProduction;
        shopProduction = 0;
        drawToHandSize();
        phase = GamePhase.MULLIGAN;
        status = "Round " + round + ": mulligan any cards before playing.";
        return true;
    }

    /**
     * Starts a fresh game after the current game has ended.
     *
     * @return {@code true} when a new game starts
     */
    public boolean playAgain() {
        if (phase != GamePhase.GAME_OVER) {
            status = "You can only play again after the game ends.";
            return false;
        }

        completedTurnSummary = null;
        drawPile.clear();
        discardPile.clear();
        hand.clear();
        board.reset(BOARD_ROWS, BOARD_COLUMNS);
        round = 1;
        turn = 1;
        turnsTaken = 0;
        turnsThisRound = INITIAL_TURNS;
        cardsPlayedThisTurn = 0;
        actionsPerTurn = CARDS_PER_TURN;
        quota = INITIAL_QUOTA;
        roundProduction = 0;
        shopProduction = 0;
        createStartingDeck();
        Collections.shuffle(drawPile, random);
        drawToHandSize();
        phase = GamePhase.MULLIGAN;
        status = "Choose any cards to mulligan, then start the round.";
        return true;
    }

    private void createStartingDeck() {
        addCards(CardType.PRODUCTION, 4);
        addCards(CardType.ENHANCER, 3);
        addCards(CardType.AUGMENT, 2);
        addCards(CardType.OVERCLOCK, 1);
    }

    private void addCards(CardType type, int count) {
        for (int i = 0; i < count; i++) {
            drawPile.add(new Card(type));
        }
    }

    private void drawToHandSize() {
        while (hand.size() < HAND_SIZE) {
            if (drawPile.isEmpty()) {
                if (discardPile.isEmpty()) {
                    break;
                }
                drawPile.addAll(discardPile);
                discardPile.clear();
                Collections.shuffle(drawPile, random);
            }
            hand.add(drawPile.remove(drawPile.size() - 1));
        }
    }

    private boolean canPlayCard() {
        if (phase != GamePhase.PLAYING) {
            status = "Finish the mulligan before playing cards.";
            return false;
        }
        if (cardsPlayedThisTurn >= actionsPerTurn) {
            status = "You have already played " + actionsPerTurn + " actions this turn.";
            return false;
        }
        return true;
    }

    private void finishTurnAfterLastPlay() {
        if (cardsPlayedThisTurn >= actionsPerTurn) {
            finishTurn();
        }
    }

    private void finishTurn() {
        int completedTurn = turn;
        double productionAwarded = getFactoryProduction();
        double productionBeforeAward = roundProduction;
        roundProduction += productionAwarded;
        turnsTaken++;
        cardsPlayedThisTurn = 0;

        if (roundProduction >= quota) {
            shopProduction = roundProduction;
            prepareShop();
            phase = GamePhase.SHOP;
            status = "Quota met! Spend " + format(shopProduction) + " production or carry it forward.";
        } else if (turnsTaken >= turnsThisRound) {
            phase = GamePhase.GAME_OVER;
            status = "Quota missed. The factory produced " + format(roundProduction)
                    + " of " + format(quota) + " production.";
        } else {
            turn++;
            drawToHandSize();
            status = "Turn " + turn + " of " + turnsThisRound + ". Play up to "
                    + actionsPerTurn + " cards.";
        }
        int turnsRemaining = phase == GamePhase.PLAYING ? turnsThisRound - turnsTaken : 0;
        completedTurnSummary = new TurnSummary(
                completedTurn,
                productionAwarded,
                productionBeforeAward,
                roundProduction,
                quota,
                turnsRemaining,
                phase);
    }

    private void prepareShop() {
        discardPile.addAll(hand);
        hand.clear();
        discardPile.addAll(board.clear());
        Collections.shuffle(discardPile, random);
    }

    private boolean canShop() {
        if (phase != GamePhase.SHOP) {
            status = "The shop is only available after meeting the quota.";
            return false;
        }
        return true;
    }

    private Card findInHand(UUID id) {
        for (Card card : hand) {
            if (card.getId().equals(id)) {
                return card;
            }
        }
        return null;
    }

    private Card findOwnedCard(UUID id) {
        for (Card card : getAllCards()) {
            if (card.getId().equals(id)) {
                return card;
            }
        }
        return null;
    }

    private boolean containsCard(List<Card> cards, UUID id) {
        for (Card card : cards) {
            if (card.getId().equals(id)) {
                return true;
            }
        }
        return false;
    }

    private void removeFromPiles(Card card) {
        drawPile.remove(card);
        discardPile.remove(card);
        hand.remove(card);
    }

    private String format(double value) {
        return value == Math.rint(value) ? Long.toString((long) value) : String.format("%.1f", value);
    }
}
