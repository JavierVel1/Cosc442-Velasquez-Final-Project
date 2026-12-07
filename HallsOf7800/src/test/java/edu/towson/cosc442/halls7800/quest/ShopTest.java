package edu.towson.cosc442.halls7800.quest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.towson.cosc442.halls7800.engine.GameSession;
import edu.towson.cosc442.halls7800.gen.FixedFloorSource;
import edu.towson.cosc442.halls7800.item.Armor;
import edu.towson.cosc442.halls7800.item.EquippableItem;
import edu.towson.cosc442.halls7800.item.Food;
import edu.towson.cosc442.halls7800.item.Inventory;
import edu.towson.cosc442.halls7800.item.Potion;
import edu.towson.cosc442.halls7800.item.QuestItem;
import edu.towson.cosc442.halls7800.item.Scroll;
import edu.towson.cosc442.halls7800.item.Weapon;
import org.junit.jupiter.api.Test;

class ShopTest {

    private GameSession newGame() {
        return new GameSession(11L,
                new FixedFloorSource().add("Atrium", "#####", "#@..#", "#####"), "Tester");
    }

    @Test
    void priceScalesByStackQuantityAndQuestItemsCannotBeSold() {
        Food rations = new Food(Food.Kind.TRAIL_RATION, 3);

        assertEquals(Shop.BUY_PERCENT * rations.value() * 3 / 100, Shop.buyPrice(rations));
        assertEquals(Shop.SELL_PERCENT * rations.value() * 3 / 100, Shop.sellPrice(rations));
        assertEquals(0, Shop.sellPrice(new QuestItem(QuestItem.Kind.DIPLOMA, 1)));
    }

    @Test
    void purchaseConsumesGoldRemovesStockAndIdentifiesTheItem() {
        GameSession game = newGame();
        Scroll introspection = (Scroll) game.shop().stock().get(3);
        int price = Shop.buyPrice(introspection);
        game.player().addGold(price);
        game.openShop();

        String result = game.buy(3);

        assertTrue(result.contains("You buy"));
        assertEquals(0, game.player().gold());
        assertFalse(game.shop().stock().contains(introspection));
        assertTrue(game.player().inventory().ofType(Scroll.class).stream()
                .anyMatch(scroll -> scroll.kind() == Scroll.Kind.INTROSPECTION));
        assertTrue(game.identification().isKnown(Scroll.Kind.INTROSPECTION));
    }

    @Test
    void stockedEquipmentIsRevealedAndNeverCursed() {
        for (long seed = 0; seed < 100; seed++) {
            GameSession game = new GameSession(seed,
                    new FixedFloorSource().add("Atrium", "#####", "#@..#", "#####"), "Tester");
            EquippableItem weapon = (EquippableItem) game.shop().stock().get(9);
            EquippableItem armor = (EquippableItem) game.shop().stock().get(10);

            assertTrue(weapon.isKnown() && !weapon.isCursed(), "weapon, seed " + seed);
            assertTrue(armor.isKnown() && !armor.isCursed(), "armor, seed " + seed);
        }
    }

    @Test
    void insufficientFundsLeaveStockAndBalanceUnchanged() {
        GameSession game = newGame();
        int stockSize = game.shop().stock().size();
        game.openShop();

        String result = game.buy(0);

        assertTrue(result.contains("Come back"));
        assertEquals(0, game.player().gold());
        assertEquals(stockSize, game.shop().stock().size());
    }

    @Test
    void fullPackArmorPurchaseLeavesGoldAndStockUnchanged() {
        GameSession game = newGame();
        Armor armor = (Armor) game.shop().stock().get(10);
        int price = Shop.buyPrice(armor);
        Inventory inventory = game.player().inventory();
        game.player().addGold(price);
        while (!inventory.isFull()) {
            assertTrue(inventory.add(new Weapon(Weapon.Kind.DAGGER, 0, true)));
        }
        game.openShop();

        String result = game.buy(10);

        assertTrue(result.contains("pack's full"));
        assertEquals(price, game.player().gold());
        assertTrue(game.shop().stock().contains(armor));
        assertFalse(inventory.contains(armor));
    }

    @Test
    void fullPackStillAllowsPotionThatStacksWithAnExistingPotion() {
        GameSession game = newGame();
        Potion stockedPotion = (Potion) game.shop().stock().get(0);
        int price = Shop.buyPrice(stockedPotion);
        Inventory inventory = game.player().inventory();
        game.player().addGold(price);
        while (!inventory.isFull()) {
            assertTrue(inventory.add(new Weapon(Weapon.Kind.DAGGER, 0, true)));
        }
        inventory.remove(inventory.get(inventory.size() - 1), 1);
        Potion existingPotion = new Potion(Potion.Kind.HEALING, 1);
        assertTrue(inventory.add(existingPotion));
        int healingQuantityBefore = inventory.ofType(Potion.class).stream()
                .filter(potion -> potion.kind() == Potion.Kind.HEALING)
                .mapToInt(Potion::quantity)
                .sum();
        game.openShop();

        String result = game.buy(0);

        assertTrue(result.contains("You buy"));
        int healingQuantityAfter = inventory.ofType(Potion.class).stream()
                .filter(potion -> potion.kind() == Potion.Kind.HEALING)
                .mapToInt(Potion::quantity)
                .sum();
        assertEquals(healingQuantityBefore + 1, healingQuantityAfter);
        assertEquals(0, game.player().gold());
        assertFalse(game.shop().stock().contains(stockedPotion));
    }

    @Test
    void sellingAnUnequippedStackAddsGoldAndStocksTheItem() {
        GameSession game = newGame();
        Food ration = game.player().inventory().ofType(Food.class).get(0);
        int slot = game.player().inventory().indexOf(ration);
        int expectedPrice = Shop.sellPrice(ration);
        game.openShop();

        String result = game.sell(slot);

        assertTrue(result.contains("You sell"));
        assertFalse(game.player().inventory().contains(ration));
        assertTrue(game.shop().stock().contains(ration));
        assertEquals(expectedPrice, game.player().gold());
    }
}
