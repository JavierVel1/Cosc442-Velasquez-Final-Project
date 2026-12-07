package edu.towson.cosc442.halls7800.gen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.towson.cosc442.halls7800.engine.AsciiRenderer;
import edu.towson.cosc442.halls7800.engine.Difficulty;
import edu.towson.cosc442.halls7800.engine.FloorContents;
import edu.towson.cosc442.halls7800.entity.Monster;
import edu.towson.cosc442.halls7800.entity.Npc;
import edu.towson.cosc442.halls7800.item.Identification;
import edu.towson.cosc442.halls7800.item.Item;
import edu.towson.cosc442.halls7800.util.SplitMixRng;
import edu.towson.cosc442.halls7800.world.Floor;
import edu.towson.cosc442.halls7800.world.Trap;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class ProceduralFloorSourceTest {

    @Test
    void generatedFloorsAreRepeatableAndValidAcrossDepthsAndSeeds() {
        FloorValidator validator = new FloorValidator();
        for (long seed : new long[] {7800L, 12345L}) {
            ProceduralFloorSource source = new ProceduralFloorSource(seed);
            for (int depth = 1; depth < 10; depth++) {
                Floor floor = source.createFloor(depth);
                Floor repeated = new ProceduralFloorSource(seed).createFloor(depth);

                assertEquals(AsciiRenderer.render(floor, null, false),
                        AsciiRenderer.render(repeated, null, false),
                        "seed " + seed + ", depth " + depth);
                assertTrue(validator.validate(floor, true).isEmpty(), "seed " + seed + ", depth " + depth);
            }
        }
    }

    @Test
    void populatedContentsAreRepeatableAcrossAllDepths() {
        for (int depth = 0; depth <= 10; depth++) {
            ProceduralFloorSource firstSource = new ProceduralFloorSource(7800L);
            ProceduralFloorSource secondSource = new ProceduralFloorSource(7800L);
            FloorContents first = firstSource.populate(firstSource.createFloor(depth));
            FloorContents second = secondSource.populate(secondSource.createFloor(depth));

            assertEquals(contentsSignature(first), contentsSignature(second), "depth " + depth);
        }
    }

    @Test
    void difficultyScalesEveryPlacedMonstersMaximumHealth() {
        for (Difficulty difficulty : Difficulty.values()) {
            ProceduralFloorSource source = new ProceduralFloorSource(7800L, difficulty);
            FloorContents contents = source.populate(source.createFloor(3));

            assertFalse(contents.monsters().isEmpty(), difficulty.title());
            for (Monster monster : contents.monsters()) {
                int expectedMaxHp = Math.max(1,
                        monster.type().maxHp() * difficulty.monsterHpPercent() / 100);
                assertEquals(expectedMaxHp, monster.maxHp(), difficulty.title());
                assertEquals(expectedMaxHp, monster.hp(), difficulty.title());
            }
        }
    }

    @Test
    void rejectsDepthsOutsideTheDungeon() {
        ProceduralFloorSource source = new ProceduralFloorSource(1L);

        assertThrows(IllegalArgumentException.class, () -> source.createFloor(-1));
        assertThrows(IllegalArgumentException.class, () -> source.createFloor(11));
    }

    private static List<String> contentsSignature(FloorContents contents) {
        List<String> signature = new ArrayList<>();
        for (Monster monster : contents.monsters()) {
            signature.add("monster:" + monster.type().name() + ":" + monster.position()
                    + ":" + monster.state() + ":" + monster.hp() + "/" + monster.maxHp());
        }
        for (Npc npc : contents.npcs()) {
            signature.add("npc:" + npc.role() + ":" + npc.position() + ":" + npc.text());
        }
        Identification identification = new Identification(new SplitMixRng(1234L));
        contents.piles().forEach((position, pile) -> {
            for (Item item : pile) {
                signature.add("item:" + position + ":" + item.getClass().getSimpleName()
                        + ":" + item.name(identification) + ":" + item.value() + ":" + item.quantity());
            }
        });
        for (var entry : contents.traps().entrySet()) {
            Trap trap = entry.getValue();
            signature.add("trap:" + entry.getKey() + ":" + trap.type() + ":" + trap.isHidden());
        }
        return signature;
    }
}
