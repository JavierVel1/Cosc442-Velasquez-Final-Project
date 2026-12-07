package edu.towson.cosc442.halls7800.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.towson.cosc442.halls7800.effect.EffectType;
import edu.towson.cosc442.halls7800.entity.Monster;
import edu.towson.cosc442.halls7800.entity.MonsterType;
import edu.towson.cosc442.halls7800.gen.FixedFloorSource;
import edu.towson.cosc442.halls7800.item.Potion;
import edu.towson.cosc442.halls7800.item.Weapon;
import edu.towson.cosc442.halls7800.item.Weapon.Kind;
import edu.towson.cosc442.halls7800.item.ThrownWeapon;
import edu.towson.cosc442.halls7800.persist.RunRecord;
import edu.towson.cosc442.halls7800.util.RandomStream;
import edu.towson.cosc442.halls7800.util.ScriptedRng;
import edu.towson.cosc442.halls7800.world.Position;
import edu.towson.cosc442.halls7800.world.Terrain;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;

class ThrowCommandTest {

    @Test
    void successfulThrowConsumesOneMissileAndLeavesItAtTheTarget() {
        GameSession game = game("#########", "#@......#", "#########");
        Monster target = new Monster(MonsterType.GIANT_RAT, new Position(3, 1), true);
        game.addMonster(target);
        ThrownWeapon darts = new ThrownWeapon(ThrownWeapon.Kind.DART, 2);
        game.player().inventory().add(darts);
        int slot = game.player().inventory().indexOf(darts);
        game.setRng(RandomStream.COMBAT, new ScriptedRng(0));

        CommandResult result = new ThrowCommand(slot).execute(game);

        assertTrue(result.performed());
        assertEquals(1, darts.quantity());
        assertTrue(game.itemsAt(target.position()).stream()
                .anyMatch(item -> item instanceof ThrownWeapon thrown
                        && thrown.kind() == ThrownWeapon.Kind.DART));
    }

    @Test
    void blockedTargetIsOutOfRangeForThrowingAndDoesNotConsumeMissile() {
        GameSession game = game("#########", "#@..#...#", "#...#...#", "#########");
        Monster target = new Monster(MonsterType.GIANT_RAT, new Position(6, 1), false);
        game.addMonster(target);
        ThrownWeapon knife = new ThrownWeapon(ThrownWeapon.Kind.THROWING_KNIFE, 1);
        game.player().inventory().add(knife);
        int slot = game.player().inventory().indexOf(knife);

        CommandResult result = new ThrowCommand(slot).execute(game);

        assertFalse(result.performed());
        assertEquals(1, knife.quantity());
        assertTrue(game.itemsAt(game.player().position()).isEmpty());
    }

    @Test
    void nonMissileItemIsRejectedWithoutChangingInventory() {
        GameSession game = game("#########", "#@......#", "#########");
        Weapon weapon = new Weapon(Kind.DAGGER, 0, true);
        game.player().inventory().add(weapon);

        CommandResult result = new ThrowCommand(game.player().inventory().indexOf(weapon)).execute(game);

        assertFalse(result.performed());
        assertTrue(game.player().inventory().contains(weapon));
    }

    @Test
    void poisonPotionHitsOnlyTheNearestMonsterAndConsumesOneDose() {
        GameSession game = game("#########", "#@......#", "#########");
        Monster nearest = new Monster(MonsterType.GIANT_RAT, new Position(3, 1), true);
        Monster farther = new Monster(MonsterType.GIANT_RAT, new Position(5, 1), true);
        game.addMonster(nearest);
        game.addMonster(farther);
        Potion poison = addPotion(game, Potion.Kind.POISON, 2);

        CommandResult result = throwPotion(game, poison);

        assertTrue(result.performed());
        assertEquals(100, result.timeCost());
        assertEquals(1, poison.quantity());
        assertEquals(6, nearest.effects().remaining(EffectType.POISONED));
        assertEquals(2, nearest.effects().magnitude(EffectType.POISONED));
        assertFalse(farther.effects().has(EffectType.POISONED));
        assertEquals(Monster.State.HUNTING, nearest.state());
        assertEquals(game.player().position(), nearest.lastKnownPlayerPosition());
        assertTrue(game.identification().isKnown(Potion.Kind.POISON));
        assertTrue(game.itemsAt(nearest.position()).stream().noneMatch(Potion.class::isInstance));
    }

    @ParameterizedTest
    @MethodSource("statusPotionCases")
    void thrownStatusPotionsApplyTheirSpecifiedDurations(Potion.Kind kind, EffectType effect, int duration) {
        GameSession game = game("#########", "#@......#", "#########");
        Monster target = new Monster(MonsterType.GIANT_RAT, new Position(3, 1), true);
        game.addMonster(target);
        Potion potion = addPotion(game, kind, 1);

        CommandResult result = throwPotion(game, potion);

        assertTrue(result.performed());
        assertTrue(target.effects().has(effect));
        assertEquals(duration, target.effects().remaining(effect));
        assertTrue(game.identification().isKnown(kind));
        assertTrue(game.itemsAt(target.position()).stream().noneMatch(Potion.class::isInstance));
    }

