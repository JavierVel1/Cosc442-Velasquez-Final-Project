package edu.towson.cosc442.halls7800.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.towson.cosc442.halls7800.combat.AttackProfile;
import edu.towson.cosc442.halls7800.combat.DamageType;
import edu.towson.cosc442.halls7800.effect.EffectType;
import edu.towson.cosc442.halls7800.entity.Monster;
import edu.towson.cosc442.halls7800.entity.MonsterType;
import edu.towson.cosc442.halls7800.entity.Player;
import edu.towson.cosc442.halls7800.util.ScriptedRng;
import edu.towson.cosc442.halls7800.world.Position;
import org.junit.jupiter.api.Test;

class CombatResolverTest {

    private final Player player = new Player("Tester", new Position(1, 1));
    private final Monster goblin = new Monster(MonsterType.OFF_BY_ONE_GOBLIN, new Position(2, 1), false);

    @Test
    void hitDealsRolledDamageMinusArmor() {
        // hit roll 10, no crit (50), damage roll index 3 -> 4, armor roll 1
        ScriptedRng rng = new ScriptedRng(10, 50, 3, 1);

        AttackResult result = CombatResolver.resolve(player, goblin, player.meleeAttack(), rng);

        assertTrue(result.hit());
        assertEquals(3, result.damage());
        assertEquals(MonsterType.OFF_BY_ONE_GOBLIN.maxHp() - 3, goblin.hp());
    }

    @Test
    void hitChanceIsClampedAtItsMinimumAndMaximum() {
        assertEquals(CombatResolver.MIN_HIT_PERCENT, CombatResolver.hitChance(-100, 100));
        assertEquals(CombatResolver.MAX_HIT_PERCENT, CombatResolver.hitChance(100, -100));
    }

    @Test
    void missedAttackDoesNotChangeDefenderHealth() {
        AttackProfile attack = AttackProfile.basic(-100, 5, 5, 0, "hit");
        int hp = goblin.hp();

        AttackResult result = CombatResolver.resolve(player, goblin, attack, new ScriptedRng(99));

        assertFalse(result.hit());
        assertEquals(hp, goblin.hp());
    }

    @Test
    void sleepingDefenderIsAutomaticallyHitAndCriticallyDamaged() {
        Monster sleeping = new Monster(MonsterType.OFF_BY_ONE_GOBLIN, new Position(2, 1), true);
        AttackProfile attack = AttackProfile.basic(0, 4, 4, 0, "hit");

        AttackResult result = CombatResolver.resolve(player, sleeping, attack, new ScriptedRng(0));

        assertTrue(result.hit());
        assertTrue(result.critical());
        assertEquals(6, result.damage());
    }

    @Test
    void shieldAbsorbsDamageBeforeItReachesHealth() {
        Player defender = new Player("Defender", new Position(2, 1));
        defender.effects().apply(EffectType.SHIELDED, 2, 5);
        AttackProfile attack = AttackProfile.basic(100, 5, 5, 0, "hit");

        AttackResult result = CombatResolver.resolve(player, defender, attack, new ScriptedRng(0, 99, 0));

        assertEquals(5, result.absorbed());
        assertEquals(0, result.damage());
        assertEquals(defender.maxHp(), defender.hp());
        assertFalse(defender.effects().has(EffectType.SHIELDED));
    }

    @Test
    void fullyAbsorbedPoisonAttackDoesNotInflictPoison() {
        Player defender = new Player("Defender", new Position(2, 1));
        defender.effects().apply(EffectType.SHIELDED, 2, 6);
        AttackProfile poisonBite = new AttackProfile(100, 6, 6, DamageType.PHYSICAL, 0,
                EffectType.POISONED, 100, 4, 1, "bite");

        AttackResult result = CombatResolver.resolve(player, defender, poisonBite,
                new ScriptedRng(0, 99, 0));

        assertEquals(6, result.absorbed());
        assertEquals(0, result.damage());
        assertNull(result.inflicted());
        assertFalse(defender.effects().has(EffectType.POISONED));
    }

    @Test
    void poisonAttackStillInflictsPoisonWhenDamagePassesThroughShield() {
        Player defender = new Player("Defender", new Position(2, 1));
        defender.effects().apply(EffectType.SHIELDED, 2, 5);
        AttackProfile poisonBite = new AttackProfile(100, 6, 6, DamageType.PHYSICAL, 0,
                EffectType.POISONED, 100, 4, 1, "bite");

        AttackResult result = CombatResolver.resolve(player, defender, poisonBite,
                new ScriptedRng(0, 99, 0, 0));

        assertEquals(5, result.absorbed());
        assertEquals(1, result.damage());
        assertEquals(EffectType.POISONED, result.inflicted());
        assertTrue(defender.effects().has(EffectType.POISONED));
    }
}
