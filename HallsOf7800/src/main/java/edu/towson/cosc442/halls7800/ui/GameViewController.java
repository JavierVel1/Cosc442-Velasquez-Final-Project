package edu.towson.cosc442.halls7800.ui;

import edu.towson.cosc442.halls7800.engine.Command;
import edu.towson.cosc442.halls7800.engine.DropCommand;
import edu.towson.cosc442.halls7800.engine.GamePhase;
import edu.towson.cosc442.halls7800.engine.GameSession;
import edu.towson.cosc442.halls7800.engine.ThrowCommand;
import edu.towson.cosc442.halls7800.engine.UseItemCommand;
import edu.towson.cosc442.halls7800.item.Inventory;
import edu.towson.cosc442.halls7800.progression.Perk;
import edu.towson.cosc442.halls7800.world.Direction;
import edu.towson.cosc442.halls7800.world.Position;
import java.util.List;
import java.util.function.Consumer;
import javafx.scene.input.KeyCode;

final class GameViewController {

    private enum ItemAction {
        NONE(""), USE("Use which item?"), DROP("Drop which item?"), THROW("Throw which item?");

        private final String prompt;

        ItemAction(String prompt) {
            this.prompt = prompt;
        }
    }

    private final GameSession session;
    private final Consumer<GameSession> quitToTitle;
    private final Consumer<GameSession> runFinished;
    private final Runnable toggleMusic;
    private final Runnable toggleSound;
    private final Runnable refresh;
    private ItemAction pending = ItemAction.NONE;
    private boolean showHelp;
    private boolean showSymbols;
    private boolean showJournal;
    private Position lookCursor;
    private boolean shopSelling;

    GameViewController(GameSession session, Consumer<GameSession> quitToTitle,
            Consumer<GameSession> runFinished, Runnable toggleMusic, Runnable toggleSound,
            Runnable refresh) {
        this.session = session;
        this.quitToTitle = quitToTitle;
        this.runFinished = runFinished;
        this.toggleMusic = toggleMusic;
        this.toggleSound = toggleSound;
        this.refresh = refresh;
    }

    void keyPressed(KeyCode code) {
        if (handleFinishedRunKey(code)) {
            return;
        }
        if (handleShopKey(code)) {
            return;
        }
        if (handlePerkChoiceKey(code)) {
            return;
        }
        if (handleLookKey(code)) {
            return;
        }
        if (handlePendingItemKey(code)) {
            return;
        }
        if (handleEscape(code)) {
            return;
        }
        handlePrimaryKey(code);
    }

    void keyTyped(String character) {
        if (session.isShopOpen() || session.phase() != GamePhase.PLAYING) {
            return;
        }
        if ("?".equals(character)) {
            showHelp = !showHelp;
            refresh.run();
            return;
        }
        if (pending == ItemAction.NONE) {
            submit(InputMapper.fromTyped(character));
        }
    }

    Position lookCursor() {
        return lookCursor;
    }

    boolean showHelp() {
        return showHelp;
    }

    boolean showSymbols() {
        return showSymbols;
    }

    boolean showJournal() {
        return showJournal;
    }

    boolean shopSelling() {
        return shopSelling;
    }

    String pendingPrompt() {
        return pending.prompt;
    }

    private boolean handleFinishedRunKey(KeyCode code) {
        if (session.phase() == GamePhase.PLAYING) {
            return false;
        }
        if (code == KeyCode.ENTER || code == KeyCode.ESCAPE) {
            runFinished.accept(session);
        }
        return true;
    }

    private boolean handleShopKey(KeyCode code) {
        if (!session.isShopOpen()) {
            return false;
        }
        onShopKey(code);
        return true;
    }

    private boolean handlePerkChoiceKey(KeyCode code) {
        List<Perk> offered = session.player().perkChoices();
        if (offered.isEmpty()) {
            return false;
        }
        int choice = switch (code) {
            case DIGIT1, NUMPAD1 -> 0;
            case DIGIT2, NUMPAD2 -> 1;
            case DIGIT3, NUMPAD3 -> 2;
            default -> -1;
        };
        if (choice >= 0 && choice < offered.size()) {
            session.choosePerk(offered.get(choice));
        }
        refresh.run();
        return true;
    }

    private boolean handleLookKey(KeyCode code) {
        if (lookCursor == null) {
            return false;
        }
        Direction direction = InputMapper.directionFor(code);
        if (direction != null) {
            Position next = lookCursor.step(direction);
            if (session.currentFloor().isInBounds(next)) {
                lookCursor = next;
            }
        } else if (code == KeyCode.ESCAPE || code == KeyCode.L) {
            lookCursor = null;
        }
        refresh.run();
        return true;
    }

    private boolean handlePendingItemKey(KeyCode code) {
        if (pending == ItemAction.NONE) {
            return false;
        }
        if (code.isLetterKey()) {
            int slot = Inventory.indexFor(code.getChar().charAt(0));
            ItemAction action = pending;
            pending = ItemAction.NONE;
            submit(switch (action) {
                case USE -> new UseItemCommand(slot);
                case DROP -> new DropCommand(slot);
                case THROW -> new ThrowCommand(slot);
                default -> null;
            });
        } else if (code == KeyCode.ESCAPE) {
            pending = ItemAction.NONE;
        }
        refresh.run();
        return true;
    }

    private boolean handleEscape(KeyCode code) {
        if (code != KeyCode.ESCAPE) {
            return false;
        }
        if (showHelp || showJournal) {
            showHelp = false;
            showJournal = false;
            refresh.run();
        } else {
            quitToTitle.accept(session);
        }
        return true;
    }

    private void handlePrimaryKey(KeyCode code) {
        switch (code) {
            case U -> pending = ItemAction.USE;
            case R -> pending = ItemAction.DROP;
            case T -> pending = ItemAction.THROW;
            case F1 -> showHelp = !showHelp;
            case TAB -> showSymbols = showHelp ? !showSymbols : showSymbols;
            case J -> showJournal = !showJournal;
            case M -> toggleMusic.run();
            case N -> toggleSound.run();
            case L -> lookCursor = session.player().position();
            default -> {
                submit(InputMapper.fromKey(code));
                return;
            }
        }
        refresh.run();
    }

    private void onShopKey(KeyCode code) {
        if (code == KeyCode.ESCAPE) {
            session.closeShop();
            shopSelling = false;
        } else if (code == KeyCode.TAB) {
            shopSelling = !shopSelling;
        } else if (code.isLetterKey()) {
            int index = Inventory.indexFor(code.getChar().charAt(0));
            if (shopSelling) {
                session.sell(index);
            } else {
                session.buy(index);
            }
        }
        refresh.run();
    }

    private void submit(Command command) {
        if (command != null) {
            session.submit(command);
            refresh.run();
        }
    }
}
