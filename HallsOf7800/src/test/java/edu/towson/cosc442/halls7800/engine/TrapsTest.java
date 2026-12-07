package edu.towson.cosc442.halls7800.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.towson.cosc442.halls7800.effect.EffectType;
import edu.towson.cosc442.halls7800.entity.Monster;
import edu.towson.cosc442.halls7800.entity.MonsterType;
import edu.towson.cosc442.halls7800.gen.FixedFloorSource;
import edu.towson.cosc442.halls7800.gen.TrapPlacer;
import edu.towson.cosc442.halls7800.util.RandomStream;
import edu.towson.cosc442.halls7800.util.ScriptedRng;
import edu.towson.cosc442.halls7800.world.Position;
import edu.towson.cosc442.halls7800.world.Terrain;
import edu.towson.cosc442.halls7800.world.Trap;
import org.junit.jupiter.api.Test;

class TrapsTest {

    @Test
    void poisonNeedleRevealsTrapAndPoisonsPlayer() {
        GameSession game = game();
        Trap trap = new Trap(Trap.Type.POISON_NEEDLE, true);

        Traps.trigger(game, trap);

        assertFalse(trap.isHidden());
        assertTrue(game.player().effects().has(EffectType.POISONED));
        assertEquals(1, game.stats().trapsTriggered());
    }

    @Test
    void snareStunsPlayer() {
        GameSession game = game();

        Traps.trigger(game, new Trap(Trap.Type.SNARE, true));

        assertTrue(game.player().effects().has(EffectType.STUNNED));
    }

    @Test
    void spikeDamageUsesTrapDamageRange() {
        GameSession game = game();
        game.setRng(RandomStream.EFFECTS, new ScriptedRng(0));
        int hp = game.player().hp();

        Traps.trigger(game, new Trap(Trap.Type.SPIKE, true));

        assertEquals(hp - 2, game.player().hp());
    }

    @Test
    void alarmWakesMonstersAndPointsThemAtThePlayer() {
        GameSession game = game();
        Monster monster = new Monster(MonsterType.GIANT_RAT, new Position(5, 2), true);
        game.addMonster(monster);

        Traps.trigger(game, new Trap(Trap.Type.ALARM, true));

        assertEquals(Monster.State.HUNTING, monster.state());
        assertEquals(game.player().position(), monster.lastKnownPlayerPosition());
    }

    @Test
    void teleporterMovesPlayerMoreThanSixTiles() {
        GameSession game = new GameSession(1L,
                new FixedFloorSource().add("Large Room",
                        "#########################",
                        "#@......................#",
                        "#.......................#",
                        "#########################"), "Tester");
        game.setRng(RandomStream.EFFECTS, new ScriptedRng(0));
        Position start = game.player().position();

        Traps.trigger(game, new Trap(Trap.Type.TELEPORTER, true));

        assertNotEquals(start, game.player().position());
        assertTrue(start.distanceTo(game.player().position()) > 6);
    }

    @Test
    void trapdoorDamagesPlayerAndTakesThemToTheNextFloor() {
        FixedFloorSource floors = new FixedFloorSource()
                .add("Atrium", "#######", "#@....#", "#######")
                .add("First Floor", "#######", "#@....#", "#######")
                .add("Second Floor", "#######", "#@....#", "#######");
        GameSession game = new GameSession(1L, floors, "Tester");
        int hp = game.player().hp();

        Traps.trigger(game, new Trap(Trap.Type.TRAPDOOR, true));

        assertEquals(1, game.depth());
        assertEquals(hp - 3, game.player().hp());
        assertEquals(game.floor().entrance(), game.player().position());
    }

    @Test
    void trapdoorsAreExcludedFromGuardianFloorsAndTheFloorsBeforeThem() {
        for (int depth : new int[] {2, 3, 5, 6, 8, 9}) {
            assertEquals(0, TrapPlacer.tableFor(depth).weightOf(Trap.Type.TRAPDOOR),
                    "depth " + depth);
        }
    }

    @Test
    void trapdoorCannotTakePlayerPastLivingGuardian() {
        FixedFloorSource floors = new FixedFloorSource();
        for (int depth = 0; depth <= 5; depth++) {
            floors.add("Floor " + depth, "#######", "#@....#", "#######");
        }
        GameSession game = new GameSession(1L, floors, "Tester");
        game.changeFloor(3);
        game.addMonster(new Monster(MonsterType.SPAGHETTI_HYDRA, new Position(5, 1), false));
        int hp = game.player().hp();

        Traps.trigger(game, new Trap(Trap.Type.TRAPDOOR, true));

        assertEquals(3, game.depth());
        assertEquals(hp - 3, game.player().hp());
    }

    @Test
    void flameVentIgnitesNearbyGrassAndWetClothingPreventsBurning() {
        GameSession game = game();
        Position grass = new Position(2, 1);
        game.floor().setTerrain(grass, Terrain.TALL_GRASS);
        game.player().applyEffect(EffectType.WET, 3, 0);

        Traps.trigger(game, new Trap(Trap.Type.FLAME_VENT, true));

        assertEquals(Hazards.FIRE_DURATION, game.contents().fireAt(grass));
        assertFalse(game.player().effects().has(EffectType.BURNING));
    }

    @Test
    void searchRevealsAdjacentSecretDoorAndHiddenTrap() {
        GameSession game = new GameSession(1L,
                new FixedFloorSource().add("Room",
                        "#########",
                        "#.......#",
                        "#.......#",
                        "#..@S...#",
                        "#.......#",
                        "#.......#",
                        "#########"), "Tester");
        Position door = new Position(4, 3);
        Position trapPosition = new Position(4, 4);
        Trap trap = new Trap(Trap.Type.SNARE, true);
        game.floor().setTerrain(door, Terrain.SECRET_DOOR);
        game.contents().addTrap(trapPosition, trap);
        game.setRng(RandomStream.EFFECTS, new ScriptedRng(0, 0));

        int found = Traps.search(game);

        assertEquals(2, found);
        assertEquals(Terrain.DOOR_CLOSED, game.floor().terrainAt(door));
        assertFalse(trap.isHidden());
    }

    @Test
    void passiveSearchFindsHiddenTrapOnlyWhenItsRollSucceeds() {
        GameSession game = game();
        Position nearby = new Position(2, 1);
        Trap trap = new Trap(Trap.Type.SPIKE, true);
        game.contents().addTrap(nearby, trap);
        game.setRng(RandomStream.EFFECTS, new ScriptedRng(0));

        Traps.passiveSearch(game);

        assertFalse(trap.isHidden());
    }

    private static GameSession game() {
        return new GameSession(1L, new FixedFloorSource().add("Test Room",
                "#########", "#@......#", "#.......#", "#########"), "Tester");
    }
}
