import data.FishData;
import model.Bait;
import model.catchitem.CatchItem;
import model.catchitem.Fish;
import model.catchitem.JunkItem;
import model.Player;
import model.catchitem.TreasureChest;
import org.junit.jupiter.api.Test;
import system.CatchCelebration;
import system.FishingSystem;
import system.ReelStats;
import system.ReelingSystem;
import system.SaveManager;
import system.ShopSystem;

import java.io.File;
import java.io.IOException;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * ทดสอบ "ตกได้ของแปลก": ขยะ (รองเท้าบู๊ต กระป๋อง สาหร่าย) และหีบสมบัติ
 */
public class OddCatchTest {

    // =================================
    // โอกาสที่จะได้ของแปลก (ใช้ Random seed ผลจึงเหมือนเดิมทุกครั้ง)
    // =================================

    /** สุ่ม 20,000 ครั้งด้วย Basic Bait: ขยะประมาณ 8%, หีบประมาณ 2% */
    @Test
    void junkAndTreasureChanceWithBasicBait() {
        FishingSystem system = new FishingSystem(new Random(42));
        Bait basicBait = new Bait("Basic Bait", 5, 1);

        int junk = 0;
        int treasure = 0;
        int total = 20000;

        for (int i = 0; i < total; i++) {
            CatchItem item = system.catchSomething(basicBait, 0.5, false, false);

            if (item instanceof JunkItem) {
                junk++;
            } else if (item instanceof TreasureChest) {
                treasure++;
            }
        }

        double junkPercent = junk * 100.0 / total;
        double treasurePercent = treasure * 100.0 / total;

        assertTrue(junkPercent > 7 && junkPercent < 9, "junk " + junkPercent + "%");
        assertTrue(treasurePercent > 1.5 && treasurePercent < 2.5, "treasure " + treasurePercent + "%");
    }

    /** เหยื่อดีขึ้น ได้ขยะน้อยลง */
    @Test
    void betterBaitGivesLessJunk() {
        FishingSystem system = new FishingSystem(new Random(1));

        assertEquals(0.10, system.getJunkChance(0), 0.0001);   // Bare Hook
        assertEquals(0.08, system.getJunkChance(1), 0.0001);   // Basic
        assertEquals(0.03, system.getJunkChance(4), 0.0001);   // Legendary
        assertTrue(system.getJunkChance(4) < system.getJunkChance(0));
    }

    /** เหวี่ยงลงจุดฟองน้ำ ได้หีบบ่อยขึ้นประมาณ 2 เท่า */
    @Test
    void hotspotGivesMoreTreasure() {
        FishingSystem system = new FishingSystem(new Random(7));
        Bait basicBait = new Bait("Basic Bait", 5, 1);

        int normal = 0;
        int hotspot = 0;

        for (int i = 0; i < 20000; i++) {
            if (system.catchSomething(basicBait, 0.5, false, false) instanceof TreasureChest) {
                normal++;
            }
            if (system.catchSomething(basicBait, 0.5, false, true) instanceof TreasureChest) {
                hotspot++;
            }
        }

        assertTrue(hotspot > normal * 1.5, "normal " + normal + ", hotspot " + hotspot);
    }

    // =================================
    // การดึง: ขยะดึงง่ายกว่าปลา
    // =================================

    /** ขยะ: สายตึงช้ากว่าปลา Common, ดึงเร็วกว่า, ไม่พุ่งหนี */
    @Test
    void junkIsEasierToReelThanCommonFish() {
        JunkItem boot = new JunkItem(JunkItem.OLD_BOOT);
        Fish bass = FishData.createFish("Bass");

        assertTrue(boot.getTensionRate(1.0) < bass.getTensionRate(1.0));
        assertTrue(boot.getReelFactor() > bass.getReelFactor());
        assertEquals(0.0, boot.getRunDistance(), 0.0001);
        assertFalse(boot.isStruggling(2.0));
    }

    /** ReelingSystem รับ CatchItem ได้: ดึงรองเท้าบู๊ตขึ้นมาได้ด้วยอุปกรณ์เริ่มต้น */
    @Test
    void junkCanBeReeledIn() {
        ReelingSystem reeling = new ReelingSystem(new JunkItem(JunkItem.TIN_CAN), new ReelStats(), 1.0);

        // กดดึงค้างไว้ 30 วินาที (เฟรมละ 0.05 วินาที)
        for (int i = 0; i < 600; i++) {
            reeling.update(0.05, true);
        }

        assertEquals("CAUGHT", reeling.getState().toString());
    }

    // =================================
    // หีบสมบัติ
    // =================================

