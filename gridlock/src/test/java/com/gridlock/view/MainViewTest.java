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
import javafx.scene.control.ScrollPane;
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

                button(view, "Start turn").fire();
                assertEquals(GamePhase.PLAYING, state.getPhase());

                buttonStartingWith(view, "Production Building").fire();
                button(view, "EMPTY").fire();
                assertTrue(state.getBoard().getSlot(0, 0).isOccupied());
                button(view, "End turn").fire();
                assertEquals(2, state.getTurn());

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
                buttonStartingWith(view, "Expand board").fire();
                assertEquals(4, shopState.getBoard().getRows());
                assertEquals(4, shopState.getBoard().getColumns());
                assertEquals(16, countButtons(view, "EMPTY"));

                GameState gameOverState = new GameState(new Random(43));
                gameOverState.finishMulligan(new ArrayList<>());
                gameOverState.endTurn();
                gameOverState.endTurn();
                gameOverState.endTurn();
                assertEquals(GamePhase.GAME_OVER, gameOverState.getPhase());
                view.refresh(gameOverState, null, new ArrayList<>());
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
            if (node instanceof ScrollPane) {
                Node content = ((ScrollPane) node).getContent();
                if (content instanceof Parent) {
                    Button match = findButton((Parent) content, text, startsWith);
                    if (match != null) {
                        return match;
                    }
                }
            }
            else if (node instanceof Parent) {
                Button match = findButton((Parent) node, text, startsWith);
                if (match != null) {
                    return match;
                }
            }
        }
        return null;
    }

    private int countButtons(Parent root, String text) {
        int count = 0;
        for (Node node : root.getChildrenUnmodifiable()) {
            if (node instanceof Button && text.equals(((Button) node).getText())) {
                count++;
            }
            if (node instanceof ScrollPane) {
                Node content = ((ScrollPane) node).getContent();
                if (content instanceof Parent) {
                    count += countButtons((Parent) content, text);
                }
            }
            else if (node instanceof Parent) {
                count += countButtons((Parent) node, text);
            }
        }
        return count;
    }
}
