package com.gridlock.view;

import com.gridlock.model.BoardSlot;
import com.gridlock.model.Card;
import com.gridlock.model.CardType;
import com.gridlock.model.Difficulty;
import com.gridlock.model.GamePhase;
import com.gridlock.model.GameState;
import com.gridlock.model.TurnSummary;
import java.util.List;
import java.util.UUID;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

/**
 * JavaFX view for the board, hand, status, and phase controls.
 */
public final class MainView extends BorderPane {
    private static final double BASE_CELL_WIDTH = 172;
    private static final double BASE_CELL_HEIGHT = 132;
    private static final double BOARD_GAP = 8;

    /**
     * Actions forwarded from view controls to the game controller.
     */
    public interface Actions {
        /** Selects a card in hand for placement or use. */
        void selectCard(UUID cardId);
        /** Toggles a hand card as a mulligan selection. */
        void selectMulliganCard(UUID cardId);
        /** Places or augments at the requested board coordinate. */
        void placeCard(int row, int column);
        /** Uses the selected Overclock card. */
        void playOverclock();
        /** Finishes mulligan and starts the round. */
        void finishMulligan();
        /** Ends the current turn. */
        void endTurn();
        /** Changes the game difficulty. */
        void setDifficulty(Difficulty difficulty);
        /** Starts a new game after game over. */
        void playAgain();
        /** Upgrades the selected owned card. */
        void upgradeCard(UUID cardId);
        /** Adds a production card in the shop. */
        void addCard();
        /** Removes the selected owned card. */
        void removeCard(UUID cardId);
        /** Purchases one additional action per turn. */
        void upgradeActionsPerTurn();
        /** Purchases a one-row-and-column board expansion. */
        void expandBoard();
        /** Finishes the shop and starts the next round. */
        void finishShop();
    }

    private final Label roundLabel = new Label();
    private final Label quotaLabel = new Label();
    private final Label productionLabel = new Label();
    private final Label factoryLabel = new Label();
    private final Label turnLabel = new Label();
    private final Label statusLabel = new Label();
    private final GridPane boardView = new GridPane();
    private final HBox handView = new HBox(10);
    private final StackPane turnSummaryOverlay = new StackPane();
    private final Label turnSummaryHeading = new Label();
    private final Label productionGainLabel = new Label();
    private final Label productionTotalLabel = new Label();
    private final Label finalTotalLabel = new Label();
    private final Label turnsRemainingLabel = new Label();
    private final ProgressBar quotaProgressBar = new ProgressBar();
    private final Button continueAfterTurnButton = new Button("Continue");
    private final DoubleProperty animatedProduction = new SimpleDoubleProperty();
    private final DoubleProperty animatedQuotaProgress = new SimpleDoubleProperty();
    private double animatedQuota;
    private Timeline turnSummaryAnimation;
    private Actions actions;

    /** Creates and lays out the main view. */
    public MainView() {
        setPadding(new Insets(18));
        setStyle("-fx-background-color: #111827; -fx-font-family: 'Segoe UI';");
        buildLayout();
        buildTurnSummaryOverlay();
        getChildren().add(turnSummaryOverlay);
        turnSummaryOverlay.setVisible(false);
        turnSummaryOverlay.setManaged(false);
    }

    /**
     * Connects view controls to controller callbacks.
     *
     * @param actions callback implementation
     */
    public void setActions(Actions actions) {
        this.actions = actions;
    }

    /**
     * Rebuilds controls and labels from the current game state.
     *
     * @param state state to display
     * @param selectedCardId currently selected hand card, or {@code null}
     * @param mulliganSelection cards selected for mulligan
     */
    public void refresh(GameState state, UUID selectedCardId, List<UUID> mulliganSelection) {
        roundLabel.setText("ROUND " + state.getRound());
        quotaLabel.setText("Quota: " + format(state.getQuota()));
        productionLabel.setText("Round production: " + format(state.getRoundProduction()));
        factoryLabel.setText("Factory / turn: " + format(state.getFactoryProduction()));
        turnLabel.setText("Turn " + state.getTurn() + " / " + state.getTurnsThisRound()
                + "     Actions " + state.getCardsPlayedThisTurn() + " / " + state.getActionsPerTurn());
        statusLabel.setText(state.getStatus());

        refreshBoard(state, selectedCardId);
        refreshHand(state, selectedCardId, mulliganSelection);
        updatePhaseControls(state, selectedCardId);
    }

