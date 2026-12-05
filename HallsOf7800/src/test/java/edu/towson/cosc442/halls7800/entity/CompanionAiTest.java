package edu.towson.cosc442.halls7800.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.towson.cosc442.halls7800.engine.GameSession;
import edu.towson.cosc442.halls7800.gen.FixedFloorSource;
import edu.towson.cosc442.halls7800.util.RandomStream;
import edu.towson.cosc442.halls7800.util.ScriptedRng;
import edu.towson.cosc442.halls7800.world.Position;
import org.junit.jupiter.api.Test;

class CompanionAiTest {

    @Test
    void docChasesNearestVisibleAwakeMonster() {
        GameSession game = game();
        game.recruitCompanion();
        Companion doc = game.companion();
        doc.setPosition(new Position(3, 2));
        Monster monster = addMonster(game, MonsterType.GIANT_RAT, new Position(6, 2), false);
        int distance = doc.position().distanceTo(monster.position());

        CompanionAi.takeTurn(doc, game);

        assertTrue(doc.position().distanceTo(monster.position()) < distance);
    }

    @Test
    void docAttacksAdjacentEnemyBeforeFollowingOrChasing() {
        GameSession game = game();
        game.recruitCompanion();
        Companion doc = game.companion();
        doc.setPosition(new Position(3, 2));
        Monster monster = addMonster(game, MonsterType.MUTANT, new Position(4, 2), false);
        game.setRng(RandomStream.COMBAT, new ScriptedRng(0, 99, 0, 0));
        int hp = monster.hp();

        CompanionAi.takeTurn(doc, game);

        assertTrue(monster.hp() < hp);
        assertEquals(new Position(3, 2), doc.position());
    }

    @Test
    void lowHealthDocStaysNearPlayerInsteadOfChasingMonster() {
        GameSession game = game();
        game.recruitCompanion();
        Companion doc = game.companion();
        doc.setPosition(new Position(6, 2));
        Monster monster = addMonster(game, MonsterType.GIANT_RAT, new Position(8, 2), false);
        doc.takeDamage(doc.maxHp() - 4);
        int monsterHp = monster.hp();
        int distanceToPlayer = doc.position().distanceTo(game.player().position());

        CompanionAi.takeTurn(doc, game);

        assertTrue(doc.position().distanceTo(game.player().position()) < distanceToPlayer);
        assertEquals(monsterHp, monster.hp());
    }

    @Test
    void lethalOngoingEffectSendsDocBackToRestInAtrium() {
        GameSession game = game();
        game.recruitCompanion();
        Companion doc = game.companion();
        doc.applyEffect(edu.towson.cosc442.halls7800.effect.EffectType.POISONED, 2, doc.hp());

        CompanionAi.takeTurn(doc, game);

        assertEquals(null, game.companion());
        assertTrue(game.isCompanionResting());
    }

    private static Monster addMonster(GameSession game, MonsterType type, Position position, boolean asleep) {
        Monster monster = new Monster(type, position, asleep);
        game.addMonster(monster);
        return monster;
    }

    private static GameSession game() {
        return new GameSession(42L, new FixedFloorSource().add("Companion Room",
                "#############",
                "#@..........#",
                "#...........#",
                "#...........#",
                "#############"), "Tester");
    }
}
