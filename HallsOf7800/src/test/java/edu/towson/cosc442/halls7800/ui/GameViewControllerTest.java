package edu.towson.cosc442.halls7800.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.towson.cosc442.halls7800.engine.GameSession;
import edu.towson.cosc442.halls7800.gen.FixedFloorSource;
import edu.towson.cosc442.halls7800.item.Inventory;
import edu.towson.cosc442.halls7800.item.Potion;
import edu.towson.cosc442.halls7800.world.Position;
import javafx.scene.input.KeyCode;
import org.junit.jupiter.api.Test;

class GameViewControllerTest {

    @Test
    void lookModeTakesPriorityOverMovementAndEscape() {
        GameSession game = newGame();
        RecordingActions actions = new RecordingActions();
        GameViewController controller = controller(game, actions);
        controller.keyPressed(KeyCode.L);
        Position start = game.player().position();
        int turn = game.turn();

        controller.keyPressed(KeyCode.RIGHT);
        controller.keyPressed(KeyCode.ESCAPE);

        assertEquals(start, game.player().position());
        assertEquals(turn, game.turn());
        assertEquals(0, actions.quitRequests);
        assertNull(controller.lookCursor());
    }

    @Test
    void pendingItemSelectionUsesItsInventoryLetterAndConsumesOneTurn() {
        GameSession game = newGame();
        game.player().inventory().add(new Potion(Potion.Kind.HEALING, 1));
        Potion potion = game.player().inventory().ofType(Potion.class).stream()
                .filter(item -> item.kind() == Potion.Kind.HEALING).findFirst().orElseThrow();
        game.player().takeDamage(10);
        int startingHp = game.player().hp();
        int quantity = potion.quantity();
        int slot = game.player().inventory().indexOf(potion);
        KeyCode potionKey = KeyCode.valueOf(
                String.valueOf(Character.toUpperCase(Inventory.letterFor(slot))));
        GameViewController controller = controller(game, new RecordingActions());

        controller.keyPressed(KeyCode.U);
        controller.keyPressed(potionKey);

        assertTrue(game.player().hp() > startingHp);
        assertEquals(1, game.turn());
        assertEquals(quantity - 1, potion.quantity());
    }

    @Test
    void escapeClosesHelpBeforeRequestingToQuit() {
        GameSession game = newGame();
        RecordingActions actions = new RecordingActions();
        GameViewController controller = controller(game, actions);
        controller.keyPressed(KeyCode.F1);

        controller.keyPressed(KeyCode.ESCAPE);

        assertFalse(controller.showHelp());
        assertEquals(0, actions.quitRequests);

        controller.keyPressed(KeyCode.ESCAPE);

        assertEquals(1, actions.quitRequests);
    }

    @Test
    void statusFormatterShowsCurrentFloorAndPlayerStatus() {
        GameSession game = newGame();
        String floorText = GameStatusFormatter.floorText(game, game.currentFloor());
        String statusText = GameStatusFormatter.statusText(game, game.player(), game.currentFloor());

        assertTrue(floorText.startsWith("Test Room\nDepth 0 of "));
        assertTrue(statusText.startsWith("Level   1"));
        assertFalse(statusText.contains("Tester"));
        assertTrue(statusText.contains("\nTurn    "));
        assertTrue(statusText.contains("\nSeed    12"));
    }

    @Test
    void onlyTheExactNoteNameIsMarkedForOrangeDisplay() {
        assertTrue(GameStatusFormatter.isOrangePlayerName("Note"));
        assertFalse(GameStatusFormatter.isOrangePlayerName("note"));
        assertFalse(GameStatusFormatter.isOrangePlayerName("Noteworthy"));
        assertFalse(GameStatusFormatter.isOrangePlayerName("Adventurer"));
    }

    private static GameSession newGame() {
        return new GameSession(12L,
                new FixedFloorSource().add("Test Room", "#########", "#@......#", "#########"),
                "Tester");
    }

    private static GameViewController controller(GameSession game, RecordingActions actions) {
        return new GameViewController(game, ignored -> actions.quitRequests++, ignored -> { },
                () -> { }, () -> { }, () -> { });
    }

    private static final class RecordingActions {
        private int quitRequests;
    }
}
