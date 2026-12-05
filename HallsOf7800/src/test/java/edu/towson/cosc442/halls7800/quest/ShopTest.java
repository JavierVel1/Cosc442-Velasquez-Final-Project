package edu.towson.cosc442.halls7800.quest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.towson.cosc442.halls7800.engine.GameSession;
import edu.towson.cosc442.halls7800.gen.FixedFloorSource;
import edu.towson.cosc442.halls7800.item.Food;
import edu.towson.cosc442.halls7800.item.QuestItem;
import edu.towson.cosc442.halls7800.item.Scroll;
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
