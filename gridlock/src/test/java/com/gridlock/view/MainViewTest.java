package com.gridlock.view;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import com.gridlock.controller.GameController;
import com.gridlock.model.Card;
import com.gridlock.model.CardType;
import com.gridlock.model.GamePhase;
import com.gridlock.model.GameState;
import java.util.ArrayList;
import java.util.Random;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ChoiceBox;
import javafx.scene.layout.GridPane;
import org.junit.Test;

public class MainViewTest {
    @Test
    public void controllerActionsAndViewRenderEachGamePhase() throws Exception {
        CountDownLatch finished = new CountDownLatch(1);
        AtomicReference<Throwable> failure = new AtomicReference<>();

        Platform.startup(() -> {
            try {
                GameState state = stateWithProductionInHand();
                MainView view = new MainView();
                new GameController(state, view).refresh();
                GridPane initialBoard = (GridPane) view.getCenter();
                double initialBoardWidth = preferredBoardWidth(initialBoard);
                double initialBoardHeight = preferredBoardHeight(initialBoard);
                double initialCellWidth = ((Button) initialBoard.getChildren().get(0)).getPrefWidth();
                assertTrue(initialBoard.getStyle().contains("#111827"));

                button(view, "Start turn").fire();
                assertEquals(GamePhase.PLAYING, state.getPhase());

                buttonStartingWith(view, "Production Building").fire();
                button(view, "EMPTY").fire();
                assertTrue(state.getBoard().getSlot(0, 0).isOccupied());
                button(view, "End turn").fire();
                assertEquals(2, state.getTurn());
                button(view, "Continue").fire();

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
                buttonStartingWith(view, "Upgrade actions per turn").fire();
                assertEquals(3, shopState.getActionsPerTurn());
                assertEquals(34.0, shopState.getShopProduction(), 0.0001);
                buttonStartingWith(view, "Expand board").fire();
                assertEquals(4, shopState.getBoard().getRows());
                assertEquals(4, shopState.getBoard().getColumns());
                assertEquals(16, countButtons(view, "EMPTY"));
                GridPane expandedBoard = (GridPane) view.getCenter();
                assertTrue(((Button) expandedBoard.getChildren().get(0)).getPrefWidth() < initialCellWidth);
                assertEquals(initialBoardWidth, preferredBoardWidth(expandedBoard), 0.0001);
                assertEquals(initialBoardHeight, preferredBoardHeight(expandedBoard), 0.0001);
                assertTrue(expandedBoard.getStyle().contains("#111827"));

                GameState gameOverState = new GameState(new Random(43));
                gameOverState.finishMulligan(new ArrayList<>());
                gameOverState.endTurn();
                gameOverState.endTurn();
                gameOverState.endTurn();
                assertEquals(GamePhase.GAME_OVER, gameOverState.getPhase());
                new GameController(gameOverState, view).refresh();
                button(view, "Play again").fire();
                assertEquals(GamePhase.MULLIGAN, gameOverState.getPhase());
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

    private GameState stateWithProductionInHand() {
        for (int seed = 0; seed < 1000; seed++) {
            GameState state = new GameState(new Random(seed));
            for (Card card : state.getHand()) {
                if (card.getType() == CardType.PRODUCTION) {
                    return state;
                }
            }
        }
        throw new AssertionError("Could not find a deterministic hand with a production card");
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
