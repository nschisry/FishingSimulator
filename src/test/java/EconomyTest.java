import data.FishData;
import exception.NotEnoughCoinsException;
import exception.SeaLockedException;
import model.Bait;
import model.catchitem.CatchItem;
import model.catchitem.Fish;
import model.Player;
import model.equipment.Equipment;
import model.map.RiverMap;
import model.map.SeaMap;
import org.junit.jupiter.api.Test;
import system.FishingSystem;
import system.ShopSystem;

import java.util.ArrayList;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * ทดสอบการปรับสมดุลเงิน (24 พ.ย.)
 * - ราคาอัปเกรด / เหยื่อ / ตั๋วเรือใหม่
 * - ตั๋วเรือต้องค้นพบปลาครบ 15 ชนิดก่อน (SeaLockedException)
 */
public class EconomyTest {

    private final ShopSystem shop = new ShopSystem();

    /** ให้ผู้เล่นค้นพบปลาแม่น้ำ n ชนิด (บันทึกลงสมุดตรง ๆ ไม่รับเงินรางวัล เงินจึงไม่เปลี่ยน) */
    private void discoverRiverFish(Player player, int n) {
        ArrayList<Fish> riverFish = FishData.getFishOfMap(false);

        for (int i = 0; i < n; i++) {
            Fish fish = riverFish.get(i).copy();
            fish.setWeight(fish.getMinWeight());
            player.getCollection().record(fish);
        }
    }

    // =================================
    // ราคาใหม่
    // =================================

    /** รวมราคาอัปเกรดทุกเลเวลของอุปกรณ์ทั้ง 3 ชิ้น (Lv1 → Lv5) */
    private int totalUpgradeCost() {
        Player player = new Player();
        int total = 0;

        for (Equipment item : player.getEquipmentList()) {
            for (int level = 1; level < item.getMaxLevel(); level++) {
                item.setLevel(level);
                total += item.getUpgradeCost();
            }
        }
        return total;
    }

    @Test
    void upgradeCostsAddUpTo18150() {
        // ชิ้นละ 250 + 700 + 1600 + 3500 = 6,050 (เดิม 1,850)
        assertEquals(6050 * 3, totalUpgradeCost());
    }

    @Test
    void baitPricesAreHigher() {
        Player player = new Player();

        assertEquals(8, player.findBait("Basic Bait").getPrice());
        assertEquals(30, player.findBait("Quality Bait").getPrice());
        assertEquals(70, player.findBait("Premium Bait").getPrice());
        assertEquals(150, player.findBait("Legendary Bait").getPrice());
        assertEquals(0, player.findBait("Bare Hook").getPrice());
    }

    @Test
    void riverCollectionRewardsAreSmaller() {
        Player player = new Player();
        int startCoins = player.getCoins();
        int total = 0;

        // ปลาแม่น้ำครบ 20 ชนิด ได้รางวัล 4 ขั้นแรก
        for (Fish template : FishData.getFishOfMap(false)) {
            Fish fish = template.copy();
            fish.setWeight(template.getMinWeight());
            total += player.catchFish(fish);
        }

        // 100 + 250 + 500 + 1000 (เดิม 4,700)
        assertEquals(1850, total);
        assertEquals(20, player.getDiscoveredCount());
        assertTrue(player.getCoins() > startCoins);
    }

    @Test
    void allUpgradesNeedManyCatches() {
        // ตกปลาแม่น้ำด้วย Basic Bait เหวี่ยงไกลสุด 2,000 ครั้ง แล้วหาค่าเฉลี่ยราคาขาย
        FishingSystem fishing = new FishingSystem(new Random(42));
        fishing.setMap(new RiverMap());
        Bait bait = new Player().findBait("Basic Bait");

        int totalValue = 0;
        for (int i = 0; i < 2000; i++) {
            CatchItem item = fishing.catchSomething(bait, 1.0, false, false);
            totalValue += item.getSellPrice();
        }
        double average = totalValue / 2000.0;

        // อัปเกรดครบ 18,150 coins ต้องตกปลามากกว่า 100 ตัว (ราคาเดิม 5,550 ใช้แค่ ~40 ตัว)
        double catchesNeeded = totalUpgradeCost() / average;
        assertTrue(catchesNeeded > 100, "catches needed: " + catchesNeeded);
    }

    // =================================
    // ตั๋วเรือต้องค้นพบปลาครบก่อน
    // =================================

    @Test
    void ticketLockedUntilFifteenSpecies() {
        Player player = new Player();
        player.addCoins(10000);
        discoverRiverFish(player, SeaMap.REQUIRED_SPECIES - 1);   // 14 ชนิด ขาด 1
        int coins = player.getCoins();

        SeaLockedException e = assertThrows(SeaLockedException.class, () -> {
            shop.buySeaTicket(player);
        });

        // บอกว่าต้องกี่ชนิด มีกี่ชนิด และเงินไม่ถูกหัก
        assertEquals(15, e.getRequired());
        assertEquals(14, e.getHave());
        assertEquals(coins, player.getCoins());
        assertFalse(player.isSeaUnlocked());
    }

    @Test
    void speciesCheckedBeforeCoins() {
        Player player = new Player();          // 500 coins, ยังไม่ค้นพบปลา

        // ทั้งปลาไม่ครบและเงินไม่พอ → แจ้งเรื่องปลาก่อน
        assertThrows(SeaLockedException.class, () -> {
            shop.buySeaTicket(player);
        });
        assertEquals(500, player.getCoins());
    }

    @Test
    void ticketCostsFiveThousand() throws SeaLockedException, NotEnoughCoinsException {
        Player player = new Player();
        player.setCoins(5000);
        discoverRiverFish(player, SeaMap.REQUIRED_SPECIES);

        assertEquals(5000, SeaMap.TICKET_PRICE);
        assertTrue(shop.buySeaTicket(player));
        assertEquals(0, player.getCoins());
        assertTrue(player.isSeaUnlocked());
    }

    @Test
    void oldSaveWithTicketKeepsIt() throws SeaLockedException, NotEnoughCoinsException {
        // เซฟเก่าที่ซื้อตั๋วไปแล้ว (ตอนยังไม่มีเงื่อนไข 15 ชนิด) ยังไปทะเลได้ ไม่ต้องซื้อใหม่
        Player player = new Player();
        player.setSeaUnlocked(true);

        assertFalse(shop.buySeaTicket(player));
        assertEquals(500, player.getCoins());
        assertTrue(player.isSeaUnlocked());
    }
}
