package com.gridlock.controller;

import com.gridlock.model.Card;
import com.gridlock.model.CardType;
import com.gridlock.model.Difficulty;
import com.gridlock.model.GameState;
import com.gridlock.model.TurnSummary;
import com.gridlock.view.MainView;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Coordinates user actions between the game state and JavaFX view.
 */
public final class GameController {
    private final GameState gameState;
    private final MainView mainView;
    private final List<UUID> mulliganSelection = new ArrayList<>();
    private UUID selectedCardId;

    /**
     * Creates a controller and connects it to the supplied view.
     *
     * @param gameState the game state to update
     * @param mainView the view that receives state updates
     */
    public GameController(GameState gameState, MainView mainView) {
        this.gameState = gameState;
        this.mainView = mainView;
        mainView.setActions(new MainView.Actions() {
            @Override
            public void selectCard(UUID cardId) {
                if (!isTurnSummaryShowing()) {
                    selectHandCard(cardId);
                }
            }

            @Override
            public void selectMulliganCard(UUID cardId) {
                if (!isTurnSummaryShowing()) {
                    toggleMulliganCard(cardId);
                }
            }

            @Override
            public void placeCard(int row, int column) {
                if (!isTurnSummaryShowing()) {
                    playOnSlot(row, column);
                }
            }

            @Override
            public void playOverclock() {
                if (!isTurnSummaryShowing()) {
                    useOverclock();
                }
            }

            @Override
            public void finishMulligan() {
                if (!isTurnSummaryShowing()) {
                    startRound();
                }
            }

            @Override
            public void endTurn() {
                if (!isTurnSummaryShowing()) {
                    gameState.endTurn();
                    refreshAfterTurnAction();
                }
            }

            @Override
            public void setDifficulty(Difficulty difficulty) {
                if (!isTurnSummaryShowing()) {
                    gameState.setDifficulty(difficulty);
                    refresh();
                }
            }

            @Override
            public void playAgain() {
                if (!isTurnSummaryShowing()) {
                    if (gameState.playAgain()) {
                        mulliganSelection.clear();
                        selectedCardId = null;
                    }
                    refresh();
                }
            }

            @Override
            public void upgradeCard(UUID cardId) {
                if (!isTurnSummaryShowing()) {
                    gameState.upgradeCard(cardId);
                    refresh();
                }
            }

            @Override
            public void addCard() {
                if (!isTurnSummaryShowing()) {
                    gameState.addProductionCard();
                    refresh();
                }
            }

            @Override
            public void removeCard(UUID cardId) {
                if (!isTurnSummaryShowing()) {
                    gameState.removeCard(cardId);
                    refresh();
                }
            }

            @Override
            public void upgradeActionsPerTurn() {
                if (!isTurnSummaryShowing()) {
                    gameState.upgradeActionsPerTurn();
                    refresh();
                }
            }

            @Override
            public void expandBoard() {
                if (!isTurnSummaryShowing()) {
                    gameState.expandBoard();
                    refresh();
                }
            }

            @Override
            public void finishShop() {
                if (!isTurnSummaryShowing()) {
                    gameState.finishShop();
                    mulliganSelection.clear();
                    selectedCardId = null;
                    refresh();
                }
            }
        });
    }

    /**
     * Refreshes the view from the current game state.
     */
    public void refresh() {
        mainView.refresh(gameState, selectedCardId, mulliganSelection);
    }

    /**
     * Releases controller resources when the application stops.
     */
    public void stop() {
    }

    private boolean isTurnSummaryShowing() {
        return mainView.isTurnSummaryShowing();
    }

    private void selectHandCard(UUID cardId) {
        selectedCardId = cardId;
        refresh();
    }

    private void toggleMulliganCard(UUID cardId) {
        if (mulliganSelection.contains(cardId)) {
            mulliganSelection.remove(cardId);
        } else {
            mulliganSelection.add(cardId);
        }
        refresh();
    }

    private void playOnSlot(int row, int column) {
        if (selectedCardId == null) {
            return;
        }
        Card selected = null;
        for (Card card : gameState.getHand()) {
            if (card.getId().equals(selectedCardId)) {
                selected = card;
                break;
            }
        }
        if (selected == null) {
            selectedCardId = null;
        } else if (selected.getType() == CardType.AUGMENT) {
            if (gameState.augmentCard(selectedCardId, row, column)) {
                selectedCardId = null;
            }
        } else {
            if (gameState.placeCard(selectedCardId, row, column)) {
                selectedCardId = null;
            }
        }
        refreshAfterTurnAction();
    }

    private void useOverclock() {
        if (selectedCardId != null) {
            if (gameState.playOverclock(selectedCardId)) {
                selectedCardId = null;
            }
        }
        refreshAfterTurnAction();
    }

    private void refreshAfterTurnAction() {
        TurnSummary summary = gameState.consumeTurnSummary();
        refresh();
        if (summary != null) {
            mainView.showTurnSummary(summary);
        }
    }

    private void startRound() {
        if (gameState.finishMulligan(new ArrayList<>(mulliganSelection))) {
            mulliganSelection.clear();
            selectedCardId = null;
        }
        refresh();
    }
}
