package edu.towson.cosc442.halls7800.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.towson.cosc442.halls7800.gen.FixedFloorSource;
import edu.towson.cosc442.halls7800.progression.Perk;
import edu.towson.cosc442.halls7800.util.ScriptedRng;
import org.junit.jupiter.api.Test;

class CommandCodecTest {

    @Test
    void decodesEveryTimedCommandToken() {
        assertEquals("M:NORTH", CommandCodec.decode(" M:NORTH ").encode());
        assertEquals("W", CommandCodec.decode("W").encode());
        assertEquals("F", CommandCodec.decode("F").encode());
        assertEquals("G", CommandCodec.decode("G").encode());
        assertEquals("S:D", CommandCodec.decode("S:D").encode());
        assertEquals("S:U", CommandCodec.decode("S:U").encode());
        assertEquals("X:*", CommandCodec.decode("X:*").encode());
        assertEquals("X:WEST", CommandCodec.decode("X:WEST").encode());
        assertEquals("R:2", CommandCodec.decode("R:2").encode());
        assertEquals("U:3", CommandCodec.decode("U:3").encode());
        assertEquals("T:1", CommandCodec.decode("T:1").encode());
    }

    @Test
    void menuTokensDoNotDecodeAsCommands() {
        assertNull(CommandCodec.decode("BUY:1"));
        assertNull(CommandCodec.decode("SELL:2"));
        assertNull(CommandCodec.decode("PERK:TOUGHNESS"));
        assertNull(CommandCodec.decode("SHOP:CLOSE"));
    }

    @Test
    void malformedCommandTokensAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> CommandCodec.decode("M:UP"));
        assertThrows(IllegalArgumentException.class, () -> CommandCodec.decode("M"));
        assertThrows(IllegalArgumentException.class, () -> CommandCodec.decode("X"));
        assertThrows(IllegalArgumentException.class, () -> CommandCodec.decode("U:abc"));
        assertThrows(IllegalArgumentException.class, () -> CommandCodec.decode("unknown"));
        assertThrows(IllegalArgumentException.class, () -> CommandCodec.decode(null));
    }

    @Test
    void malformedMenuTokensAreRejectedWithoutLeakingParsingExceptions() {
        GameSession game = new GameSession(1L,
                new FixedFloorSource().add("Room", "#####", "#@..#", "#####"), "Tester");

        assertThrows(IllegalArgumentException.class, () -> CommandCodec.apply(game, "BUY"));
        assertThrows(IllegalArgumentException.class, () -> CommandCodec.apply(game, "SELL"));
        assertThrows(IllegalArgumentException.class, () -> CommandCodec.apply(game, "PERK"));
        assertThrows(IllegalArgumentException.class, () -> CommandCodec.apply(game, null));
    }

    @Test
    void applyingCommandTokenExecutesAndRecordsTheAction() {
        GameSession game = new GameSession(1L,
                new FixedFloorSource().add("Room", "#####", "#@..#", "#####"), "Tester");

        CommandCodec.apply(game, "M:EAST");

        assertEquals(2, game.player().position().x());
        assertEquals(1, game.turn());
        assertEquals("M:EAST", game.recording().get(0));
    }

    @Test
    void applyingMenuTokensChangesTheCorrespondingSessionState() {
        GameSession game = new GameSession(1L,
                new FixedFloorSource().add("Room", "#####", "#@..#", "#####"), "Tester");
        game.openShop();

        CommandCodec.apply(game, "SHOP:CLOSE");

        assertFalse(game.isShopOpen());
    }

    @Test
    void applyingPerkTokenUsesTheRecordedPerkName() {
        GameSession game = new GameSession(1L,
                new FixedFloorSource().add("Room", "#####", "#@..#", "#####"), "Tester");
        game.player().gainExperience(20, new ScriptedRng(0, 0, 0, 0, 0, 0, 0));
        Perk perk = game.player().perkChoices().get(0);

        CommandCodec.apply(game, "PERK:" + perk.name());

        assertTrue(game.player().hasPerk(perk));
    }
}
