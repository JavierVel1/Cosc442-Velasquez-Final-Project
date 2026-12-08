package edu.towson.cosc442.halls7800.ui;

import edu.towson.cosc442.halls7800.engine.GameSession;
import edu.towson.cosc442.halls7800.effect.StatusEffect;
import edu.towson.cosc442.halls7800.entity.Companion;
import edu.towson.cosc442.halls7800.entity.Monster;
import edu.towson.cosc442.halls7800.entity.Player;
import edu.towson.cosc442.halls7800.progression.Experience;
import edu.towson.cosc442.halls7800.world.FloorView;
import java.util.List;

final class GameStatusFormatter {

    private static final int MAX_LISTED_MONSTERS = 6;

    private GameStatusFormatter() {
    }

    static String floorText(GameSession session, FloorView floor) {
        return floor.name() + "\nDepth " + floor.depth() + " of " + session.deepestDepth();
    }

    static String statusText(GameSession session, Player player, FloorView floor) {
        int nextLevel = Math.min(player.level() + 1, Experience.MAX_LEVEL);
        StringBuilder status = new StringBuilder("Level   ").append(player.level())
                .append("\nHP      ").append(player.hp()).append(" / ").append(player.maxHp())
                .append("\nXP      ").append(player.experience()).append(" / ")
                .append(Experience.thresholdFor(nextLevel))
                .append("\nGold    ").append(player.gold())
                .append("\nAttack  ").append(player.meleeAttack().minDamage()).append('-')
                .append(player.meleeAttack().maxDamage()).append("  Armor ").append(player.armor())
                .append("\nKills   ").append(player.kills());
        appendCompanionStatus(session, status);
        status.append("\nTurn    ").append(session.turn())
                .append("\nSeed    ").append(session.seed());
        if (player.hunger() != Player.Hunger.FED) {
            status.append("\n* ").append(player.hunger().name().charAt(0))
                    .append(player.hunger().name().substring(1).toLowerCase());
        }
        for (StatusEffect effect : player.effects().active()) {
            status.append("\n* ").append(effect.type().displayName()).append(" (").append(effect.remaining()).append(')');
        }
        List<Monster> seen = session.monsters().stream().filter(m -> floor.isVisible(m.position())).toList();
        appendVisibleMonsters(status, seen);
        return status.toString();
    }

    static boolean isOrangePlayerName(String name) {
        return "Note".equals(name);
    }

    private static void appendCompanionStatus(GameSession session, StringBuilder status) {
        Companion companion = session.companion();
        if (companion != null) {
            status.append("\nDoc     ").append(companion.hp()).append(" / ").append(companion.maxHp());
        } else if (session.isCompanionResting()) {
            status.append("\nDoc     resting in the Atrium");
        }
    }

    private static void appendVisibleMonsters(StringBuilder status, List<Monster> seen) {
        if (seen.isEmpty()) {
            return;
        }
        status.append("\n\nIn view:");
        for (Monster monster : seen.subList(0, Math.min(seen.size(), MAX_LISTED_MONSTERS))) {
            status.append("\n").append(monster.type().glyph()).append(' ').append(monster.name())
                    .append(monster.isAsleep() ? " (asleep)" : " " + monster.hp() + "/" + monster.maxHp());
        }
        if (seen.size() > MAX_LISTED_MONSTERS) {
            status.append("\n...and ").append(seen.size() - MAX_LISTED_MONSTERS).append(" more");
        }
    }
}
