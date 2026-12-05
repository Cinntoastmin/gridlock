package com.gridlock.view;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import com.gridlock.controller.GameController;
import com.gridlock.model.Card;
import com.gridlock.model.CardType;
import com.gridlock.model.Difficulty;
import com.gridlock.model.GamePhase;
import com.gridlock.model.GameState;
import com.gridlock.model.TurnSummary;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Random;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.ListView;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import org.junit.Test;

public class MainViewTest {
    @Test
    public void controllerActionsAndViewRenderEachGamePhase() throws Exception {
        CountDownLatch finished = new CountDownLatch(1);
        AtomicReference<Throwable> failure = new AtomicReference<>();

        Platform.startup(() -> {
            try {
                GameState state = stateWithHand(
                        CardType.PRODUCTION, CardType.ENHANCER, CardType.AUGMENT, CardType.OVERCLOCK);
                MainView view = new MainView();
                GameController controller = new GameController(state, view);
                controller.refresh();
                GridPane initialBoard = (GridPane) view.getCenter();
                double initialBoardWidth = preferredBoardWidth(initialBoard);
                double initialBoardHeight = preferredBoardHeight(initialBoard);
                double initialCellWidth = ((Button) initialBoard.getChildren().get(0)).getPrefWidth();
                assertTrue(initialBoard.getStyle().contains("#111827"));

                ChoiceBox<Difficulty> difficultyChoice = difficultyChoice(view);
                view.showTurnSummary(new TurnSummary(
                        1, 0, 0, 0, state.getQuota(), 3, GamePhase.PLAYING));
                invokeAllActionHandlers(view);
                invokeAction(difficultyChoice);
                button(view, "Continue").fire();

                Button mulliganCard = buttonStartingWith(view, "Production Building");
                mulliganCard.fire();
                buttonStartingWith(view, "Production Building").fire();
                difficultyChoice.setValue(Difficulty.HARD);
                invokeAction(difficultyChoice);

                Button startTurn = button(view, "Start turn");
                startTurn.fire();
                assertEquals(GamePhase.PLAYING, state.getPhase());
                invokeAction(startTurn);
                invokeAction(difficultyChoice);

                button(view, "EMPTY").fire();
                Card production = cardInHand(state, CardType.PRODUCTION);
                buttonStartingWith(view, "Production Building").fire();
                assertTrue(state.placeCard(production.getId(), 0, 0));
                button(view, "EMPTY").fire();
                assertTrue(state.getBoard().getSlot(0, 0).isOccupied());

                buttonStartingWith(view, "Enhancement Building").fire();
                boardButton(view, 0, 0).fire();
                boardButton(view, 2, 2).fire();
                assertTrue(state.getBoard().getSlot(2, 2).isOccupied());
                assertTrue(view.isTurnSummaryShowing());
                invokeAllActionHandlers(view);
                invokeAction(startTurn);
                button(view, "End turn").fire();
                assertEquals(2, state.getTurn());
                button(view, "Continue").fire();

                Button useOverclock = button(view, "Use selected Overclock");
                invokeAction(useOverclock);
                buttonStartingWith(view, "Augment").fire();
                invokeAction(useOverclock);
                boardButton(view, 0, 1).fire();
                assertFalse(state.getBoard().getSlot(0, 1).isOccupied());
                boardButton(view, 0, 0).fire();
                assertEquals(2, state.getBoard().getSlot(0, 0).getCard().getLevel());
                buttonStartingWith(view, "Overclock").fire();
                button(view, "Use selected Overclock").fire();
                assertTrue(view.isTurnSummaryShowing());
                invokeAllActionHandlers(view);
                button(view, "Continue").fire();
                button(view, "End turn").fire();
                assertEquals(GamePhase.SHOP, state.getPhase());
                invokeAllActionHandlers(view);
                button(view, "Continue").fire();
                controller.stop();

                GameState shopState = new GameState(new Random(41));
                Card highOutput = new Card(CardType.PRODUCTION);
                for (int level = 1; level < 40; level++) {
                    highOutput.upgrade();
                }
                shopState.getBoard().placeCard(highOutput, 0, 0);
                shopState.finishMulligan(new ArrayList<>());
                shopState.endTurn();
                assertEquals(GamePhase.SHOP, shopState.getPhase());
                new GameController(shopState, view).refresh();
                view.showTurnSummary(shopState.consumeTurnSummary());
                selectCardType(view, CardType.AUGMENT);
                invokeAllActionHandlers(view);
                button(view, "Continue").fire();

                selectCard(view, highOutput);
                button(view, "Upgrade selected building (8)").fire();
                assertEquals(41, highOutput.getLevel());
                assertEquals(32.0, shopState.getShopProduction(), 0.0001);

                selectCardType(view, CardType.AUGMENT);
                button(view, "Upgrade selected building (8)").fire();
                assertTrue(shopState.getStatus().contains("building card"));

                int cardsBeforePurchases = shopState.getAllCards().size();
                button(view, "Add production building (12)").fire();
                assertEquals(cardsBeforePurchases + 1, shopState.getAllCards().size());

                selectCardType(view, CardType.OVERCLOCK);
                button(view, "Remove selected card (6)").fire();
                assertEquals(cardsBeforePurchases, shopState.getAllCards().size());

                buttonStartingWith(view, "Upgrade actions per turn").fire();
                assertEquals(3, shopState.getActionsPerTurn());
                assertEquals(8.0, shopState.getShopProduction(), 0.0001);
                buttonStartingWith(view, "Expand board").fire();
                assertEquals(4, shopState.getBoard().getRows());
                assertEquals(4, shopState.getBoard().getColumns());
                assertEquals(16, countButtons(view, "EMPTY"));
                GridPane expandedBoard = (GridPane) view.getCenter();
                assertTrue(((Button) expandedBoard.getChildren().get(0)).getPrefWidth() < initialCellWidth);
                assertEquals(initialBoardWidth, preferredBoardWidth(expandedBoard), 0.0001);
                assertEquals(initialBoardHeight, preferredBoardHeight(expandedBoard), 0.0001);
                assertTrue(expandedBoard.getStyle().contains("#111827"));
                button(view, "Begin next round").fire();
                assertEquals(2, shopState.getRound());
                assertEquals(GamePhase.MULLIGAN, shopState.getPhase());

                GameState gameOverState = new GameState(new Random(43));
                gameOverState.finishMulligan(new ArrayList<>());
                gameOverState.endTurn();
                gameOverState.endTurn();
                gameOverState.endTurn();
                assertEquals(GamePhase.GAME_OVER, gameOverState.getPhase());
                new GameController(gameOverState, view).refresh();
                view.showTurnSummary(gameOverState.consumeTurnSummary());
                Button playAgain = button(view, "Play again");
                invokeAllActionHandlers(view);
                button(view, "Continue").fire();
                playAgain.fire();
                assertEquals(GamePhase.MULLIGAN, gameOverState.getPhase());
                invokeAction(playAgain);
                assertTrue(containsChoiceBox(view));
            } catch (Throwable exception) {
                failure.set(exception);
            } finally {
                finished.countDown();
            }
        });

        assertTrue("JavaFX test did not finish in time", finished.await(20, TimeUnit.SECONDS));
        Platform.exit();
        if (failure.get() != null) {
            throw new AssertionError("JavaFX view test failed", failure.get());
        }
    }