    /**
     * Displays the summary for a completed turn and animates its production award.
     *
     * @param summary completed turn details
     */
    public void showTurnSummary(TurnSummary summary) {
        if (turnSummaryAnimation != null) {
            turnSummaryAnimation.stop();
        }

        GamePhase resultingPhase = summary.getResultingPhase();
        if (resultingPhase == GamePhase.SHOP) {
            turnSummaryHeading.setText("QUOTA MET!");
            turnsRemainingLabel.setText("Upgrade phase unlocked.");
        } else if (resultingPhase == GamePhase.GAME_OVER) {
            turnSummaryHeading.setText("QUOTA MISSED");
            turnsRemainingLabel.setText("No turns remain. The factory did not meet its quota.");
        } else {
            turnSummaryHeading.setText("TURN " + summary.getTurn() + " COMPLETE");
            int turnsRemaining = summary.getTurnsRemaining();
            turnsRemainingLabel.setText(turnsRemaining + (turnsRemaining == 1
                    ? " turn remains to meet quota."
                    : " turns remain to meet quota."));
        }

        double start = summary.getRoundProductionBeforeAward();
        double end = summary.getRoundProductionAfterAward();
        double quota = summary.getQuota();
        animatedQuota = quota;
        productionGainLabel.setText("+" + format(summary.getProductionAwarded()) + " production");
        finalTotalLabel.setText("Final total: " + format(end) + " / " + format(quota));
        animatedProduction.set(start);
        animatedQuotaProgress.set(progressFor(start, quota));
        updateAnimatedProduction();
        updateAnimatedProgress();
        productionGainLabel.setOpacity(0);
        productionGainLabel.setScaleX(0.82);
        productionGainLabel.setScaleY(0.82);

        turnSummaryOverlay.setVisible(true);
        turnSummaryOverlay.toFront();
        setGameContentDisabled(true);

        turnSummaryAnimation = new Timeline(
                new KeyFrame(Duration.millis(850),
                        new KeyValue(animatedProduction, end, Interpolator.EASE_OUT),
                        new KeyValue(animatedQuotaProgress, progressFor(end, quota), Interpolator.EASE_OUT),
                        new KeyValue(productionGainLabel.opacityProperty(), 1, Interpolator.EASE_OUT),
                        new KeyValue(productionGainLabel.scaleXProperty(), 1, Interpolator.EASE_OUT),
                        new KeyValue(productionGainLabel.scaleYProperty(), 1, Interpolator.EASE_OUT)));
        turnSummaryAnimation.play();
    }

    /** @return whether the completed-turn interstitial is currently visible */
    public boolean isTurnSummaryShowing() {
        return turnSummaryOverlay.isVisible();
    }

    @Override
    protected void layoutChildren() {
        super.layoutChildren();
        Insets insets = getInsets();
        turnSummaryOverlay.resizeRelocate(
                insets.getLeft(),
                insets.getTop(),
                Math.max(0, getWidth() - insets.getLeft() - insets.getRight()),
                Math.max(0, getHeight() - insets.getTop() - insets.getBottom()));
    }

    private void buildLayout() {
        Label title = new Label("GRIDLOCK");
        title.setStyle("-fx-text-fill: #f9fafb; -fx-font-size: 24px; -fx-font-weight: bold;");
        roundLabel.setStyle("-fx-text-fill: #a5b4fc; -fx-font-size: 14px; -fx-font-weight: bold;");

        HBox metrics = new HBox(28, roundLabel, quotaLabel, productionLabel, factoryLabel);
        styleMetric(quotaLabel);
        styleMetric(productionLabel);
        styleMetric(factoryLabel);
        VBox header = new VBox(12, title, metrics, turnLabel);
        turnLabel.setStyle("-fx-text-fill: #cbd5e1; -fx-font-size: 13px;");
        header.setPadding(new Insets(0, 0, 18, 0));
        setTop(header);

        boardView.setHgap(BOARD_GAP);
        boardView.setVgap(BOARD_GAP);
        boardView.setAlignment(Pos.CENTER);
        boardView.setStyle("-fx-background-color: #111827;");
        setCenter(boardView);

        statusLabel.setWrapText(true);
        statusLabel.setMinHeight(44);
        statusLabel.setStyle("-fx-text-fill: #cbd5e1; -fx-font-size: 14px;");
        VBox footer = new VBox(12, statusLabel, handView);
        footer.setPadding(new Insets(18, 0, 0, 0));
        setBottom(footer);
    }

