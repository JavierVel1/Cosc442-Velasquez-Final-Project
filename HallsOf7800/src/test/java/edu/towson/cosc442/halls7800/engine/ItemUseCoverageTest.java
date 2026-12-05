package edu.towson.cosc442.halls7800.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.towson.cosc442.halls7800.effect.EffectType;
import edu.towson.cosc442.halls7800.entity.Monster;
import edu.towson.cosc442.halls7800.entity.MonsterType;
import edu.towson.cosc442.halls7800.gen.FixedFloorSource;
import edu.towson.cosc442.halls7800.item.EquippableItem;
import edu.towson.cosc442.halls7800.item.Potion;
import edu.towson.cosc442.halls7800.item.Scroll;
import edu.towson.cosc442.halls7800.item.Weapon;
import edu.towson.cosc442.halls7800.util.RandomStream;
import edu.towson.cosc442.halls7800.util.ScriptedRng;
import edu.towson.cosc442.halls7800.world.Position;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class ItemUseCoverageTest {

    @ParameterizedTest
    @EnumSource(Potion.Kind.class)
    void everyPotionKindIsConsumedAndAppliesItsSignatureEffect(Potion.Kind kind) {
        GameSession game = game();
        if (kind == Potion.Kind.HEALING || kind == Potion.Kind.CLEANSING) {
            game.player().takeDamage(8);
            game.player().applyEffect(EffectType.POISONED, 5, 1);
        }
        int originalMaxHp = game.player().maxHp();
        game.player().inventory().add(new Potion(kind, 1));
        Potion potion = game.player().inventory().ofType(Potion.class).stream()
                .filter(candidate -> candidate.kind() == kind).findFirst().orElseThrow();
        int quantityBefore = potion.quantity();
        int slot = game.player().inventory().indexOf(potion);

        CommandResult result = game.submit(new UseItemCommand(slot));

        assertTrue(result.performed(), kind.name());
        assertEquals(quantityBefore - 1, game.player().inventory().ofType(Potion.class).stream()
                .filter(candidate -> candidate.kind() == kind).mapToInt(Potion::quantity).sum(), kind.name());
        assertEquals(1, game.stats().potionsDrunk(), kind.name());
        assertTrue(game.identification().isKnown(kind), kind.name());
        switch (kind) {
            case HEALING -> {
                assertEquals(game.player().maxHp(), game.player().hp());
                assertFalse(game.player().effects().has(EffectType.POISONED));
            }
            case VITALITY -> assertEquals(originalMaxHp + 5, game.player().maxHp());
            case HASTE -> assertTrue(game.player().effects().has(EffectType.HASTED));
            case SHIELDING -> assertTrue(game.player().effects().has(EffectType.SHIELDED));
            case CLEANSING -> assertFalse(game.player().effects().has(EffectType.POISONED));
            case REGENERATION -> assertTrue(game.player().effects().has(EffectType.REGENERATING));
            case POISON -> assertTrue(game.player().effects().has(EffectType.POISONED));
            case CONFUSION -> assertTrue(game.player().effects().has(EffectType.CONFUSED));
            case BLINDNESS -> assertTrue(game.player().effects().has(EffectType.BLINDED));
            case LIQUID_FIRE -> assertTrue(game.player().effects().has(EffectType.BURNING));
        }
    }

    @ParameterizedTest
    @EnumSource(Scroll.Kind.class)
    void everyScrollKindIsConsumedAndIdentified(Scroll.Kind kind) {
        GameSession game = largeRoom();
        Scroll scroll = new Scroll(kind, 1);
        Position farPosition = new Position(23, 1);
        Potion unknownPotion = null;
        EquippableItem cursedItem = null;
        Monster nearbyMonster = null;

        switch (kind) {
            case INTROSPECTION -> {
                for (var item : game.player().inventory().items()) {
                    game.identification().identify(item);
                }
                unknownPotion = new Potion(Potion.Kind.HASTE, 1);
                game.player().inventory().add(unknownPotion);
            }
            case DEBUGGING -> {
                cursedItem = new Weapon(Weapon.Kind.DAGGER, -2, false);
                game.player().inventory().add(cursedItem);
            }
            case DOCUMENTATION -> assertFalse(game.floor().isExplored(farPosition));
            case CONTEXT_SWITCHING -> game.setRng(RandomStream.EFFECTS, new ScriptedRng(0));
            case CODE_REVIEW -> {
                nearbyMonster = new Monster(MonsterType.GIANT_RAT, new Position(3, 1), false);
                game.addMonster(nearbyMonster);
            }
            case REFACTORING -> {
            }
        }
        int startingUpgrade = game.player().weapon().upgrade();
        game.player().inventory().add(new Scroll(kind, 1));
        Scroll storedScroll = game.player().inventory().ofType(Scroll.class).stream()
                .filter(candidate -> candidate.kind() == kind).findFirst().orElseThrow();
        int quantityBefore = storedScroll.quantity();
        int slot = game.player().inventory().indexOf(storedScroll);

        CommandResult result = game.submit(new UseItemCommand(slot));

        assertTrue(result.performed(), kind.name());
        assertEquals(quantityBefore - 1, game.player().inventory().ofType(Scroll.class).stream()
                .filter(candidate -> candidate.kind() == kind).mapToInt(Scroll::quantity).sum(), kind.name());
        assertEquals(1, game.stats().scrollsRead(), kind.name());
        assertTrue(game.identification().isKnown(kind), kind.name());
        switch (kind) {
            case INTROSPECTION -> assertTrue(game.identification().isKnown(Potion.Kind.HASTE));
            case REFACTORING -> assertEquals(startingUpgrade + 1, game.player().weapon().upgrade());
            case DEBUGGING -> assertFalse(cursedItem.isCursed());
            case DOCUMENTATION -> assertTrue(game.floor().isExplored(farPosition));
            case CONTEXT_SWITCHING -> assertTrue(game.player().position().distanceTo(new Position(1, 1)) > 5);
            case CODE_REVIEW -> {
                assertEquals(Monster.State.FLEEING, nearbyMonster.state());
                assertTrue(nearbyMonster.fearTurns() > 0);
            }
        }
    }

    private static GameSession game() {
        return new GameSession(31L, new FixedFloorSource().add("Test Room",
                "#########", "#@......#", "#########"), "Tester");
    }

    private static GameSession largeRoom() {
        String wall = "#".repeat(25);
        String corridor = "#@" + ".".repeat(22) + "#";
        return new GameSession(31L, new FixedFloorSource().add("Large Room", wall, corridor, wall), "Tester");
    }
}
