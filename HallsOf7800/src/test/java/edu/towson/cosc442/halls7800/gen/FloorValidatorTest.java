package edu.towson.cosc442.halls7800.gen;

import static org.junit.jupiter.api.Assertions.assertEquals;

import edu.towson.cosc442.halls7800.world.Floor;
import edu.towson.cosc442.halls7800.world.Position;
import edu.towson.cosc442.halls7800.world.Room;
import edu.towson.cosc442.halls7800.world.Terrain;
import java.util.List;
import org.junit.jupiter.api.Test;

class FloorValidatorTest {

    @Test
    void reportsUnreachableExitBeforeUnreachableOrdinaryRoom() {
        Floor floor = new Floor(7, 7, 1, "Disconnected");
        Position entrance = new Position(1, 1);
        Position exit = new Position(5, 5);
        floor.fillRect(1, 1, 3, 2, Terrain.FLOOR);
        floor.setTerrain(entrance, Terrain.STAIRS_UP);
        floor.setEntrance(entrance);
        floor.setTerrain(exit, Terrain.STAIRS_DOWN);
        floor.setExit(exit);
        floor.addRoom(new Room(1, exit.x(), exit.y(), 1, 1));

        List<String> problems = new FloorValidator().validate(floor, true);

        assertEquals(List.of("exit is unreachable from entrance", "room 1 is unreachable"), problems);
    }

    @Test
    void invalidEntranceReturnsBeforeOtherValidationChecks() {
        Floor floor = new Floor(3, 3, 1, "Missing entrance");
        floor.fill(Terrain.FLOOR);

        List<String> problems = new FloorValidator().validate(floor, true);

        assertEquals(List.of("entrance is not an up staircase"), problems);
    }
}
