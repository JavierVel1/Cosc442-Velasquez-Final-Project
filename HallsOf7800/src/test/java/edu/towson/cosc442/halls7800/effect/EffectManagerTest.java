package edu.towson.cosc442.halls7800.effect;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.towson.cosc442.halls7800.entity.Player;
import edu.towson.cosc442.halls7800.world.Position;
import edu.towson.cosc442.halls7800.world.Terrain;
import org.junit.jupiter.api.Test;

class EffectManagerTest {

    @Test
    void repeatedPoisonIntensifies() {
        EffectManager effects = new EffectManager();
        effects.apply(EffectType.POISONED, 4, 1);
        effects.apply(EffectType.POISONED, 2, 1);

        assertEquals(2, effects.magnitude(EffectType.POISONED));
        assertEquals(4, effects.remaining(EffectType.POISONED));
    }

    @Test
    void wetnessPreventsBurningAndRemovesAnExistingBurn() {
        EffectManager effects = new EffectManager();
        effects.apply(EffectType.BURNING, 3, 2);

        effects.apply(EffectType.WET, 2, 0);

        assertFalse(effects.has(EffectType.BURNING));
        assertEquals(EffectManager.Outcome.RESISTED, effects.apply(EffectType.BURNING, 2, 1));
    }

    @Test
    void hasteAndSlowCancelEachOther() {
        EffectManager effects = new EffectManager();
        effects.apply(EffectType.HASTED, 3, 0);

        effects.apply(EffectType.SLOWED, 2, 0);

        assertFalse(effects.has(EffectType.HASTED));
        assertTrue(effects.has(EffectType.SLOWED));
        assertEquals(200, effects.modifyActionCost(100));
    }

    @Test
    void shieldSoaksDamageUntilItsMagnitudeRunsOut() {
        EffectManager effects = new EffectManager();
        effects.apply(EffectType.SHIELDED, 3, 4);

        assertEquals(0, effects.absorb(2));
        assertEquals(2, effects.magnitude(EffectType.SHIELDED));
        assertEquals(1, effects.absorb(3));
        assertFalse(effects.has(EffectType.SHIELDED));
    }

    @Test
    void poisonDealsDamageAndExpiresAfterItsLastTick() {
        Player player = new Player("Tester", new Position(1, 1));
        EffectManager effects = player.effects();
        effects.apply(EffectType.POISONED, 1, 3);

        var messages = effects.tick(player, Terrain.FLOOR);

        assertEquals(player.maxHp() - 3, player.hp());
        assertFalse(effects.has(EffectType.POISONED));
        assertEquals(2, messages.size());
    }

    @Test
    void harmfulCurePreservesBeneficialEffects() {
        EffectManager effects = new EffectManager();
        effects.apply(EffectType.POISONED, 3, 1);
        effects.apply(EffectType.HASTED, 3, 0);

        assertEquals(1, effects.cureHarmful());
        assertFalse(effects.has(EffectType.POISONED));
        assertTrue(effects.has(EffectType.HASTED));
    }

    @Test
    void actionCostIsHalvedOrDoubledBySpeedEffects() {
        EffectManager effects = new EffectManager();
        assertEquals(1, effects.modifyActionCost(0));
        effects.apply(EffectType.HASTED, 2, 0);
        assertEquals(50, effects.modifyActionCost(100));
        effects.apply(EffectType.SLOWED, 2, 0);
        assertEquals(200, effects.modifyActionCost(100));
    }
}