    private void buildTurnSummaryOverlay() {
        turnSummaryOverlay.setAlignment(Pos.CENTER);
        turnSummaryOverlay.setPickOnBounds(true);
        turnSummaryOverlay.setStyle("-fx-background-color: rgba(3, 7, 18, 0.88);");

        VBox panel = new VBox(16);
        panel.setAlignment(Pos.CENTER);
        panel.setMaxWidth(420);
        panel.setPadding(new Insets(30));
        panel.setStyle("-fx-background-color: #1f2937; -fx-background-radius: 16;"
                + " -fx-border-color: #6366f1; -fx-border-radius: 16;");

        turnSummaryHeading.setStyle("-fx-text-fill: #a5b4fc; -fx-font-size: 24px; -fx-font-weight: bold;");
        productionGainLabel.setStyle("-fx-text-fill: #86efac; -fx-font-size: 30px; -fx-font-weight: bold;");
        productionTotalLabel.setStyle("-fx-text-fill: #f9fafb; -fx-font-size: 18px; -fx-font-weight: bold;");
        finalTotalLabel.setStyle("-fx-text-fill: #cbd5e1; -fx-font-size: 14px;");
        turnsRemainingLabel.setWrapText(true);
        turnsRemainingLabel.setStyle("-fx-text-fill: #cbd5e1; -fx-font-size: 15px;");
        quotaProgressBar.setMaxWidth(Double.MAX_VALUE);
        quotaProgressBar.setPrefHeight(18);
        continueAfterTurnButton.setStyle(
                "-fx-background-color: #4f46e5; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 10 24;");
        continueAfterTurnButton.setOnAction(event -> dismissTurnSummary());

        animatedProduction.addListener((observable, oldValue, newValue) -> updateAnimatedProduction());
        animatedQuotaProgress.addListener((observable, oldValue, newValue) -> updateAnimatedProgress());
        panel.getChildren().addAll(
                turnSummaryHeading,
                productionGainLabel,
                productionTotalLabel,
                quotaProgressBar,
                finalTotalLabel,
                turnsRemainingLabel,
                continueAfterTurnButton);
        turnSummaryOverlay.getChildren().add(panel);
    }

    private void dismissTurnSummary() {
        if (turnSummaryAnimation != null) {
            turnSummaryAnimation.stop();
            turnSummaryAnimation = null;
        }
        turnSummaryOverlay.setVisible(false);
        setGameContentDisabled(false);
    }

    private void setGameContentDisabled(boolean disabled) {
        Node[] content = {getTop(), getCenter(), getRight(), getBottom()};
        for (Node node : content) {
            if (node != null) {
                node.setDisable(disabled);
            }
        }
    }

    private void updateAnimatedProduction() {
        productionTotalLabel.setText(
                "Round total: " + format(animatedProduction.get()) + " / " + format(animatedQuota));
    }

    private void updateAnimatedProgress() {
        quotaProgressBar.setProgress(animatedQuotaProgress.get());
    }

    private double progressFor(double production, double quota) {
        return quota <= 0 ? 1 : Math.max(0, Math.min(1, production / quota));
    }

