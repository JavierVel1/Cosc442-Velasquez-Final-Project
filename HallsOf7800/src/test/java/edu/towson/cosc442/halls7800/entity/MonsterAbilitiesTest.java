package edu.towson.cosc442.halls7800.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.towson.cosc442.halls7800.combat.AttackProfile;
import edu.towson.cosc442.halls7800.combat.Combat;
import edu.towson.cosc442.halls7800.engine.GameSession;
import edu.towson.cosc442.halls7800.gen.FixedFloorSource;
import edu.towson.cosc442.halls7800.util.RandomStream;
import edu.towson.cosc442.halls7800.util.ScriptedRng;
import edu.towson.cosc442.halls7800.world.Position;
import org.junit.jupiter.api.Test;

class MonsterAbilitiesTest {

    @Test
    void damagingSplittingMonsterCreatesAnAwakeCopyWithSharedRemainingHealth() {
        GameSession game = game();
        Monster ooze = addOoze(game, 0);
        game.setRng(RandomStream.COMBAT, new ScriptedRng(0, 99, 0, 0));

        Combat.attackWith(game, game.player(), ooze, fixedDamage(4), false);

        assertEquals(2, game.monsters().size());
        assertEquals(14, game.monsters().stream().mapToInt(Monster::hp).sum());
        assertEquals(1, ooze.generation());
        Monster child = game.monsters().stream().filter(monster -> monster != ooze).findFirst().orElseThrow();
        assertEquals(1, child.generation());
        assertEquals(Monster.State.HUNTING, child.state());
        assertEquals(game.player().position(), child.lastKnownPlayerPosition());
    }

    @Test
    void splittingStopsAtMaximumGeneration() {
        GameSession game = game();
        Monster ooze = addOoze(game, MonsterAbilities.MAX_SPLIT_GENERATIONS);
        game.setRng(RandomStream.COMBAT, new ScriptedRng(0, 99, 0, 0));

        Combat.attackWith(game, game.player(), ooze, fixedDamage(4), false);

        assertEquals(1, game.monsters().size());
        assertEquals(MonsterAbilities.MAX_SPLIT_GENERATIONS, ooze.generation());
    }

    @Test
    void thiefStealsAtMostItsDepthAdjustedLimitAndFlees() {
        GameSession game = game();
        game.player().addGold(20);
        Monster thief = new Monster(MonsterType.SESSION_HIJACKER, new Position(2, 1), false);
        game.addMonster(thief);
        game.setRng(RandomStream.COMBAT, new ScriptedRng(0, 99, 0, 0));

        Combat.attack(game, thief, game.player(), false);

        assertEquals(5, game.player().gold());
        assertEquals(15, thief.stolenGold());
        assertEquals(Monster.State.FLEEING, thief.state());
        assertTrue(thief.fearTurns() > 0);
    }

    private static Monster addOoze(GameSession game, int generation) {
        Monster ooze = new Monster(MonsterType.MEMORY_LEAK_OOZE, new Position(4, 2), false);
        ooze.setGeneration(generation);
        game.addMonster(ooze);
        return ooze;
    }

    private static AttackProfile fixedDamage(int damage) {
        return AttackProfile.basic(100, damage, damage, 0, "hit");
    }

    private static GameSession game() {
        return new GameSession(43L, new FixedFloorSource().add("Ability Room",
                "#########",
                "#@......#",
                "#.......#",
                "#.......#",
                "#########"), "Tester");
    }
}
