package edu.towson.cosc442.halls7800.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.towson.cosc442.halls7800.effect.EffectType;
import edu.towson.cosc442.halls7800.gen.FixedFloorSource;
import edu.towson.cosc442.halls7800.item.Potion;
import edu.towson.cosc442.halls7800.item.Scroll;
import edu.towson.cosc442.halls7800.world.Position;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class UseItemCommandTest {

    private GameSession game;

    @BeforeEach
    void setUp() {
        game = new GameSession(7L, new FixedFloorSource().add("Room", "#####", "#@..#", "#####"), "Tester");
    }

    @Test
    void drinkingAnUnknownPotionIdentifiesIt() {
        Potion potion = new Potion(Potion.Kind.HASTE, 1);
        game.player().inventory().add(potion);
        int slot = game.player().inventory().indexOf(potion);
        assertFalse(game.identification().isKnown(Potion.Kind.HASTE));

        CommandResult result = game.submit(new UseItemCommand(slot));

        assertTrue(result.performed());
        assertTrue(game.identification().isKnown(Potion.Kind.HASTE));
    }

    @Test
    void healingPotionRestoresHealthCuresPoisonAndConsumesOneDose() {
        game.player().inventory().add(new Potion(Potion.Kind.HEALING, 2));
        Potion potion = game.player().inventory().ofType(Potion.class).stream()
                .filter(p -> p.kind() == Potion.Kind.HEALING).findFirst().orElseThrow();
        game.player().takeDamage(12);
        game.player().applyEffect(EffectType.POISONED, 5, 2);
        int slot = game.player().inventory().indexOf(potion);

        CommandResult result = game.submit(new UseItemCommand(slot));

        assertTrue(result.performed());
        assertEquals(game.player().maxHp(), game.player().hp());
        assertFalse(game.player().effects().has(EffectType.POISONED));
        assertEquals(2, potion.quantity());
        assertEquals(1, game.stats().potionsDrunk());
    }

    @Test
    void readingWhileBlindIsRejectedWithoutConsumingTheScroll() {
        Scroll scroll = new Scroll(Scroll.Kind.DOCUMENTATION, 1);
        game.player().inventory().add(scroll);
        game.player().applyEffect(EffectType.BLINDED, 3, 0);
        int slot = game.player().inventory().indexOf(scroll);
        int startingTurn = game.turn();

        CommandResult result = game.submit(new UseItemCommand(slot));

        assertFalse(result.performed());
        assertEquals(1, scroll.quantity());
        assertEquals(startingTurn, game.turn());
        assertEquals(0, game.stats().scrollsRead());
    }

    @Test
    void documentationScrollExploresTheWholeFloor() {
        String wall = "#".repeat(25);
        String corridor = "#@" + ".".repeat(22) + "#";
        game = new GameSession(7L, new FixedFloorSource().add("Room", wall, corridor, wall), "Tester");
        Scroll scroll = new Scroll(Scroll.Kind.DOCUMENTATION, 1);
        game.player().inventory().add(scroll);
        int slot = game.player().inventory().indexOf(scroll);
        Position farCorner = new Position(23, 1);
        assertFalse(game.floor().isExplored(farCorner));

        CommandResult result = game.submit(new UseItemCommand(slot));

        assertTrue(result.performed());
        assertTrue(game.floor().isExplored(farCorner));
        assertTrue(game.identification().isKnown(Scroll.Kind.DOCUMENTATION));
    }

    @Test
    void usingAnEmptySlotIsRejectedWithoutConsumingATurn() {
        CommandResult result = game.submit(new UseItemCommand(25));

        assertFalse(result.performed());
        assertEquals(0, game.turn());
    }
}
