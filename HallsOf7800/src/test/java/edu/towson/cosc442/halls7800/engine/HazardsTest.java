package edu.towson.cosc442.halls7800.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.towson.cosc442.halls7800.effect.EffectType;
import edu.towson.cosc442.halls7800.gen.FixedFloorSource;
import edu.towson.cosc442.halls7800.util.RandomStream;
import edu.towson.cosc442.halls7800.util.ScriptedRng;
import edu.towson.cosc442.halls7800.world.Position;
import edu.towson.cosc442.halls7800.world.Terrain;
import org.junit.jupiter.api.Test;

class HazardsTest {

    @Test
    void onlyTallGrassCanBeIgnitedAndAnExistingFireIsNotRestarted() {
        GameSession game = game();
        Position grass = new Position(4, 1);
        Position floor = new Position(5, 1);
        game.floor().setTerrain(grass, Terrain.TALL_GRASS);

        assertTrue(Hazards.ignite(game, grass));
        assertFalse(Hazards.ignite(game, grass));
        assertFalse(Hazards.ignite(game, floor));
        assertEquals(Hazards.FIRE_DURATION, game.contents().fireAt(grass));
    }

    @Test
    void fireSpreadsToAdjacentGrassWhenTheSpreadRollSucceeds() {
        GameSession game = game();
        Position source = new Position(4, 2);
        Position adjacentGrass = new Position(5, 2);
        game.floor().setTerrain(source, Terrain.TALL_GRASS);
        game.floor().setTerrain(adjacentGrass, Terrain.TALL_GRASS);
        Hazards.ignite(game, source);
        game.setRng(RandomStream.EFFECTS, new ScriptedRng(0));

        Hazards.tick(game);

        assertEquals(Hazards.FIRE_DURATION - 1, game.contents().fireAt(source));
        assertEquals(Hazards.FIRE_DURATION, game.contents().fireAt(adjacentGrass));
    }

    @Test
    void fireExpiresAndLeavesBareFloor() {
        GameSession game = game();
        Position grass = new Position(5, 2);
        game.floor().setTerrain(grass, Terrain.TALL_GRASS);
        Hazards.ignite(game, grass);

        for (int i = 0; i < Hazards.FIRE_DURATION; i++) {
            Hazards.tick(game);
        }

        assertEquals(0, game.contents().fireAt(grass));
        assertEquals(Terrain.FLOOR, game.floor().terrainAt(grass));
    }

    @Test
    void burningCreatureIgnitesGrassBeneathItAndFireReappliesBurning() {
        GameSession game = game();
        Position playerPosition = game.player().position();
        game.floor().setTerrain(playerPosition, Terrain.TALL_GRASS);
        game.player().applyEffect(EffectType.BURNING, 4, 2);

        Hazards.tick(game);

        assertEquals(Hazards.FIRE_DURATION - 1, game.contents().fireAt(playerPosition));
        assertTrue(game.player().effects().has(EffectType.BURNING));
    }

    @Test
    void wetCreatureEnteringFireDoesNotCatchFire() {
        GameSession game = game();
        Position fire = new Position(2, 1);
        game.contents().addFire(fire, 2);
        game.player().applyEffect(EffectType.WET, 3, 0);

        Hazards.enter(game, game.player(), fire);

        assertFalse(game.player().effects().has(EffectType.BURNING));
    }

    private static GameSession game() {
        return new GameSession(19L, new FixedFloorSource().add("Test Room",
                "#########", "#@......#", "#.......#", "#.......#", "#########"), "Tester");
    }
}
