package edu.towson.cosc442.halls7800.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.towson.cosc442.halls7800.engine.GameSession;
import edu.towson.cosc442.halls7800.gen.FixedFloorSource;
import edu.towson.cosc442.halls7800.item.Inventory;
import edu.towson.cosc442.halls7800.item.Potion;
import edu.towson.cosc442.halls7800.ui.audio.AudioPlayer;
import edu.towson.cosc442.halls7800.ui.audio.Tune;
import edu.towson.cosc442.halls7800.world.Position;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import javafx.application.Platform;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.VBox;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class GameViewTest {

    @BeforeAll
    static void startJavaFx() throws Exception {
        Platform.startup(() -> { });
        onJavaFxThread(() -> null);
    }

    @AfterAll
    static void stopJavaFx() {
        Platform.exit();
    }

    @Test
    void lookModeTakesPriorityOverMovementAndEscape() throws Exception {
        Fixture fixture = onJavaFxThread(GameViewTest::newFixture);
        Position start = fixture.game().player().position();
        int turn = fixture.game().turn();

        onJavaFxThread(() -> {
            fixture.view().keyPressed(KeyCode.L);
            fixture.view().keyPressed(KeyCode.RIGHT);
            fixture.view().keyPressed(KeyCode.ESCAPE);
            return null;
        });

        assertEquals(start, fixture.game().player().position());
        assertEquals(turn, fixture.game().turn());
        assertEquals(0, fixture.listener().quitRequests);
    }

    @Test
    void pendingItemSelectionUsesItsInventoryLetterAndConsumesOneTurn() throws Exception {
        Fixture fixture = onJavaFxThread(GameViewTest::newFixture);
        fixture.game().player().inventory().add(new Potion(Potion.Kind.HEALING, 1));
        Potion potion = fixture.game().player().inventory().ofType(Potion.class).stream()
                .filter(item -> item.kind() == Potion.Kind.HEALING).findFirst().orElseThrow();
        fixture.game().player().takeDamage(10);
        int startingHp = fixture.game().player().hp();
        int quantity = potion.quantity();
        int slot = fixture.game().player().inventory().indexOf(potion);
        KeyCode potionKey = KeyCode.valueOf(
                String.valueOf(Character.toUpperCase(Inventory.letterFor(slot))));

        onJavaFxThread(() -> {
            fixture.view().keyPressed(KeyCode.U);
            fixture.view().keyPressed(potionKey);
            return null;
        });

        assertTrue(fixture.game().player().hp() > startingHp);
        assertEquals(1, fixture.game().turn());
        assertEquals(quantity - 1, potion.quantity());
    }

    @Test
    void escapeClosesHelpBeforeRequestingToQuit() throws Exception {
        Fixture fixture = onJavaFxThread(GameViewTest::newFixture);

        onJavaFxThread(() -> {
            fixture.view().keyPressed(KeyCode.F1);
            fixture.view().keyPressed(KeyCode.ESCAPE);
            return null;
        });

        assertEquals(0, fixture.listener().quitRequests);
        onJavaFxThread(() -> {
            fixture.view().keyPressed(KeyCode.ESCAPE);
            return null;
        });
        assertEquals(1, fixture.listener().quitRequests);
    }

    @Test
    void refreshShowsCurrentFloorAndPlayerStatus() throws Exception {
        Fixture fixture = onJavaFxThread(GameViewTest::newFixture);
        String[] displayedStatus = onJavaFxThread(() -> {
            fixture.view().refresh();
            VBox sidePanel = (VBox) ((ScrollPane) fixture.view().getRight()).getContent();
            return new String[] {
                ((Label) sidePanel.getChildren().get(1)).getText(),
                ((Label) sidePanel.getChildren().get(2)).getText()
            };
        });

        assertTrue(displayedStatus[0].startsWith("Test Room\nDepth 0 of "));
        assertTrue(displayedStatus[1].contains("Tester"));
        assertTrue(displayedStatus[1].contains("\nTurn    "));
        assertTrue(displayedStatus[1].contains("\nSeed    12"));
    }

    private static Fixture newFixture() {
        GameSession game = new GameSession(12L,
                new FixedFloorSource().add("Test Room", "#########", "#@......#", "#########"),
                "Tester");
        RecordingListener listener = new RecordingListener();
        GameView view = new GameView(game, listener, new QuietAudioPlayer());
        return new Fixture(game, listener, view);
    }

    private static <T> T onJavaFxThread(Callable<T> action) throws Exception {
        FutureTask<T> task = new FutureTask<>(action);
        Platform.runLater(task);
        try {
            return task.get(10, TimeUnit.SECONDS);
        } catch (ExecutionException exception) {
            throw new AssertionError(exception.getCause());
        }
    }

    private record Fixture(GameSession game, RecordingListener listener, GameView view) {
    }

    private static final class RecordingListener implements GameView.Listener {
        private int quitRequests;

        @Override
        public void quitToTitle(GameSession session) {
            quitRequests++;
        }

        @Override
        public void runFinished(GameSession session) {
        }
    }

    private static final class QuietAudioPlayer extends AudioPlayer {
        @Override
        public void playMusic(Tune tune) {
        }
    }
}
