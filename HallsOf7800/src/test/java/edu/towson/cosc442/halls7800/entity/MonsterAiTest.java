package edu.towson.cosc442.halls7800.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.towson.cosc442.halls7800.effect.EffectType;
import edu.towson.cosc442.halls7800.engine.GameEvent;
import edu.towson.cosc442.halls7800.engine.GameSession;
import edu.towson.cosc442.halls7800.gen.FixedFloorSource;
import edu.towson.cosc442.halls7800.util.RandomStream;
import edu.towson.cosc442.halls7800.util.ScriptedRng;
import edu.towson.cosc442.halls7800.world.Position;
import edu.towson.cosc442.halls7800.world.Room;
import edu.towson.cosc442.halls7800.world.Terrain;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class MonsterAiTest {

    @Test
    void lineOfSightRequiresAnOpenPathAndPerceptionRange() {
        GameSession game = game("#############", "#@..#.......#", "#...........#", "#############");
        Monster behindWall = new Monster(MonsterType.GIANT_RAT, new Position(5, 1), false);
        Monster inView = new Monster(MonsterType.GIANT_RAT, new Position(3, 1), false);
        Monster tooFar = new Monster(MonsterType.GIANT_RAT, new Position(10, 2), false);

        assertFalse(MonsterAi.canSee(behindWall, game.player(), game.floor()));
        assertTrue(MonsterAi.canSee(inView, game.player(), game.floor()));
        assertFalse(MonsterAi.canSee(tooFar, game.player(), game.floor()));

        GameSession rangeGame = game("#############",
                "#@..........#",
                "#...........#",
                "#############");
        Monster atRange = new Monster(MonsterType.GIANT_RAT, new Position(1 + MonsterAi.PERCEPTION_RANGE, 1), false);
        Monster beyondRange = new Monster(MonsterType.GIANT_RAT,
                new Position(2 + MonsterAi.PERCEPTION_RANGE, 1), false);

        assertTrue(MonsterAi.canSee(atRange, rangeGame.player(), rangeGame.floor()));
        assertFalse(MonsterAi.canSee(beyondRange, rangeGame.player(), rangeGame.floor()));
    }

    @Test
    void nearbySleepingMonsterWakesAtItsCloseRangeThreshold() {
        GameSession game = game("#########", "#@......#", "#########");
        Monster monster = new Monster(MonsterType.GIANT_RAT, new Position(3, 1), true);
        game.addMonster(monster);
        game.setRng(RandomStream.AI, new ScriptedRng(MonsterAi.WAKE_PERCENT_CLOSE - 1));

        MonsterAi.takeTurn(monster, game);

        assertEquals(Monster.State.HUNTING, monster.state());
        assertEquals(game.player().position(), monster.lastKnownPlayerPosition());
    }

    @Test
    void sleepingMonsterDoesNotWakeWhenItsCloseRangeRollEqualsTheThreshold() {
        GameSession game = game("#########",
                "#@......#",
                "#########");
        Monster monster = new Monster(MonsterType.GIANT_RAT, new Position(3, 1), true);
        game.addMonster(monster);
        game.setRng(RandomStream.AI, new ScriptedRng(MonsterAi.WAKE_PERCENT_CLOSE));

        MonsterAi.takeTurn(monster, game);

        assertEquals(Monster.State.SLEEPING, monster.state());
        assertNull(monster.lastKnownPlayerPosition());
    }

    @Test
    void ambushMonsterWakesOnlyWhenThePlayerIsAdjacent() {
        GameSession game = game("#########",
                "#@......#",
                "#########");
        Monster monster = new Monster(MonsterType.ROOTKIT_LURKER, new Position(3, 1), false);
        game.addMonster(monster);

        MonsterAi.takeTurn(monster, game);

        assertEquals(Monster.State.SLEEPING, monster.state());
        monster.setPosition(new Position(2, 1));

        MonsterAi.takeTurn(monster, game);

        assertEquals(Monster.State.HUNTING, monster.state());
    }

    @Test
    void sleepingBossWakesAndPublishesItsAwakeningEvent() {
        GameSession game = game("#########",
                "#@......#",
                "#########");
        Monster boss = new Monster(MonsterType.SPAGHETTI_HYDRA, new Position(3, 1), true);
        List<GameEvent.Type> events = new ArrayList<>();
        game.events().subscribe(event -> events.add(event.type()));
        game.addMonster(boss);

        MonsterAi.takeTurn(boss, game);

        assertEquals(Monster.State.HUNTING, boss.state());
        assertTrue(events.contains(GameEvent.Type.BOSS_AWAKENED));
        assertTrue(game.messages().all().stream().anyMatch(entry -> entry.text().contains("you!")));
    }

    @Test
    void sleepingMonsterCanFailToWakeAndWanderingMonsterMovesTowardVisiblePlayer() {
        GameSession sleepingGame = game("#########", "#@......#", "#########");
        Monster sleeping = new Monster(MonsterType.GIANT_RAT, new Position(5, 1), true);
        sleepingGame.addMonster(sleeping);
        sleepingGame.setRng(RandomStream.AI, new ScriptedRng(99));

        MonsterAi.takeTurn(sleeping, sleepingGame);

        assertEquals(Monster.State.SLEEPING, sleeping.state());
        assertEquals(null, sleeping.lastKnownPlayerPosition());

        GameSession wanderingGame = game("#########", "#@......#", "#########");
        Monster wandering = new Monster(MonsterType.GIANT_RAT, new Position(6, 1), false);
        wanderingGame.addMonster(wandering);
        Position start = wandering.position();

        MonsterAi.takeTurn(wandering, wanderingGame);

        assertEquals(Monster.State.HUNTING, wandering.state());
        assertEquals(wanderingGame.player().position(), wandering.lastKnownPlayerPosition());
        assertTrue(wandering.position().distanceTo(wanderingGame.player().position())
                < start.distanceTo(wanderingGame.player().position()));
    }

    @Test
    void stationaryMonsterDoesNotMoveOrAttack() {
        GameSession game = game("#########", "#@......#", "#########");
        Monster dummy = new Monster(MonsterType.TRAINING_DUMMY, new Position(2, 1), false);
        game.addMonster(dummy);
        int playerHp = game.player().hp();

        MonsterAi.takeTurn(dummy, game);

        assertEquals(new Position(2, 1), dummy.position());
        assertEquals(playerHp, game.player().hp());
    }

    @Test
    void huntingMonsterAttacksAdjacentPlayer() {
        GameSession game = game("#########", "#@......#", "#########");
        Monster monster = new Monster(MonsterType.MUTANT, new Position(2, 1), false);
        monster.setState(Monster.State.HUNTING);
        game.addMonster(monster);
        game.setRng(RandomStream.COMBAT, new ScriptedRng(0, 99, 0, 0));
        int playerHp = game.player().hp();
        Position start = monster.position();

        int cost = MonsterAi.takeTurn(monster, game);

        assertEquals(monster.actionCost(), cost);
        assertTrue(game.player().hp() < playerHp);
        assertEquals(start, monster.position());
    }

    @Test
    void injuredFleeingMonsterMovesAwayAndARecoversWhenHealed() {
        GameSession game = game("#############", "#@..........#", "#############");
        Monster monster = new Monster(MonsterType.SYNTAX_ERROR_SPRITE, new Position(5, 1), false);
        monster.setState(Monster.State.HUNTING);
        game.addMonster(monster);
        monster.takeDamage(monster.maxHp() - 2);
        Position start = monster.position();

        MonsterAi.takeTurn(monster, game);

        assertEquals(Monster.State.FLEEING, monster.state());
        assertTrue(monster.position().distanceTo(game.player().position())
                > start.distanceTo(game.player().position()));

        Position fartherAway = monster.position();
        MonsterAi.takeTurn(monster, game);

        assertEquals(Monster.State.FLEEING, monster.state());
        assertEquals(1, monster.turnsFleeing());
        assertTrue(monster.position().distanceTo(game.player().position())
                > fartherAway.distanceTo(game.player().position()));

        monster.heal(monster.maxHp());
        Position beforeRecovery = monster.position();
        MonsterAi.takeTurn(monster, game);

        assertEquals(Monster.State.HUNTING, monster.state());
        assertTrue(monster.position().distanceTo(game.player().position())
                < beforeRecovery.distanceTo(game.player().position()));
    }

    @Test
    void huntingMonsterStartsFleeingAtItsHealthThreshold() {
        GameSession game = game("#############",
                "#@..........#",
                "#############");
        Monster monster = new Monster(MonsterType.SYNTAX_ERROR_SPRITE, new Position(5, 1), false);
        monster.setMaxHp(10);
        monster.heal(3);
        monster.takeDamage(7);
        monster.setState(Monster.State.HUNTING);
        game.addMonster(monster);

        MonsterAi.takeTurn(monster, game);

        assertEquals(30, monster.hp() * 100 / monster.maxHp());
        assertEquals(Monster.State.FLEEING, monster.state());
    }

    @Test
    void fleeingMonsterRecoversAtItsHealthThresholdAndActsThatTurn() {
        GameSession game = game("#############",
                "#@..........#",
                "#############");
        Monster monster = new Monster(MonsterType.SYNTAX_ERROR_SPRITE, new Position(5, 1), false);
        monster.setMaxHp(10);
        monster.heal(3);
        monster.takeDamage(3);
        monster.setState(Monster.State.FLEEING);
        monster.setLastKnownPlayerPosition(game.player().position());
        game.addMonster(monster);
        Position start = monster.position();

        MonsterAi.takeTurn(monster, game);

        assertEquals(70, monster.hp() * 100 / monster.maxHp());
        assertEquals(Monster.State.HUNTING, monster.state());
        assertTrue(monster.position().distanceTo(game.player().position())
                < start.distanceTo(game.player().position()));
    }

    @Test
    void rangedMonsterAttacksPlayerWithinItsWeaponRange() {
        GameSession game = game("###########", "#@........#", "###########");
        Monster monster = new Monster(MonsterType.RECURSIVE_BOLTER, new Position(6, 1), false);
        monster.setState(Monster.State.HUNTING);
        game.addMonster(monster);
        game.setRng(RandomStream.COMBAT, new ScriptedRng(0, 99, 0, 0));
        int playerHp = game.player().hp();
        Position start = monster.position();

        MonsterAi.takeTurn(monster, game);

        assertTrue(game.player().hp() < playerHp);
        assertEquals(start, monster.position());
    }

    @Test
    void rangedMonsterPursuesInsteadOfAttackingBeyondWeaponRange() {
        GameSession game = game("#############",
                "#@..........#",
                "#############");
        Position start = new Position(1 + MonsterType.RECURSIVE_BOLTER.range() + 1, 1);
        Monster monster = new Monster(MonsterType.RECURSIVE_BOLTER, start, false);
        monster.setState(Monster.State.HUNTING);
        game.addMonster(monster);
        game.setRng(RandomStream.AI, new ScriptedRng());
        int playerHp = game.player().hp();

        MonsterAi.takeTurn(monster, game);

        assertEquals(playerHp, game.player().hp());
        assertNotEquals(start, monster.position());
    }

    @Test
    void huntingMonsterPrioritizesAdjacentPlayerOverAdjacentCompanion() {
        GameSession game = game("#########",
                "#.......#",
                "#.@.....#",
                "#.......#",
                "#########");
        assertTrue(game.recruitCompanion());
        Companion companion = game.companion();
        companion.setPosition(new Position(3, 3));
        Monster monster = new Monster(MonsterType.MUTANT, new Position(3, 2), false);
        monster.setState(Monster.State.HUNTING);
        game.addMonster(monster);
        game.setRng(RandomStream.COMBAT, new ScriptedRng(0, 99, 0, 0));
        int playerHp = game.player().hp();
        int companionHp = companion.hp();

        MonsterAi.takeTurn(monster, game);

        assertTrue(game.player().hp() < playerHp);
        assertEquals(companionHp, companion.hp());
    }

    @Test
    void huntingMonsterAttacksAdjacentCompanionWhenPlayerIsNotAdjacent() {
        GameSession game = game("#########",
                "#.......#",
                "#.@.....#",
                "#.......#",
                "#########");
        assertTrue(game.recruitCompanion());
        Companion companion = game.companion();
        companion.setPosition(new Position(3, 2));
        Monster monster = new Monster(MonsterType.MUTANT, new Position(4, 2), false);
        monster.setState(Monster.State.HUNTING);
        game.addMonster(monster);
        game.setRng(RandomStream.COMBAT, new ScriptedRng(0, 99, 0, 0));
        int playerHp = game.player().hp();
        int companionHp = companion.hp();
        Position start = monster.position();

        MonsterAi.takeTurn(monster, game);

        assertEquals(playerHp, game.player().hp());
        assertTrue(companion.hp() < companionHp);
        assertEquals(start, monster.position());
    }

    @Test
    void fatalPoisonTicksAreReportedAndRemoveTheMonsterWhileReturningItsActionCost() {
        GameSession game = game("#########",
                "#@......#",
                "#########");
        Monster monster = new Monster(MonsterType.GIANT_RAT, new Position(2, 1), false);
        game.addMonster(monster);
        monster.applyEffect(EffectType.POISONED, 1, monster.hp());
        game.setRng(RandomStream.AI, new ScriptedRng());
        int actionCost = monster.actionCost();

        int returnedCost = MonsterAi.takeTurn(monster, game);

        assertEquals(actionCost, returnedCost);
        assertFalse(game.monsters().contains(monster));
        assertTrue(game.messages().all().stream().anyMatch(entry -> entry.text().contains("poison damage")));
    }

    @Test
    void regeneratingMonsterHealsAfterASuccessfulRegenRoll() {
        GameSession game = game("#########",
                "#@......#",
                "#########");
        Monster monster = new Monster(MonsterType.MEMORY_LEAK_OOZE, new Position(6, 1), false);
        game.addMonster(monster);
        monster.takeDamage(4);
        game.setRng(RandomStream.AI, new ScriptedRng(0, 0));
        int hpBeforeTurn = monster.hp();

        MonsterAi.takeTurn(monster, game);

        assertEquals(hpBeforeTurn + 1, monster.hp());
    }

    @Test
    void erraticHuntingMonsterUsesItsScriptedRandomStep() {
        GameSession game = game("#########",
                "#@......#",
                "#########");
        Monster monster = new Monster(MonsterType.NULL_POINTER_IMP, new Position(5, 1), false);
        monster.setState(Monster.State.HUNTING);
        game.addMonster(monster);
        game.setRng(RandomStream.AI, new ScriptedRng(0, 0));

        MonsterAi.takeTurn(monster, game);

        assertEquals(new Position(6, 1), monster.position());
    }

    @Test
    void unseenWanderingMonsterChoosesAndMovesTowardAScriptedOpenTile() {
        GameSession game = game("#########",
                "#@#.....#",
                "#.#.....#",
                "#.......#",
                "#########");
        Monster monster = new Monster(MonsterType.GIANT_RAT, new Position(5, 1), false);
        game.addMonster(monster);
        game.setRng(RandomStream.AI, new ScriptedRng(0));
        Position start = monster.position();

        MonsterAi.takeTurn(monster, game);

        assertEquals(game.player().position(), monster.wanderTarget());
        assertNotEquals(start, monster.position());
        assertEquals(Monster.State.WANDERING, monster.state());
    }

    @Test
    void unseenWanderingMonsterUsesAnOrdinaryRoomAsItsTarget() {
        GameSession game = game("#########",
                "#@#.....#",
                "#.#.....#",
                "#.......#",
                "#########");
        game.floor().addRoom(new Room(1, 5, 2, 1, 1));
        Monster monster = new Monster(MonsterType.GIANT_RAT, new Position(5, 1), false);
        game.addMonster(monster);
        game.setRng(RandomStream.AI, new ScriptedRng(0, 0));

        MonsterAi.takeTurn(monster, game);

        assertEquals(new Position(5, 2), monster.wanderTarget());
        assertEquals(new Position(5, 2), monster.position());
    }

    @Test
    void unseenWanderingMonsterClearsAnUnreachableSavedTarget() {
        GameSession game = game("#########",
                "#@#.....#",
                "#.#.....#",
                "#.......#",
                "#########");
        Monster monster = new Monster(MonsterType.GIANT_RAT, new Position(5, 1), false);
        monster.setWanderTarget(new Position(2, 1));
        game.addMonster(monster);

        MonsterAi.takeTurn(monster, game);

        assertNull(monster.wanderTarget());
        assertEquals(new Position(5, 1), monster.position());
    }

    @Test
    void unseenWanderingMonsterDoesNotChooseVaultOrHiddenRooms() {
        for (Room.Role role : List.of(Room.Role.VAULT, Room.Role.HIDDEN)) {
            GameSession game = game("#########",
                    "#@#.....#",
                    "#.#.....#",
                    "#.......#",
                    "#########");
            Room room = new Room(1, 5, 2, 1, 1);
            room.setRole(role);
            game.floor().addRoom(room);
            Monster monster = new Monster(MonsterType.GIANT_RAT, new Position(5, 1), false);
            game.addMonster(monster);
            game.setRng(RandomStream.AI, new ScriptedRng(0));
            Position start = monster.position();

            MonsterAi.takeTurn(monster, game);

            assertNull(monster.wanderTarget());
            assertEquals(start, monster.position());
        }
    }

    @Test
    void confusedWanderingMonsterTakesItsScriptedRandomStep() {
        GameSession game = game("#########",
                "#@#.....#",
                "#.#.....#",
                "#.......#",
                "#########");
        Monster monster = new Monster(MonsterType.GIANT_RAT, new Position(5, 1), false);
        monster.applyEffect(EffectType.CONFUSED, 2, 0);
        game.addMonster(monster);
        game.setRng(RandomStream.AI, new ScriptedRng(0, 0));

        MonsterAi.takeTurn(monster, game);

        assertEquals(new Position(6, 1), monster.position());
        assertEquals(Monster.State.WANDERING, monster.state());
    }

    @Test
    void huntingMonsterFollowsAndThenForgetsItsLastKnownPlayerPosition() {
        GameSession pursuingGame = game("#########",
                "#@#.....#",
                "#.#.....#",
                "#.......#",
                "#########");
        Monster pursuing = new Monster(MonsterType.GIANT_RAT, new Position(5, 1), false);
        pursuing.setState(Monster.State.HUNTING);
        pursuing.setLastKnownPlayerPosition(pursuingGame.player().position());
        pursuingGame.addMonster(pursuing);
        pursuingGame.setRng(RandomStream.AI, new ScriptedRng());
        Position start = pursuing.position();

        MonsterAi.takeTurn(pursuing, pursuingGame);

        assertNotEquals(start, pursuing.position());
        assertEquals(pursuingGame.player().position(), pursuing.lastKnownPlayerPosition());

        GameSession reachedGame = game("#########",
                "#@#.....#",
                "#.#.....#",
                "#.......#",
                "#########");
        Monster reached = new Monster(MonsterType.GIANT_RAT, new Position(3, 1), false);
        reached.setState(Monster.State.HUNTING);
        reached.setLastKnownPlayerPosition(reached.position());
        reachedGame.addMonster(reached);
        reachedGame.setRng(RandomStream.AI, new ScriptedRng());

        MonsterAi.takeTurn(reached, reachedGame);

        assertEquals(Monster.State.WANDERING, reached.state());
        assertNull(reached.lastKnownPlayerPosition());
    }

    @Test
    void huntingMonsterWithoutALastKnownPositionReturnsToWandering() {
        GameSession game = game("#########",
                "#@#.....#",
                "#.#.....#",
                "#.......#",
                "#########");
        Monster monster = new Monster(MonsterType.GIANT_RAT, new Position(3, 1), false);
        monster.setState(Monster.State.HUNTING);
        game.addMonster(monster);
        game.setRng(RandomStream.AI, new ScriptedRng());

        MonsterAi.takeTurn(monster, game);

        assertEquals(Monster.State.WANDERING, monster.state());
    }

    @Test
    void huntingMonsterOpensDoorOnItsPathToTheLastKnownPosition() {
        GameSession game = game("#########",
                "#@+.....#",
                "#########");
        Monster monster = new Monster(MonsterType.GIANT_RAT, new Position(3, 1), false);
        monster.setState(Monster.State.HUNTING);
        monster.setLastKnownPlayerPosition(game.player().position());
        game.addMonster(monster);
        game.setRng(RandomStream.AI, new ScriptedRng());

        MonsterAi.takeTurn(monster, game);

        assertEquals(Terrain.DOOR_OPEN, game.floor().terrainAt(new Position(2, 1)));
        assertTrue(game.messages().all().stream().anyMatch(entry -> entry.text().contains("door swings open")));
    }

    @Test
    void fearfulTrappedMonsterCountsDownFearAndCounterattacks() {
        GameSession game = game("#####",
                "#@..#",
                "#####");
        game.floor().setTerrain(new Position(3, 1), Terrain.WALL);
        Monster monster = new Monster(MonsterType.SYNTAX_ERROR_SPRITE, new Position(2, 1), false);
        monster.frighten(2);
        game.addMonster(monster);
        game.setRng(RandomStream.COMBAT, new ScriptedRng(0, 99, 0, 0));
        int playerHp = game.player().hp();

        MonsterAi.takeTurn(monster, game);

        assertEquals(1, monster.fearTurns());
        assertEquals(Monster.State.FLEEING, monster.state());
        assertTrue(game.player().hp() < playerHp);
    }

    @Test
    void monsterAiChecksBossPhasesAtTheStartOfItsTurn() {
        GameSession game = game("#############",
                "#@..........#",
                "#...........#",
                "#...........#",
                "#...........#",
                "#...........#",
                "#############");
        Monster boss = new Monster(MonsterType.SPAGHETTI_HYDRA, new Position(7, 3), false);
        boss.takeDamage(15);
        game.addMonster(boss);

        MonsterAi.takeTurn(boss, game);

        assertEquals(1, boss.bossPhase());
        assertEquals(2, game.monsters().size() - 1);
    }

    private static GameSession game(String... layout) {
        return new GameSession(12L, new FixedFloorSource().add("Test Room", layout), "Tester");
    }
}
