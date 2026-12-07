package edu.towson.cosc442.halls7800.engine;

import edu.towson.cosc442.halls7800.combat.Combat;
import edu.towson.cosc442.halls7800.effect.EffectManager;
import edu.towson.cosc442.halls7800.effect.EffectType;
import edu.towson.cosc442.halls7800.entity.Monster;
import edu.towson.cosc442.halls7800.entity.Player;
import edu.towson.cosc442.halls7800.item.Item;
import edu.towson.cosc442.halls7800.item.Potion;
import edu.towson.cosc442.halls7800.item.ThrownWeapon;
import edu.towson.cosc442.halls7800.world.LineOfSight;
import edu.towson.cosc442.halls7800.world.Position;
import java.util.List;

/**
 * Throws one missile or potion from a pack slot at the nearest visible monster within range.
 * Missiles land under the target (or where their flight stopped); potions shatter on impact.
 *
 * @param slot the pack slot index (0 = 'a')
 */
public record ThrowCommand(int slot) implements Command {

    @Override
    public String encode() {
        return "T:" + slot;
    }

    @Override
    public CommandResult execute(GameSession session) {
        Player player = session.player();
        Item item = player.inventory().get(slot);
        if (item == null) {
            return CommandResult.rejected("You don't have that item.");
        }
        if (!(item instanceof ThrownWeapon) && !(item instanceof Potion)) {
            return CommandResult.rejected("That isn't made for throwing.");
        }
        Monster target = nearestTarget(session);
        if (target == null) {
            return CommandResult.rejected("There is nothing in range to throw at.");
        }
        if (item instanceof Potion potion) {
            return throwPotion(session, player, potion, target);
        }
        ThrownWeapon missiles = (ThrownWeapon) item;
        ThrownWeapon one = (ThrownWeapon) player.inventory().removeOne(missiles);
        List<Position> flight = LineOfSight.trajectory(session.floor(), player.position(), target.position(),
                ThrownWeapon.RANGE);
        Position landing = flight.isEmpty() ? player.position() : flight.get(flight.size() - 1);
        if (landing.equals(target.position())) {
            Combat.attackWith(session, player, target, one.profile(player.accuracy()), true);
            session.placeItem(target.position(), one);
        } else {
            session.placeItem(landing, one);
            session.message("The " + one.name(session.identification()) + " falls short.");
        }
        return CommandResult.acted(player.actionCost());
    }

    private static CommandResult throwPotion(GameSession session, Player player, Potion potion, Monster target) {
        Potion thrown = (Potion) player.inventory().removeOne(potion);
        List<Position> flight = LineOfSight.trajectory(session.floor(), player.position(), target.position(),
                ThrownWeapon.RANGE);
        Position landing = flight.isEmpty() ? player.position() : flight.get(flight.size() - 1);
        String potionName = thrown.name(session.identification());
        if (!landing.equals(target.position())) {
            igniteGrass(session, thrown, landing);
            return CommandResult.acted(player.actionCost(),
                    "The " + potionName + " falls short and shatters.");
        }

        target.alert();
        target.setLastKnownPlayerPosition(player.position());
        if (thrown.kind().isBeneficial()) {
            igniteGrass(session, thrown, landing);
            return CommandResult.acted(player.actionCost(),
                    "The " + potionName + " shatters on " + target.object() + ", but it was wasted.");
        }

        EffectManager.Outcome outcome = switch (thrown.kind()) {
            case POISON -> target.applyEffect(EffectType.POISONED, 6, 2);
            case CONFUSION -> target.applyEffect(EffectType.CONFUSED, 8, 0);
            case BLINDNESS -> target.applyEffect(EffectType.BLINDED, 10, 0);
            case LIQUID_FIRE -> target.applyEffect(EffectType.BURNING, 4, 2);
            default -> EffectManager.Outcome.RESISTED;
        };
        boolean effective = outcome == EffectManager.Outcome.APPLIED || outcome == EffectManager.Outcome.STACKED;
        boolean newlyKnown = effective && session.identification().learn(thrown.kind());
        igniteGrass(session, thrown, landing);

        String message = (newlyKnown ? "It was a potion of " + thrown.kind().displayName() + "! " : "")
                + "The " + potionName + " shatters on " + target.object() + ". ";
        if (effective) {
            message += target.subject() + " " + target.verb("are") + " "
                    + effectAdjective(thrown.kind()) + ".";
        } else {
            message += "It has no effect.";
        }
        return CommandResult.acted(player.actionCost(), message);
    }

    private static String effectAdjective(Potion.Kind kind) {
        return switch (kind) {
            case POISON -> EffectType.POISONED.adjective();
            case CONFUSION -> EffectType.CONFUSED.adjective();
            case BLINDNESS -> EffectType.BLINDED.adjective();
            case LIQUID_FIRE -> EffectType.BURNING.adjective();
            default -> throw new IllegalArgumentException("Potion has no harmful effect: " + kind);
        };
    }

    private static void igniteGrass(GameSession session, Potion potion, Position landing) {
        if (potion.kind() == Potion.Kind.LIQUID_FIRE) {
            Hazards.ignite(session, landing);
        }
    }

    /**
     * @param session the game
     * @return the closest visible monster within throwing range with a clear line, or {@code null}
     */
    static Monster nearestTarget(GameSession session) {
        Position from = session.player().position();
        Monster best = null;
        int bestDistance = Integer.MAX_VALUE;
        for (Monster m : session.monsters()) {
            int d = from.distanceTo(m.position());
            if (d <= ThrownWeapon.RANGE && d < bestDistance && session.currentFloor().isVisible(m.position())
                    && LineOfSight.isClear(session.floor(), from, m.position())) {
                best = m;
                bestDistance = d;
            }
        }
        return best;
    }
}
