package edu.towson.cosc442.halls7800.quest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.towson.cosc442.halls7800.engine.GameSession;
import edu.towson.cosc442.halls7800.entity.MonsterType;
import edu.towson.cosc442.halls7800.entity.Npc;
import edu.towson.cosc442.halls7800.gen.FixedFloorSource;
import edu.towson.cosc442.halls7800.item.KeyItem;
import edu.towson.cosc442.halls7800.item.Potion;
import edu.towson.cosc442.halls7800.item.QuestItem;
import edu.towson.cosc442.halls7800.item.Scroll;
import edu.towson.cosc442.halls7800.item.Weapon;
import edu.towson.cosc442.halls7800.world.Position;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class ConversationsTest {

    @Test
    void archivistStartsRequirementsQuestAndRewardsItsCompletion() {
        GameSession game = game();
        Npc archivist = npc(Npc.Role.ARCHIVIST);

        assertTrue(Conversations.talk(game, archivist).contains("Bring me all three"));
        Quest quest = game.quests().get(Quest.Id.LOST_REQUIREMENTS);
        assertEquals(Quest.State.ACTIVE, quest.state());
        game.player().inventory().add(new QuestItem(QuestItem.Kind.REQUIREMENTS_PAGE, 3));
        game.quests().update(game);

        String response = Conversations.talk(game, archivist);

        assertEquals(Quest.State.COMPLETED, quest.state());
        assertEquals(Conversations.REQUIREMENTS_GOLD, game.player().gold());
        assertTrue(game.identification().isKnown(Scroll.Kind.REFACTORING));
        assertTrue(game.player().inventory().ofType(Scroll.class).stream()
                .anyMatch(scroll -> scroll.kind() == Scroll.Kind.REFACTORING));
        assertTrue(game.player().inventory().ofType(QuestItem.class).isEmpty());
        assertTrue(response.contains("All three pages"));
    }

    @Test
    void scribeChargesForDecipheringUntilTranslationQuestIsComplete() {
        GameSession game = game();
        Npc scribe = npc(Npc.Role.SCRIBE);
        assertTrue(Conversations.talk(game, scribe).contains("five kinds"));
        Potion unknown = new Potion(Potion.Kind.HASTE, 1);
        game.player().inventory().add(unknown);

        assertTrue(Conversations.talk(game, scribe).contains("30 gold"));
        assertFalse(game.identification().isKnown(Potion.Kind.HASTE));

        game.player().addGold(Conversations.DECIPHER_PRICE);
        Conversations.talk(game, scribe);
        assertTrue(game.identification().isKnown(Potion.Kind.HASTE));
        assertEquals(0, game.player().gold());

        for (Scroll.Kind kind : Scroll.Kind.values()) {
            game.identification().learn(kind);
        }
        game.quests().update(game);
        String reward = Conversations.talk(game, scribe);
        assertEquals(Quest.State.COMPLETED, game.quests().state(Quest.Id.TRANSLATION));
        assertEquals(Conversations.TRANSLATION_GOLD, game.player().gold());
        assertTrue(reward.contains("from now on my deciphering is free"));

        Potion anotherUnknown = new Potion(Potion.Kind.POISON, 1);
        game.player().inventory().add(anotherUnknown);
        Conversations.talk(game, scribe);
        assertTrue(game.identification().isKnown(Potion.Kind.POISON));
        assertEquals(Conversations.TRANSLATION_GOLD, game.player().gold());
    }

    @Test
    void loremasterRewardsCompletedSurvey() {
        GameSession game = game();
        Npc loremaster = npc(Npc.Role.LOREMASTER);
        Conversations.talk(game, loremaster);
        Quest survey = game.quests().get(Quest.Id.CARTOGRAPHY);
        survey.setProgress(3);

        Conversations.talk(game, loremaster);

        assertEquals(Quest.State.COMPLETED, survey.state());
        assertEquals(Conversations.SURVEY_GOLD, game.player().gold());
        assertTrue(game.identification().isKnown(Potion.Kind.VITALITY));
        assertTrue(game.player().inventory().ofType(Potion.class).stream()
                .anyMatch(potion -> potion.kind() == Potion.Kind.VITALITY));
    }

    @Test
    void locksmithAwardsMasterKeyForCompletedVaultQuest() {
        GameSession game = game();
        Npc locksmith = npc(Npc.Role.LOCKSMITH);
        Conversations.talk(game, locksmith);
        Quest quest = game.quests().get(Quest.Id.SECURE_VAULTS);
        quest.setProgress(3);

        Conversations.talk(game, locksmith);

        assertEquals(Quest.State.COMPLETED, quest.state());
        assertEquals(Conversations.VAULT_GOLD, game.player().gold());
        assertTrue(game.player().inventory().ofType(KeyItem.class).stream()
                .anyMatch(KeyItem::isMaster));
    }

    @Test
    void wardenReleasesThreeMutantsForTheTrial() {
        GameSession game = largeRoom();
        Npc warden = new Npc(Npc.Role.WARDEN, new Position(8, 8));

        String response = Conversations.talk(game, warden);

        assertTrue(game.quests().mutantsReleased());
        assertEquals(3, game.monsters().size());
        assertTrue(game.monsters().stream().allMatch(monster -> monster.type() == MonsterType.MUTANT));
        assertTrue(response.contains("Here are 3"));
        assertEquals(Quest.State.ACTIVE, game.quests().state(Quest.Id.MUTATION_TRIAL));
    }

    @Test
    void tigerStatueHealsShieldsAndRecruitsOnlyOnce() {
        GameSession game = game();
        Npc statue = npc(Npc.Role.TIGER_STATUE);
        game.player().takeDamage(10);

        String blessing = Conversations.talk(game, statue);

        assertEquals(game.player().maxHp(), game.player().hp());
        assertNotNull(game.companion());
        assertTrue(game.player().effects().has(edu.towson.cosc442.halls7800.effect.EffectType.SHIELDED));
        assertTrue(blessing.contains("Doc has joined you"));

        game.player().takeDamage(10);
        Conversations.talk(game, statue);

        assertEquals(game.player().maxHp() - 10, game.player().hp());
    }

    @Test
    void tinkererOpensShopAndSimpleNpcRolesReturnTheirDialogue() {
        GameSession game = game();

        assertTrue(Conversations.talk(game, npc(Npc.Role.TINKERER)).contains("Curio & Circuit"));
        assertTrue(game.isShopOpen());
        assertEquals("A sign.", Conversations.talk(game,
                new Npc(Npc.Role.SIGN, new Position(2, 1), "A sign.")));
        assertTrue(Conversations.talk(game, npc(Npc.Role.ZOMBIE_KID)).contains("I like turtles"));
        assertTrue(Conversations.talk(game, npc(Npc.Role.NOTICE_BOARD)).contains("NOTICE BOARD"));
    }

    @Test
    void wardenRewardsAnUpgradedAndUncursedEquippedWeaponWhenTrialIsReady() {
        GameSession game = game();
        Npc warden = npc(Npc.Role.WARDEN);
        Quest quest = game.quests().get(Quest.Id.MUTATION_TRIAL);
        quest.start();
        quest.setProgress(3);
        Weapon weapon = game.player().weapon();
        weapon.addUpgrade(-3);
        assertTrue(weapon.isCursed());

        Conversations.talk(game, warden);

        assertEquals(Quest.State.COMPLETED, quest.state());
        assertFalse(weapon.isCursed());
        assertTrue(weapon.isKnown());
    }

    private static Npc npc(Npc.Role role) {
        return new Npc(role, new Position(2, 1));
    }

    private static GameSession game() {
        return new GameSession(23L, new FixedFloorSource().add("Test Room",
                "#########", "#@......#", "#.......#", "#########"), "Tester");
    }

    private static GameSession largeRoom() {
        List<String> layout = new ArrayList<>();
        layout.add("#".repeat(15));
        layout.add("#@............#");
        for (int i = 0; i < 12; i++) {
            layout.add("#.............#");
        }
        layout.add("#".repeat(15));
        return new GameSession(23L,
                new FixedFloorSource().add("Large Room", layout.toArray(String[]::new)), "Tester");
    }
}
