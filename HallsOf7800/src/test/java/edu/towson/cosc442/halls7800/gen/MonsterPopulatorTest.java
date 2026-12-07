package edu.towson.cosc442.halls7800.gen;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.towson.cosc442.halls7800.entity.Monster;
import edu.towson.cosc442.halls7800.util.SplitMixRng;
import edu.towson.cosc442.halls7800.world.Floor;
import edu.towson.cosc442.halls7800.world.Position;
import edu.towson.cosc442.halls7800.world.Room;
import edu.towson.cosc442.halls7800.world.Terrain;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class MonsterPopulatorTest {

    @Test
    void monstersUseDistinctSafeTilesInSpawnableRooms() {
        MonsterPopulator populator = new MonsterPopulator();
        for (int depth : new int[] {1, 4, 7}) {
            for (long seed : new long[] {17L, 7800L, 445566L}) {
                Floor floor = new DungeonGenerator().generate(depth, seed, true);
                List<Monster> monsters = populator.populate(floor, new SplitMixRng(seed));
                Set<Position> positions = new HashSet<>();

                assertFalse(monsters.isEmpty(), "depth " + depth + ", seed " + seed);
                for (Monster monster : monsters) {
                    Position position = monster.position();
                    Room room = floor.roomAt(position);

                    assertTrue(positions.add(position), "duplicate monster position " + position);
                    assertTrue(floor.isPassable(position));
                    assertTrue(position.distanceTo(floor.entrance()) > MonsterPopulator.SAFE_RADIUS);
                    assertNotEquals(floor.exit(), position);
                    assertNotNull(room);
                    assertTrue(room.role() == Room.Role.ORDINARY || room.role() == Room.Role.EXIT);
                    assertTrue(monster.type().appearsAt(depth));
                }
            }
        }
    }

    @Test
    void returnsNoMonstersWhenThereAreNoEligibleTypesOrTiles() {
        Floor noEligibleTypes = new Floor(10, 10, 0, "empty table");
        Room room = new Room(0, 2, 2, 5, 5);
        noEligibleTypes.fillRect(2, 2, 6, 6, Terrain.FLOOR);
        noEligibleTypes.addRoom(room);

        Floor noEligibleTiles = new Floor(10, 10, 1, "empty floor");
        MonsterPopulator populator = new MonsterPopulator();

        assertTrue(populator.populate(noEligibleTypes, new SplitMixRng(1L)).isEmpty());
        assertTrue(populator.populate(noEligibleTiles, new SplitMixRng(1L)).isEmpty());
    }
}
