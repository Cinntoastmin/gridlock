# Turn-End Interstitial

## Summary

Add a brief, blocking turn-end presentation that makes turn completion unmistakable, animates the factory's production being added to the round total, and shows how many turns remain to meet the quota.

The turn resolves in [`GameState.java`](../../gridlock/src/main/java/com/gridlock/model/GameState.java), whether the player ends it manually or uses their last action. [`GameController.java`](../../gridlock/src/main/java/com/gridlock/controller/GameController.java) coordinates the transition, and [`MainView.java`](../../gridlock/src/main/java/com/gridlock/view/MainView.java) renders the turn, quota, and production UI.

## Recommended Experience

- Show a prominent **Turn complete** interstitial after every turn, regardless of whether it ended manually or automatically.
- Display the factory's turn production being added to the round total, animate quota progress, and show turns remaining.
- Keep all values readable without animation and provide a **Continue** action so the player can proceed as soon as they are ready.
- When the quota is met or the game ends, show the appropriate result instead of a misleading remaining-turn count.
- Distinguish Overclock's immediate production from the factory output awarded at turn end to avoid double-counting.

## Implementation Plan

### 1. Capture the turn result at resolution

Have the model provide a turn summary containing:

- Production awarded at turn end
- Updated round production and quota
- Turns remaining, when the quota is still unmet
- The resulting game phase

Ensure the summary is available for both manual end-turn and automatic completion after the last action. Keep the summary about game state, not animation details.

### 2. Coordinate the interstitial

Have the controller pass the completed-turn summary to the view and block gameplay input until the interstitial is dismissed. Resolve the game turn once; the presentation must not delay or repeat model updates.

### 3. Implement the view animation

In `MainView`, show the turn-complete overlay and animate the production amount into the round total and quota progress. On **Continue**, reveal the next playable state or the shop/game-over state. Ensure the displayed values remain clear when motion is skipped or reduced.

### 4. Add focused tests

- In [`GameStateTest.java`](../../gridlock/src/test/java/com/gridlock/model/GameStateTest.java), cover manual and automatic turn completion, production accounting, remaining turns, quota met, and game over.
- In [`MainViewTest.java`](../../gridlock/src/test/java/com/gridlock/view/MainViewTest.java), verify the interstitial information and that gameplay controls are unavailable until it closes.

## Acceptance Criteria

- The interstitial appears after manually ending a turn and after exhausting the action limit.
- It shows the turn-end production award, updated total versus quota, and remaining turns when applicable.
- Overclock's immediate production is not counted twice in the turn-end presentation.
- Players cannot take gameplay actions during the interstitial; continuing reveals the correct next phase.
- The result remains understandable when animation is skipped or reduced.
