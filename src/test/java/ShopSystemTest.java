import data.FishData;
import model.Bait;
import model.catchitem.Fish;
import model.Player;
import exception.NotEnoughCoinsException;
import exception.UpgradeLockedException;
import org.junit.jupiter.api.Test;
import system.ShopSystem;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * ทดสอบการซื้อขายในร้านค้า
 */
public class ShopSystemTest {

    private final ShopSystem shop = new ShopSystem();

    @Test
    void sellingFishGivesCoinsAndRemovesIt() {
        Player player = new Player();
        Fish fish = FishData.createFish("Bass");
        fish.setWeight(0.5);
        player.catchFish(fish);

        int earned = shop.sellFish(player, fish);

        assertEquals(28, earned);   // 40 x 0.7
        assertEquals(528, player.getCoins());
        assertEquals(0, player.getInventory().getFishCount());
    }

    @Test
    void sellAllSellsEverything() {
        Player player = new Player();
        player.catchFish(FishData.createFish("Bass"));
        player.catchFish(FishData.createFish("Carp"));

        int total = player.getInventory().getTotalValue();
        assertEquals(total, shop.sellAllFish(player));
        assertEquals(0, player.getInventory().getFishCount());
    }

    @Test
    void buyingBaitCostsCoins() throws NotEnoughCoinsException {
        Player player = new Player();
        Bait quality = player.findBait("Quality Bait");

        shop.buyBait(player, quality, 5);

        assertEquals(5, quality.getQuantity());
        assertEquals(500 - 150, player.getCoins());   // 5 x 30
    }

    @Test
    void cannotBuyWithoutEnoughCoins() {
        Player player = new Player();
        Bait legendary = player.findBait("Legendary Bait");

        // 6 x 150 = 900 แต่มีแค่ 500 ต้องเกิด NotEnoughCoinsException
        assertThrows(NotEnoughCoinsException.class, () -> {
            shop.buyBait(player, legendary, 6);
        });

        // เงินและเหยื่อต้องไม่เปลี่ยน
        assertEquals(0, legendary.getQuantity());
        assertEquals(500, player.getCoins());
    }

    @Test
    void cannotBuyUnlimitedBait() {
        Player player = new Player();

        assertThrows(IllegalArgumentException.class, () -> {
            shop.buyBait(player, player.findBait("Bare Hook"), 1);
        });
    }

    @Test
    void upgradingSpendsCoins() throws Exception {
        Player player = new Player();

        shop.upgrade(player, player.getReel());

        assertEquals(2, player.getReel().getLevel());
        assertEquals(500 - 250, player.getCoins());   // Lv.1 -> Lv.2 ราคา 250
    }

    @Test
    void upgradeBlockedWithoutEnoughSpecies() {
        Player player = new Player();
        player.addCoins(10000);
        player.getRod().setLevel(3);

        // Lv.3 -> Lv.4 ต้องค้นพบปลา 8 ชนิด
        assertThrows(UpgradeLockedException.class, () -> {
            shop.upgrade(player, player.getRod());
        });

        assertEquals(3, player.getRod().getLevel());
        assertEquals("Need 8 species", shop.getUpgradeBlockReason(player, player.getRod()));
    }

    @Test
    void upgradeBlockedAtMaxLevel() {
        Player player = new Player();
        player.addCoins(10000);
        player.getReel().setLevel(5);

        assertThrows(UpgradeLockedException.class, () -> {
            shop.upgrade(player, player.getReel());
        });
    }

    @Test
    void upgradeWithoutEnoughCoins() {
        Player player = new Player();
        player.getReel().setLevel(2);   // Lv.2 -> Lv.3 ราคา 700

        try {
            player.spendCoins(400);     // เหลือ 100
        } catch (NotEnoughCoinsException e) {
            fail("Should have enough coins");
        }

        NotEnoughCoinsException e = assertThrows(NotEnoughCoinsException.class, () -> {
            shop.upgrade(player, player.getReel());
        });

        assertEquals(700, e.getNeeded());
        assertEquals(100, e.getHave());
    }

    /** สร้างปลาตามชื่อ น้ำหนัก และบอกว่าเป็นตัวเรืองแสงไหม แล้วใส่กระเป๋า */
    private Fish addFish(Player player, String name, double weight, boolean shiny) {
        Fish fish = FishData.createFish(name);
        fish.setWeight(weight);
        fish.setShiny(shiny);
        player.catchFish(fish);
        return fish;
    }

    @Test
    void sellAllKeepsShinyFish() {
        Player player = new Player();
        Fish bass = addFish(player, "Bass", 1.0, false);
        Fish shinyCarp = addFish(player, "Carp", 2.0, true);
        Fish carp = addFish(player, "Carp", 2.0, false);

        int coinsBefore = player.getCoins();
        int earned = shop.sellAllFish(player);

        // ได้เงินเฉพาะตัวปกติ 2 ตัว
        assertEquals(bass.getSellPrice() + carp.getSellPrice(), earned);
        assertEquals(coinsBefore + earned, player.getCoins());

        // ตัวเรืองแสงยังอยู่ในกระเป๋า
        assertEquals(1, player.getInventory().getFishCount());
        assertTrue(player.getInventory().getFishes().get(0) == shinyCarp);
    }

    @Test
    void sellAllValueSkipsShiny() {
        Player player = new Player();
        Fish bass = addFish(player, "Bass", 1.0, false);
        Fish shinyTuna = addFish(player, "Tuna", 20.0, true);

        assertEquals(bass.getSellPrice(), player.getInventory().getSellAllValue());
        assertEquals(bass.getSellPrice() + shinyTuna.getSellPrice(), player.getInventory().getTotalValue());
        assertEquals(1, player.getInventory().getShinyCount());
    }

    @Test
    void shinyCanStillBeSoldOneByOne() {
        Player player = new Player();
        Fish shiny = addFish(player, "Carp", 2.0, true);
        int price = shiny.getSellPrice();

        // ขายทีละตัวได้ ราคาเท่าตัวปกติ
        assertEquals(price, shop.sellFish(player, shiny));
        assertEquals(0, player.getInventory().getFishCount());
        assertFalse(player.getInventory().getShinyCount() > 0);
    }
}