    private GameState stateWithHand(CardType... requiredTypes) {
        for (int seed = 0; seed < 1000; seed++) {
            GameState state = new GameState(new Random(seed));
            ArrayList<CardType> present = new ArrayList<>();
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

    private void selectCardType(MainView view, CardType type) {
        ListView<?> cards = cardList(view);
        assertNotNull("Could not find the shop card list", cards);
        for (int index = 0; index < cards.getItems().size(); index++) {
            Object item = cards.getItems().get(index);
            if (item instanceof Card && ((Card) item).getType() == type) {
                cards.getSelectionModel().select(index);
                return;
            }
        }
        throw new AssertionError("No " + type + " card in the shop list");
    }

    private void selectCard(MainView view, Card selectedCard) {
        ListView<?> cards = cardList(view);
        assertNotNull("Could not find the shop card list", cards);
        for (int index = 0; index < cards.getItems().size(); index++) {
            if (cards.getItems().get(index) == selectedCard) {
                cards.getSelectionModel().select(index);
                return;
            }
        }
        throw new AssertionError("The requested card is not in the shop list");
    }

    private ListView<?> cardList(Parent root) {
        for (Node node : root.getChildrenUnmodifiable()) {
            if (node instanceof ListView) {
                return (ListView<?>) node;
            }
            if (node instanceof Parent) {
                ListView<?> match = cardList((Parent) node);
                if (match != null) {
                    return match;
                }
            }
        }
        return null;
    }

    @SuppressWarnings("unchecked")
    private ChoiceBox<Difficulty> difficultyChoice(MainView view) {
        VBox controls = (VBox) view.getRight();
        for (Node node : controls.getChildrenUnmodifiable()) {
            if (node instanceof ChoiceBox) {
                return (ChoiceBox<Difficulty>) node;
            }
        }
        throw new AssertionError("Could not find the difficulty selector");
    }

    private Button button(Parent root, String text) {
        Button match = findButton(root, text, false);
        assertNotNull("Could not find button: " + text, match);
        return match;
    }

    private Button buttonStartingWith(Parent root, String text) {
        Button match = findButton(root, text, true);
        assertNotNull("Could not find button starting with: " + text, match);
        return match;
    }

    private Button findButton(Parent root, String text, boolean startsWith) {
        for (Node node : root.getChildrenUnmodifiable()) {
            if (node instanceof Button) {
                String buttonText = ((Button) node).getText();
                if (startsWith ? buttonText.startsWith(text) : text.equals(buttonText)) {
                    return (Button) node;
                }
            }
            if (node instanceof Parent) {
                Button match = findButton((Parent) node, text, startsWith);
                if (match != null) {
                    return match;
                }
            }
        }
        return null;
    }

    private Button boardButton(MainView view, int row, int column) {
        GridPane board = (GridPane) view.getCenter();
        for (Node node : board.getChildren()) {
            Integer nodeRow = GridPane.getRowIndex(node);
            Integer nodeColumn = GridPane.getColumnIndex(node);
            if ((nodeRow == null ? 0 : nodeRow) == row
                    && (nodeColumn == null ? 0 : nodeColumn) == column
                    && node instanceof Button) {
                return (Button) node;
            }
        }
        throw new AssertionError("Could not find board slot at " + row + ", " + column);
    }

    private void invokeAllActionHandlers(Parent root) {
        ArrayList<Button> buttons = new ArrayList<>();
        collectButtons(root, buttons);
        for (Button button : buttons) {
            if (!"Continue".equals(button.getText()) && button.getOnAction() != null) {
                invokeAction(button);
            }
        }
    }

    private void collectButtons(Parent root, ArrayList<Button> buttons) {
        for (Node node : root.getChildrenUnmodifiable()) {
            if (node instanceof Button) {
                buttons.add((Button) node);
            }
            if (node instanceof Parent) {
                collectButtons((Parent) node, buttons);
            }
        }
    }

    private void invokeAction(Button button) {
        button.getOnAction().handle(new ActionEvent(button, null));
    }

    private void invokeAction(ChoiceBox<Difficulty> choiceBox) {
        choiceBox.getOnAction().handle(new ActionEvent(choiceBox, null));
    }

    private boolean containsChoiceBox(Parent root) {
        for (Node node : root.getChildrenUnmodifiable()) {
            if (node instanceof ChoiceBox) {
                return true;
            }
            if (node instanceof Parent && containsChoiceBox((Parent) node)) {
                return true;
            }
        }
        return false;
    }

    private int countButtons(Parent root, String text) {
        int count = 0;
        for (Node node : root.getChildrenUnmodifiable()) {
            if (node instanceof Button && text.equals(((Button) node).getText())) {
                count++;
            }
            if (node instanceof Parent) {
                count += countButtons((Parent) node, text);
            }
        }
        return count;
    }

    private double preferredBoardWidth(GridPane board) {
        double width = 0;
        int columns = 0;
        for (Node node : board.getChildren()) {
            Integer row = GridPane.getRowIndex(node);
            if (node instanceof Button && (row == null || row == 0)) {
                width += ((Button) node).getPrefWidth();
                columns++;
            }
        }
        return width + Math.max(0, columns - 1) * board.getHgap();
    }

    private double preferredBoardHeight(GridPane board) {
        double height = 0;
        int rows = 0;
        for (Node node : board.getChildren()) {
            Integer column = GridPane.getColumnIndex(node);
            if (node instanceof Button && (column == null || column == 0)) {
                height += ((Button) node).getPrefHeight();
                rows++;
            }
        }
        return height + Math.max(0, rows - 1) * board.getVgap();
    }
}
