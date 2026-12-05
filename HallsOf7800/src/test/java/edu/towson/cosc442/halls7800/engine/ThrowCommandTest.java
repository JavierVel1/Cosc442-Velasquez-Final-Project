package edu.towson.cosc442.halls7800.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.towson.cosc442.halls7800.entity.Monster;
import edu.towson.cosc442.halls7800.entity.MonsterType;
import edu.towson.cosc442.halls7800.gen.FixedFloorSource;
import edu.towson.cosc442.halls7800.item.Weapon;
import edu.towson.cosc442.halls7800.item.Weapon.Kind;
import edu.towson.cosc442.halls7800.item.ThrownWeapon;
import edu.towson.cosc442.halls7800.util.RandomStream;
import edu.towson.cosc442.halls7800.util.ScriptedRng;
import edu.towson.cosc442.halls7800.world.Position;
import org.junit.jupiter.api.Test;

class ThrowCommandTest {

    @Test
    void successfulThrowConsumesOneMissileAndLeavesItAtTheTarget() {
        GameSession game = game("#########", "#@......#", "#########");
        Monster target = new Monster(MonsterType.GIANT_RAT, new Position(3, 1), true);
        game.addMonster(target);
        ThrownWeapon darts = new ThrownWeapon(ThrownWeapon.Kind.DART, 2);
        game.player().inventory().add(darts);
        int slot = game.player().inventory().indexOf(darts);
        game.setRng(RandomStream.COMBAT, new ScriptedRng(0));

        CommandResult result = new ThrowCommand(slot).execute(game);

        assertTrue(result.performed());
        assertEquals(1, darts.quantity());
        assertTrue(game.itemsAt(target.position()).stream()
                .anyMatch(item -> item instanceof ThrownWeapon thrown
                        && thrown.kind() == ThrownWeapon.Kind.DART));
    }

    @Test
    void blockedTargetIsOutOfRangeForThrowingAndDoesNotConsumeMissile() {
        GameSession game = game("#########", "#@..#...#", "#...#...#", "#########");
        Monster target = new Monster(MonsterType.GIANT_RAT, new Position(6, 1), false);
        game.addMonster(target);
        ThrownWeapon knife = new ThrownWeapon(ThrownWeapon.Kind.THROWING_KNIFE, 1);
        game.player().inventory().add(knife);
        int slot = game.player().inventory().indexOf(knife);

        CommandResult result = new ThrowCommand(slot).execute(game);

        assertFalse(result.performed());
        assertEquals(1, knife.quantity());
        assertTrue(game.itemsAt(game.player().position()).isEmpty());
    }

    @Test
    void nonMissileItemIsRejectedWithoutChangingInventory() {
        GameSession game = game("#########", "#@......#", "#########");
        Weapon weapon = new Weapon(Kind.DAGGER, 0, true);
        game.player().inventory().add(weapon);

        CommandResult result = new ThrowCommand(game.player().inventory().indexOf(weapon)).execute(game);

        assertFalse(result.performed());
        assertTrue(game.player().inventory().contains(weapon));
    }

    private static GameSession game(String... layout) {
        return new GameSession(51L, new FixedFloorSource().add("Throwing Range", layout), "Tester");
    }
}