    /** หีบให้เหยื่อ ไม่ได้ให้เงิน */
    @Test
    void treasureGivesBaitNotCoins() {
        Player player = new Player();
        int coinsBefore = player.getCoins();
        int premiumBefore = player.findBait("Premium Bait").getQuantity();

        boolean opened = player.openTreasure(new TreasureChest("Premium Bait", 2));

        assertTrue(opened);
        assertEquals(premiumBefore + 2, player.findBait("Premium Bait").getQuantity());
        assertEquals(coinsBefore, player.getCoins());
        assertEquals(0, player.getInventory().getFishCount());
    }

    // =================================
    // กระเป๋าและร้านค้า
    // =================================

    /** ขยะเข้ากระเป๋า แต่ไม่ถูกบันทึกลงสมุดสะสมปลา */
    @Test
    void junkGoesToInventoryButNotCollection() {
        Player player = new Player();

        player.catchJunk(new JunkItem(JunkItem.OLD_BOOT));
        player.catchJunk(new JunkItem(JunkItem.SEAWEED));

        assertEquals(1, player.getInventory().getJunkCount(JunkItem.OLD_BOOT));
        assertEquals(1, player.getInventory().getJunkCount(JunkItem.SEAWEED));
        assertEquals(0, player.getInventory().getFishCount());
        assertEquals(0, player.getDiscoveredCount());
    }

    /** ขายขยะ: ได้เงินจากบู๊ต (3) + กระป๋อง (1) แต่สาหร่ายยังอยู่ */
    @Test
    void sellJunkKeepsSeaweed() {
        Player player = new Player();
        int coinsBefore = player.getCoins();

        player.catchJunk(new JunkItem(JunkItem.OLD_BOOT));
        player.catchJunk(new JunkItem(JunkItem.TIN_CAN));
        player.catchJunk(new JunkItem(JunkItem.SEAWEED));

        assertEquals(4, player.getInventory().getJunkSellValue());

        int earned = new ShopSystem().sellJunk(player);

        assertEquals(4, earned);
        assertEquals(coinsBefore + 4, player.getCoins());
        assertEquals(1, player.getInventory().getJunkItems().size());
        assertEquals(1, player.getInventory().getJunkCount(JunkItem.SEAWEED));
    }

    /** เอาสาหร่ายออก (ใช้ทำอาหารทีหลัง): มีไม่พอ = ไม่เอาออกเลย */
    @Test
    void removeJunkOnlyWhenEnough() {
        Player player = new Player();
        player.catchJunk(new JunkItem(JunkItem.SEAWEED));
        player.catchJunk(new JunkItem(JunkItem.SEAWEED));
        player.catchJunk(new JunkItem(JunkItem.TIN_CAN));

        assertFalse(player.getInventory().removeJunk(JunkItem.SEAWEED, 3));
        assertEquals(2, player.getInventory().getJunkCount(JunkItem.SEAWEED));

        assertTrue(player.getInventory().removeJunk(JunkItem.SEAWEED, 2));
        assertEquals(0, player.getInventory().getJunkCount(JunkItem.SEAWEED));
        assertEquals(1, player.getInventory().getJunkCount(JunkItem.TIN_CAN));
    }

    // =================================
    // แสดงผล และเซฟ
    // =================================

    /** polymorphism: ของแต่ละแบบบอกประเภทและจำนวนประกายของตัวเอง */
    @Test
    void eachItemTypeHasItsOwnRarityAndSparkles() {
        CatchItem junk = new JunkItem(JunkItem.TIN_CAN);
        CatchItem chest = new TreasureChest("Quality Bait", 3);

        assertEquals("Junk", junk.getRarity());
        assertEquals("Treasure", chest.getRarity());
        assertEquals(0, CatchCelebration.getSparkleCount(junk.getRarity()));
        assertEquals(24, CatchCelebration.getSparkleCount(chest.getRarity()));
        assertTrue(chest.getResultText().contains("3x Quality Bait"));
    }

    /** เซฟแล้วโหลด ขยะกลับมาครบ */
    @Test
    void junkIsSavedAndLoaded() throws IOException {
        File file = File.createTempFile("fishing_junk_test", ".properties");
        file.deleteOnExit();

        Player player = new Player();
        player.catchJunk(new JunkItem(JunkItem.OLD_BOOT));
        player.catchJunk(new JunkItem(JunkItem.SEAWEED));
        player.catchJunk(new JunkItem(JunkItem.SEAWEED));

        SaveManager saveManager = new SaveManager(file);
        saveManager.save(player);
        Player loaded = saveManager.load();

        assertEquals(1, loaded.getInventory().getJunkCount(JunkItem.OLD_BOOT));
        assertEquals(0, loaded.getInventory().getJunkCount(JunkItem.TIN_CAN));
        assertEquals(2, loaded.getInventory().getJunkCount(JunkItem.SEAWEED));
    }
}