    @Test
    void thrownLiquidFireBurnsTheMonsterAndIgnitesTallGrassAtImpact() {
        GameSession game = game("#########", "#@......#", "#########");
        Position targetPosition = new Position(3, 1);
        game.floor().setTerrain(targetPosition, Terrain.TALL_GRASS);
        Monster target = new Monster(MonsterType.GIANT_RAT, targetPosition, true);
        game.addMonster(target);
        Potion fire = addPotion(game, Potion.Kind.LIQUID_FIRE, 1);

        CommandResult result = throwPotion(game, fire);

        assertTrue(result.performed());
        assertTrue(target.effects().has(EffectType.BURNING));
        assertEquals(4, target.effects().remaining(EffectType.BURNING));
        assertEquals(2, target.effects().magnitude(EffectType.BURNING));
        assertTrue(game.contents().fireAt(targetPosition) > 0);
        assertTrue(game.identification().isKnown(Potion.Kind.LIQUID_FIRE));
        assertTrue(game.itemsAt(targetPosition).stream().noneMatch(Potion.class::isInstance));
    }

    @ParameterizedTest
    @EnumSource(value = Potion.Kind.class,
            names = {"HEALING", "VITALITY", "HASTE", "SHIELDING", "CLEANSING", "REGENERATION"})
    void beneficialPotionsAreWastedWithoutIdentificationAndStillAlertTheMonster(Potion.Kind kind) {
        GameSession game = game("#########", "#@......#", "#########");
        Monster target = new Monster(MonsterType.GIANT_RAT, new Position(3, 1), true);
        game.addMonster(target);
        Potion potion = addPotion(game, kind, 1);
        boolean wasKnown = game.identification().isKnown(kind);

        CommandResult result = throwPotion(game, potion);

        assertTrue(result.performed());
        assertTrue(result.message().contains("wasted"));
        assertFalse(game.player().inventory().contains(potion));
        assertEquals(wasKnown, game.identification().isKnown(kind));
        assertEquals(Monster.State.HUNTING, target.state());
        assertEquals(game.player().position(), target.lastKnownPlayerPosition());
        assertTrue(target.effects().isEmpty());
        assertTrue(game.itemsAt(target.position()).stream().noneMatch(Potion.class::isInstance));
    }

    @Test
    void poisonAndFireImmunitiesPreventTheirPotionEffectsAndIdentification() {
        GameSession game = game("#########", "#@......#", "#########");
        Monster poisonImmune = new Monster(MonsterType.MEMORY_LEAK_OOZE, new Position(3, 1), true);
        game.addMonster(poisonImmune);
        Potion poison = addPotion(game, Potion.Kind.POISON, 1);

        assertTrue(throwPotion(game, poison).performed());

        assertFalse(poisonImmune.effects().has(EffectType.POISONED));
        assertFalse(game.identification().isKnown(Potion.Kind.POISON));
        assertEquals(Monster.State.HUNTING, poisonImmune.state());

        GameSession fireGame = game("#########", "#@......#", "#########");
        Position grass = new Position(3, 1);
        fireGame.floor().setTerrain(grass, Terrain.TALL_GRASS);
        Monster fireImmune = new Monster(MonsterType.FIREWALL_ELEMENTAL, grass, true);
        fireGame.addMonster(fireImmune);
        Potion fire = addPotion(fireGame, Potion.Kind.LIQUID_FIRE, 1);

        assertTrue(throwPotion(fireGame, fire).performed());

        assertFalse(fireImmune.effects().has(EffectType.BURNING));
        assertFalse(fireGame.identification().isKnown(Potion.Kind.LIQUID_FIRE));
        assertTrue(fireGame.contents().fireAt(grass) > 0);
    }

    @Test
    void wetMonsterResistsThrownLiquidFireWithoutIdentifyingIt() {
        GameSession game = game("#########", "#@......#", "#########");
        Monster target = new Monster(MonsterType.GIANT_RAT, new Position(3, 1), true);
        target.applyEffect(EffectType.WET, 4, 0);
        game.addMonster(target);
        Potion fire = addPotion(game, Potion.Kind.LIQUID_FIRE, 1);

        CommandResult result = throwPotion(game, fire);

        assertTrue(result.performed());
        assertFalse(target.effects().has(EffectType.BURNING));
        assertFalse(game.identification().isKnown(Potion.Kind.LIQUID_FIRE));
    }

    @Test
    void repeatedThrownPoisonUsesExistingEffectStackingRules() {
        GameSession game = game("#########", "#@......#", "#########");
        Monster target = new Monster(MonsterType.GIANT_RAT, new Position(3, 1), true);
        target.applyEffect(EffectType.POISONED, 3, 1);
        game.addMonster(target);
        Potion poison = addPotion(game, Potion.Kind.POISON, 1);

        CommandResult result = throwPotion(game, poison);

        assertTrue(result.performed());
        assertEquals(6, target.effects().remaining(EffectType.POISONED));
        assertEquals(3, target.effects().magnitude(EffectType.POISONED));
        assertTrue(game.identification().isKnown(Potion.Kind.POISON));
    }

