package edu.towson.cosc442.halls7800.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.towson.cosc442.halls7800.effect.EffectType;
import edu.towson.cosc442.halls7800.engine.GameSession;
import edu.towson.cosc442.halls7800.gen.FixedFloorSource;
import edu.towson.cosc442.halls7800.world.Position;
import java.util.List;
import org.junit.jupiter.api.Test;

class BossAiTest {

    @Test
    void hydraCrossingBothThresholdsSummonsTwoGroupsAndAdvancesEachPhaseOnce() {
        GameSession game = game();
        Monster hydra = addBoss(game, MonsterType.SPAGHETTI_HYDRA);
        hydra.takeDamage(hydra.maxHp() - 13);

        BossAi.checkPhases(hydra, game);
        BossAi.checkPhases(hydra, game);

        assertEquals(2, hydra.bossPhase());
        assertEquals(4, game.monsters().size() - 1);
        assertTrue(game.monsters().stream().filter(monster -> monster != hydra)
                .allMatch(monster -> monster.type() == MonsterType.NULL_POINTER_IMP
                        && monster.state() == Monster.State.HUNTING));
    }

    @Test
    void colossusGainsHasteAtHalfHealthOnlyOnce() {
        GameSession game = game();
        Monster boss = addBoss(game, MonsterType.DEADLOCK_COLOSSUS);
        boss.takeDamage(boss.maxHp() / 2);

        BossAi.checkPhases(boss, game);
        BossAi.checkPhases(boss, game);

        assertEquals(1, boss.bossPhase());
        assertTrue(boss.effects().has(EffectType.HASTED));
    }

    @Test
    void wyrmGainsShieldAtHalfHealth() {
        GameSession game = game();
        Monster boss = addBoss(game, MonsterType.ZERO_DAY_WYRM);
        boss.takeDamage(boss.maxHp() / 2);

        BossAi.checkPhases(boss, game);

        assertEquals(1, boss.bossPhase());
        assertTrue(boss.effects().has(EffectType.SHIELDED));
    }

    @Test
    void registrarSummonsAtPhasesOneAndTwoTeleportsThenHastesAtPhaseThree() {
        GameSession game = game();
        Monster boss = addBoss(game, MonsterType.HOLLOW_REGISTRAR);
        Position firstPosition = boss.position();

        boss.takeDamage(boss.maxHp() - 134);
        BossAi.checkPhases(boss, game);
        assertEquals(1, boss.bossPhase());
        assertEquals(2, game.monsters().size() - 1);

        boss.takeDamage(44);
        BossAi.checkPhases(boss, game);
        assertEquals(2, boss.bossPhase());
        assertNotEquals(firstPosition, boss.position());
        assertEquals(4, game.monsters().size() - 1);

        boss.takeDamage(45);
        BossAi.checkPhases(boss, game);

        assertEquals(3, boss.bossPhase());
        assertTrue(boss.effects().has(EffectType.HASTED));
    }

    @Test
    void registrarAtOneHpProcessesAllRemainingPhasesOnlyOnce() {
        GameSession game = game();
        Monster boss = addBoss(game, MonsterType.HOLLOW_REGISTRAR);
        boss.takeDamage(boss.maxHp() - 1);

        BossAi.checkPhases(boss, game);
        BossAi.checkPhases(boss, game);

        assertEquals(1, boss.hp());
        assertEquals(3, boss.bossPhase());
        assertEquals(4, game.monsters().size() - 1);
        assertTrue(boss.effects().has(EffectType.HASTED));
    }

    private static Monster addBoss(GameSession game, MonsterType type) {
        Monster boss = new Monster(type, new Position(7, 3), false);
        game.addMonster(boss);
        return boss;
    }

    private static GameSession game() {
        return new GameSession(41L, new FixedFloorSource().add("Boss Arena",
                "#############",
                "#@..........#",
                "#...........#",
                "#...........#",
                "#...........#",
                "#...........#",
                "#############"), "Tester");
    }
}
