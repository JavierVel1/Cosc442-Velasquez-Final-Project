package edu.towson.cosc442.halls7800.gen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.towson.cosc442.halls7800.engine.FloorContents;
import edu.towson.cosc442.halls7800.item.Gold;
import edu.towson.cosc442.halls7800.item.Item;
import edu.towson.cosc442.halls7800.item.KeyItem;
import edu.towson.cosc442.halls7800.item.QuestItem;
import edu.towson.cosc442.halls7800.util.SplitMixRng;
import edu.towson.cosc442.halls7800.world.Floor;
import edu.towson.cosc442.halls7800.world.Room;
import edu.towson.cosc442.halls7800.world.Terrain;
import java.util.List;
import org.junit.jupiter.api.Test;

class LootPlacerTest {

    @Test
    void requirementsPagesAppearOnlyOnTheFirstThreeFloorsAndLootIsWalkable() {
        LootPlacer placer = new LootPlacer();
        for (int depth = 1; depth <= 9; depth++) {
            Floor floor = new DungeonGenerator().generate(depth, 9000L + depth, true);
            FloorContents contents = new FloorContents();

            placer.place(floor, contents, new SplitMixRng(3100L + depth));

            int pageQuantity = contents.piles().values().stream()
                    .flatMap(List::stream)
                    .filter(item -> item instanceof QuestItem quest
                            && quest.kind() == QuestItem.Kind.REQUIREMENTS_PAGE)
                    .mapToInt(Item::quantity)
                    .sum();
            assertEquals(depth <= LootPlacer.REQUIREMENTS_PAGE_FLOORS ? 1 : 0, pageQuantity,
                    "depth " + depth);
            assertTrue(contents.piles().keySet().stream().allMatch(floor::isPassable));
        }
    }

    @Test
    void vaultAndHiddenRoomsReceiveLootAndVaultsHaveKeys() {
        Floor floor = lootFixture();
        Room vault = floor.roomWithRole(Room.Role.VAULT);
        Room hidden = floor.roomWithRole(Room.Role.HIDDEN);
        Room ordinary = floor.roomWithRole(Room.Role.ORDINARY);
        FloorContents contents = new FloorContents();

        new LootPlacer().place(floor, contents, new SplitMixRng(827L));

        assertTrue(roomItems(contents, vault).stream().anyMatch(Gold.class::isInstance));
        assertTrue(roomItems(contents, vault).stream()
                .filter(item -> !(item instanceof Gold))
                .mapToInt(Item::quantity)
                .sum() >= LootPlacer.VAULT_ITEMS);
        assertTrue(roomItems(contents, hidden).stream().anyMatch(Gold.class::isInstance));
        assertTrue(roomItems(contents, hidden).stream()
                .anyMatch(item -> !(item instanceof Gold)));
        assertTrue(contents.piles().entrySet().stream().anyMatch(entry ->
                ordinary.contains(entry.getKey())
                        && entry.getValue().stream().anyMatch(item -> item instanceof KeyItem key
                                && key.opens(floor.depth()))));
        assertTrue(contents.piles().keySet().stream().allMatch(floor::isPassable));
    }

    @Test
    void doesNotPlaceOrdinaryLootWhenThereAreNoEligibleRooms() {
        Floor floor = new Floor(12, 12, 2, "empty floor");
        FloorContents contents = new FloorContents();

        new LootPlacer().place(floor, contents, new SplitMixRng(21L));

        assertTrue(contents.piles().isEmpty());
    }

    private static Floor lootFixture() {
        Floor floor = new Floor(24, 12, 2, "loot fixture");
        addRoom(floor, 0, 2, 2, 4, 4, Room.Role.VAULT);
        addRoom(floor, 1, 9, 2, 4, 4, Room.Role.HIDDEN);
        addRoom(floor, 2, 16, 2, 4, 4, Room.Role.ORDINARY);
        return floor;
    }

    private static void addRoom(Floor floor, int id, int x, int y, int width, int height, Room.Role role) {
        Room room = new Room(id, x, y, width, height);
        room.setRole(role);
        floor.fillRect(x, y, x + width - 1, y + height - 1, Terrain.FLOOR);
        floor.addRoom(room);
    }

    private static List<Item> roomItems(FloorContents contents, Room room) {
        return contents.piles().entrySet().stream()
                .filter(entry -> room.contains(entry.getKey()))
                .flatMap(entry -> entry.getValue().stream())
                .toList();
    }
}