    private void refreshBoard(GameState state, UUID selectedCardId) {
        boardView.getChildren().clear();
        int rows = state.getBoard().getRows();
        int columns = state.getBoard().getColumns();
        double boardWidth = GameState.BOARD_COLUMNS * BASE_CELL_WIDTH
                + (GameState.BOARD_COLUMNS - 1) * BOARD_GAP;
        double boardHeight = GameState.BOARD_ROWS * BASE_CELL_HEIGHT
                + (GameState.BOARD_ROWS - 1) * BOARD_GAP;
        double cellWidth = (boardWidth - (columns - 1) * BOARD_GAP) / columns;
        double cellHeight = (boardHeight - (rows - 1) * BOARD_GAP) / rows;
        double fontSize = Math.max(6, Math.min(14, Math.min(cellWidth / 12, cellHeight / 8)));

        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                BoardSlot slot = state.getBoard().getSlot(row, column);
                Button tile = new Button();
                tile.setMinSize(cellWidth, cellHeight);
                tile.setPrefSize(cellWidth, cellHeight);
                tile.setMaxSize(cellWidth, cellHeight);
                if (slot.getCard() == null) {
                    tile.setText("EMPTY");
                    tile.setStyle(boardStyle(false, Math.min(13, fontSize)));
                } else {
                    Card card = slot.getCard();
                    tile.setText(card.getName() + "\nLv. " + card.getLevel()
                            + (card.getType() == CardType.PRODUCTION
                            ? "\n" + format(card.getBaseProduction()) + " base / turn" : ""));
                    tile.setStyle(boardStyle(true, fontSize));
                }
                int targetRow = row;
                int targetColumn = column;
                tile.setOnAction(event -> actions.placeCard(targetRow, targetColumn));
                boardView.add(tile, column, row);
            }
        }
    }

    private void refreshHand(GameState state, UUID selectedCardId, List<UUID> mulliganSelection) {
        handView.getChildren().clear();
        for (Card card : state.getHand()) {
            Button cardButton = new Button(card.getName() + "\nLv. " + card.getLevel());
            cardButton.setPrefSize(158, 74);
            cardButton.setMaxWidth(Double.MAX_VALUE);
            boolean selected = card.getId().equals(selectedCardId);
            boolean mulliganed = mulliganSelection.contains(card.getId());
            cardButton.setStyle(cardStyle(selected, mulliganed));
            cardButton.setOnAction(event -> {
                if (state.getPhase() == GamePhase.MULLIGAN) {
                    actions.selectMulliganCard(card.getId());
                } else {
                    actions.selectCard(card.getId());
                }
            });
            handView.getChildren().add(cardButton);
        }
    }

    private void updatePhaseControls(GameState state, UUID selectedCardId) {
        VBox controls = new VBox(12);
        controls.setPrefWidth(245);
        controls.setPadding(new Insets(14));
        controls.setStyle("-fx-background-color: #1f2937; -fx-background-radius: 12;");

        if (state.getPhase() == GamePhase.MULLIGAN) {
            Label help = helpText("Choose cards to replace. New cards are drawn before the selected cards are shuffled back.");
            ChoiceBox<Difficulty> difficultyChoice = new ChoiceBox<>();
            difficultyChoice.getItems().addAll(Difficulty.values());
            difficultyChoice.setValue(state.getDifficulty());
            difficultyChoice.setOnAction(event -> actions.setDifficulty(difficultyChoice.getValue()));
            difficultyChoice.setDisable(state.getRound() != 1 || state.getTurn() != 1);
            Button continueButton = primaryButton("Start turn");
            continueButton.setOnAction(event -> actions.finishMulligan());
            controls.getChildren().addAll(heading("MULLIGAN"), help, difficultyChoice, continueButton);
        } else if (state.getPhase() == GamePhase.PLAYING) {
            Button overclockButton = primaryButton("Use selected Overclock");
            overclockButton.setOnAction(event -> actions.playOverclock());
            overclockButton.setDisable(!isSelectedType(state, selectedCardId, CardType.OVERCLOCK));
            Button endTurnButton = primaryButton("End turn");
            endTurnButton.setOnAction(event -> actions.endTurn());
            controls.getChildren().addAll(
                    heading("YOUR FACTORY"),
                    helpText("Select a building, then click an empty slot. Select an augment and click a building to upgrade it."),
                    overclockButton,
                    endTurnButton);
        } else if (state.getPhase() == GamePhase.SHOP) {
            ListView<Card> cards = new ListView<>();
            cards.getItems().addAll(state.getAllCards());
            cards.setPrefHeight(180);
            Button upgrade = primaryButton("Upgrade selected building (8)");
            upgrade.setOnAction(event -> {
                Card card = cards.getSelectionModel().getSelectedItem();
                if (card != null) {
                    actions.upgradeCard(card.getId());
                }
            });
            Button remove = secondaryButton("Remove selected card (6)");
            remove.setOnAction(event -> {
                Card card = cards.getSelectionModel().getSelectedItem();
                if (card != null) {
                    actions.removeCard(card.getId());
                }
            });
            Button add = secondaryButton("Add production building (12)");
            add.setOnAction(event -> actions.addCard());
            Button upgradeActions = secondaryButton("Upgrade actions per turn ("
                    + format(state.getQuota()) + ")");
            upgradeActions.setOnAction(event -> actions.upgradeActionsPerTurn());
            Button expand = secondaryButton("Expand board (+1 row, +1 column; "
                    + format(state.getQuota()) + ")");
            expand.setOnAction(event -> actions.expandBoard());
            Button nextRound = primaryButton("Begin next round");
            nextRound.setOnAction(event -> actions.finishShop());
            controls.getChildren().addAll(
                    heading("UPGRADE PHASE"),
                    helpText("Production available: " + format(state.getShopProduction())
                            + ". Any remainder carries into the next round."),
                    cards, upgrade, remove, add, upgradeActions, expand, nextRound);
        } else {
            Button playAgain = primaryButton("Play again");
            playAgain.setOnAction(event -> actions.playAgain());
            controls.getChildren().addAll(
                    heading("GAME OVER"),
                    helpText(state.getStatus()),
                    helpText("Final production: " + format(state.getRoundProduction())
                            + " / " + format(state.getQuota())),
                    playAgain);
        }
        setRight(controls);
    }

    private boolean isSelectedType(GameState state, UUID selected, CardType type) {
        if (selected == null) {
            return false;
        }
        for (Card card : state.getHand()) {
            if (card.getId().equals(selected)) {
                return card.getType() == type;
            }
        }
        return false;
    }

    private Label heading(String text) {
        Label label = new Label(text);
        label.setStyle("-fx-text-fill: #f9fafb; -fx-font-weight: bold; -fx-font-size: 15px;");
        return label;
    }

    private Label helpText(String text) {
        Label label = new Label(text);
        label.setWrapText(true);
        label.setStyle("-fx-text-fill: #cbd5e1; -fx-font-size: 12px;");
        return label;
    }

    private Button primaryButton(String text) {
        Button button = new Button(text);
        button.setMaxWidth(Double.MAX_VALUE);
        button.setStyle("-fx-background-color: #4f46e5; -fx-text-fill: white; -fx-font-weight: bold;");
        return button;
    }

    private Button secondaryButton(String text) {
        Button button = new Button(text);
        button.setMaxWidth(Double.MAX_VALUE);
        button.setStyle("-fx-background-color: #374151; -fx-text-fill: #f9fafb;");
        return button;
    }

    private void styleMetric(Label label) {
        label.setStyle("-fx-text-fill: #e2e8f0; -fx-font-size: 13px;");
    }

    private String boardStyle(boolean occupied, double fontSize) {
        return occupied
                ? "-fx-background-color: #3730a3; -fx-text-fill: #ffffff; -fx-font-size: "
                        + fontSize + "px; -fx-background-radius: 10;"
                : "-fx-background-color: #1f2937; -fx-text-fill: #94a3b8; -fx-font-size: "
                        + fontSize + "px; -fx-border-color: #475569; -fx-border-radius: 10; -fx-background-radius: 10;";
    }

    private String cardStyle(boolean selected, boolean mulliganed) {
        String color = mulliganed ? "#7f1d1d" : selected ? "#312e81" : "#1f2937";
        return "-fx-background-color: " + color
                + "; -fx-text-fill: #f9fafb; -fx-font-size: 12px; -fx-background-radius: 10;";
    }

    private String format(double value) {
        return value == Math.rint(value) ? Long.toString((long) value) : String.format("%.1f", value);
    }
}
