package edu.towson.cosc442.halls7800.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.towson.cosc442.halls7800.effect.EffectType;
import edu.towson.cosc442.halls7800.entity.Monster;
import edu.towson.cosc442.halls7800.entity.MonsterType;
import edu.towson.cosc442.halls7800.gen.FixedFloorSource;
import edu.towson.cosc442.halls7800.item.Wand;
import edu.towson.cosc442.halls7800.util.RandomStream;
import edu.towson.cosc442.halls7800.util.ScriptedRng;
import edu.towson.cosc442.halls7800.world.Position;
import edu.towson.cosc442.halls7800.world.Terrain;
import org.junit.jupiter.api.Test;

class WandZapperTest {

    @Test
    void fireboltDamagesTargetIgnitesGrassAndConsumesCharge() {
        GameSession game = game("#########",
                "#@......#",
                "#.......#",
                "#########");
        Position grass = new Position(4, 1);
        game.floor().setTerrain(grass, Terrain.TALL_GRASS);
        Monster target = addTarget(game, grass);
        Wand wand = new Wand(Wand.Kind.FIREBOLT, 2);
        game.player().inventory().add(wand);
        game.setRng(RandomStream.COMBAT, new ScriptedRng(0, 0));
        int hp = target.hp();

        CommandResult result = WandZapper.zap(game, wand);

        assertTrue(result.performed());
        assertEquals(1, wand.charges());
        assertTrue(target.hp() < hp);
        assertTrue(game.contents().fireAt(grass) > 0);
    }

    @Test
    void throttlingBoltSlowsAndAlertsItsTarget() {
        GameSession game = game("#########",
                "#@......#",
                "#########");
        Monster target = addTarget(game, new Position(4, 1));
        Wand wand = new Wand(Wand.Kind.THROTTLING, 1);

        WandZapper.zap(game, wand);

        assertTrue(target.effects().has(EffectType.SLOWED));
        assertEquals(Monster.State.HUNTING, target.state());
        assertEquals(game.player().position(), target.lastKnownPlayerPosition());
        assertEquals(0, wand.charges());
    }

    @Test
    void interruptsBoltStunsTargetOnHit() {
        GameSession game = game("#########",
                "#@......#",
                "#########");
        Monster target = addTarget(game, new Position(4, 1));
        Wand wand = new Wand(Wand.Kind.INTERRUPTS, 1);
        game.setRng(RandomStream.COMBAT, new ScriptedRng(0, 0));

        WandZapper.zap(game, wand);

        assertTrue(target.effects().has(EffectType.STUNNED));
        assertEquals(0, wand.charges());
    }

    @Test
    void noVisibleTargetDoesNotConsumeChargeOrTurn() {
        GameSession game = game("#########",
                "#@..#...#",
                "#...#...#",
                "#########");
        addTarget(game, new Position(6, 1));
        Wand wand = new Wand(Wand.Kind.FIREBOLT, 1);

        CommandResult result = WandZapper.zap(game, wand);

        assertFalse(result.performed());
        assertEquals(1, wand.charges());
        assertEquals(0, game.turn());
    }

    @Test
    void emptyWandUsesAnActionButDoesNotSpendAnotherCharge() {
        GameSession game = game("#########",
                "#@......#",
                "#########");
        addTarget(game, new Position(4, 1));
        Wand wand = new Wand(Wand.Kind.THROTTLING, 1);
        wand.useCharge();

        CommandResult result = WandZapper.zap(game, wand);

        assertTrue(result.performed());
        assertEquals(0, wand.charges());
    }

    private static Monster addTarget(GameSession game, Position position) {
        Monster target = new Monster(MonsterType.GIANT_RAT, position, true);
        game.addMonster(target);
        return target;
    }

    private static GameSession game(String... layout) {
        return new GameSession(52L, new FixedFloorSource().add("Wand Range", layout), "Tester");
    }
}