    @Test
    void potionThatFallsShortShattersWithoutAffectingTheTarget() {
        GameSession game = game("########", "#@..:..#", "########");
        Monster target = new Monster(MonsterType.GIANT_RAT, new Position(6, 1), true);
        game.addMonster(target);
        Potion poison = addPotion(game, Potion.Kind.POISON, 1);

        CommandResult result = throwPotion(game, poison);

        assertTrue(result.performed());
        assertTrue(result.message().contains("falls short"));
        assertFalse(target.effects().has(EffectType.POISONED));
        assertEquals(Monster.State.SLEEPING, target.state());
        assertFalse(game.identification().isKnown(Potion.Kind.POISON));
        assertTrue(game.itemsAt(new Position(3, 1)).stream().noneMatch(Potion.class::isInstance));
    }

    @Test
    void liquidFireIgnitesTallGrassWhereItFallsShort() {
        GameSession game = game("######", "#@:.##", "######");
        Position landing = game.player().position();
        game.floor().setTerrain(landing, Terrain.TALL_GRASS);
        Monster target = new Monster(MonsterType.GIANT_RAT, new Position(3, 1), true);
        game.addMonster(target);
        Potion fire = addPotion(game, Potion.Kind.LIQUID_FIRE, 1);

        CommandResult result = throwPotion(game, fire);

        assertTrue(result.performed());
        assertTrue(result.message().contains("falls short"));
        assertTrue(game.contents().fireAt(landing) > 0);
        assertFalse(target.effects().has(EffectType.BURNING));
        assertFalse(game.identification().isKnown(Potion.Kind.LIQUID_FIRE));
    }

    @Test
    void potionThrowIsRejectedWithoutAnInRangeTargetAndPreservesThePotion() {
        String wall = "#".repeat(ThrownWeapon.RANGE + 5);
        String corridor = "#@" + ".".repeat(ThrownWeapon.RANGE + 2) + "#";
        GameSession game = game(wall, corridor, wall);
        Monster distant = new Monster(MonsterType.GIANT_RAT,
                new Position(ThrownWeapon.RANGE + 2, 1), true);
        game.addMonster(distant);
        Potion poison = addPotion(game, Potion.Kind.POISON, 2);

        CommandResult result = throwPotion(game, poison);

        assertFalse(result.performed());
        assertEquals(2, poison.quantity());
        assertTrue(game.player().inventory().contains(poison));
        assertFalse(game.identification().isKnown(Potion.Kind.POISON));
    }

    @Test
    void potionThrowRunRecordReplaysWithTheSameResult() {
        GameSession original = game("#########", "#@......#", "#########");
        Monster originalTarget = new Monster(MonsterType.GIANT_RAT, new Position(3, 1), true);
        original.addMonster(originalTarget);
        Potion originalPotion = addPotion(original, Potion.Kind.POISON, 2);
        int slot = original.player().inventory().indexOf(originalPotion);

        CommandResult result = original.submit(new ThrowCommand(slot));

        assertTrue(result.performed());
        assertEquals(100, result.timeCost());
        assertEquals(1, original.turn());
        assertEquals(List.of("T:" + slot), original.recording());
        RunRecord saved = RunRecord.parse(RunRecord.of(original).toText());

        GameSession replay = game("#########", "#@......#", "#########");
        Monster replayTarget = new Monster(MonsterType.GIANT_RAT, new Position(3, 1), true);
        replay.addMonster(replayTarget);
        Potion replayPotion = addPotion(replay, Potion.Kind.POISON, 2);
        for (String action : saved.actions()) {
            CommandCodec.apply(replay, action);
        }

        assertEquals(original.turn(), replay.turn());
        assertEquals(original.render(), replay.render());
        assertEquals(originalTarget.effects().remaining(EffectType.POISONED),
                replayTarget.effects().remaining(EffectType.POISONED));
        assertEquals(originalPotion.quantity(), replayPotion.quantity());
    }

    private static Stream<Arguments> statusPotionCases() {
        return Stream.of(
                Arguments.of(Potion.Kind.CONFUSION, EffectType.CONFUSED, 8),
                Arguments.of(Potion.Kind.BLINDNESS, EffectType.BLINDED, 10));
    }

    private static Potion addPotion(GameSession game, Potion.Kind kind, int quantity) {
        game.player().inventory().ofType(Potion.class).stream()
                .filter(potion -> potion.kind() == kind)
                .findFirst()
                .ifPresent(potion -> game.player().inventory().remove(potion, potion.quantity()));
        Potion potion = new Potion(kind, quantity);
        game.player().inventory().add(potion);
        return potion;
    }

    private static CommandResult throwPotion(GameSession game, Potion potion) {
        return new ThrowCommand(game.player().inventory().indexOf(potion)).execute(game);
    }

    private static GameSession game(String... layout) {
        return new GameSession(51L, new FixedFloorSource().add("Throwing Range", layout), "Tester");
    }
}
