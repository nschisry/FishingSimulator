import data.FishData;
import model.catchitem.Fish;
import model.Player;
import org.junit.jupiter.api.Test;
import system.SaveManager;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * ทดสอบการบันทึกและโหลดเกม
 */
public class SaveManagerTest {

    @Test
    void savedGameLoadsBackTheSame() throws IOException {
        File file = File.createTempFile("fishing_test", ".properties");
        file.deleteOnExit();

        Player player = new Player();
        player.addCoins(250);
        player.findBait("Premium Bait").addQuantity(3);
        player.getReel().setLevel(4);
        player.getClock().setTime(3, 21.5);

        Fish fish = FishData.createFish("Mahi-Mahi");
        fish.setWeight(12.5);
        player.catchFish(fish);

        SaveManager saveManager = new SaveManager(file);
        saveManager.save(player);

        Player loaded = saveManager.load();

        assertEquals(750, loaded.getCoins());
        assertEquals(3, loaded.findBait("Premium Bait").getQuantity());
        assertEquals(4, loaded.getReel().getLevel());
        assertEquals(1, loaded.getInventory().getFishCount());
        assertEquals("Mahi-Mahi", loaded.getInventory().getFishes().get(0).getName());
        assertEquals(12.5, loaded.getInventory().getFishes().get(0).getWeight(), 0.001);
        assertTrue(loaded.hasDiscovered("Mahi-Mahi"));
        assertEquals(3, loaded.getClock().getDay());
        assertEquals(21.5, loaded.getClock().getHour(), 0.001);
    }

    @Test
    void deleteSaveRemovesTheFile() throws IOException {
        File file = File.createTempFile("fishing_test", ".properties");
        SaveManager saveManager = new SaveManager(file);

        saveManager.save(new Player());
        assertTrue(saveManager.hasSave());

        saveManager.deleteSave();
        assertFalse(saveManager.hasSave());
    }

    @Test
    void shinyFishIsSavedAndLoaded() throws IOException {
        File file = File.createTempFile("fishing_test", ".properties");
        file.deleteOnExit();

        Player player = new Player();

        Fish shiny = FishData.createFish("Tuna");
        shiny.setWeight(20.0);
        shiny.setShiny(true);
        player.catchFish(shiny);

        Fish normal = FishData.createFish("Bass");
        normal.setWeight(2.0);
        player.catchFish(normal);

        SaveManager saveManager = new SaveManager(file);
        saveManager.save(player);
        Player loaded = saveManager.load();

        // Inventory: ตัวแรกเรืองแสง ตัวที่สองปกติ
        assertTrue(loaded.getInventory().getFishes().get(0).isShiny());
        assertFalse(loaded.getInventory().getFishes().get(1).isShiny());

        // สมุดสะสม: จำได้ว่าเคยได้ Tuna เรืองแสง
        assertTrue(loaded.getCollection().hasShiny("Tuna"));
        assertFalse(loaded.getCollection().hasShiny("Bass"));
    }

    @Test
    void oldSaveWithoutShinyStillLoads() throws IOException {
        File file = File.createTempFile("fishing_test", ".properties");
        file.deleteOnExit();

        // ไฟล์เซฟแบบเก่า (ยังไม่มีข้อมูลตัวเรืองแสง)
        FileWriter writer = new FileWriter(file);
        try {
            writer.write("coins=100\n");
            writer.write("inventory=Carp:3.5\n");
            writer.write("collection=Carp:1:3.5\n");
        } finally {
            writer.close();
        }

        Player loaded = new SaveManager(file).load();

        assertEquals(1, loaded.getInventory().getFishCount());
        assertFalse(loaded.getInventory().getFishes().get(0).isShiny());
        assertFalse(loaded.getCollection().hasShiny("Carp"));
    }

    /** เซฟเก่ามี "Golden Fish" (ก่อนเปลี่ยนชื่อ) → โหลดแล้วเป็น "Golden Mahseer" ทุกที่ ราคาขายเท่าเดิม */
    @Test
    void oldGoldenFishBecomesGoldenMahseer() throws IOException {
        File file = File.createTempFile("fishing_test", ".properties");
        file.deleteOnExit();

        FileWriter writer = new FileWriter(file);
        try {
            writer.write("inventory=Golden Fish:3.0:shiny;Carp:2.0\n");
            writer.write("collection=Golden Fish:2:1.75;Carp:1:2.0\n");
            writer.write("shiny=Golden Fish\n");
            writer.write("tank=Golden Fish;;\n");
        } finally {
            writer.close();
        }

        Player loaded = new SaveManager(file).load();

        // กระเป๋า: ชื่อใหม่ น้ำหนักเทียบสัดส่วน (3.0 = หนักสุดของเดิม → 40.0 = หนักสุดของใหม่)
        Fish mahseer = loaded.getInventory().getFishes().get(0);
        assertEquals("Golden Mahseer", mahseer.getName());
        assertEquals(40.0, mahseer.getWeight(), 0.001);
        assertTrue(mahseer.isShiny());
        assertEquals(910, mahseer.getSellPrice());   // 700 × (0.7 + 0.6 × 1.0) เท่าราคาเดิม

        // สมุดสะสม: 1.75 kg = กึ่งกลางช่วงเดิม → 22.5 kg กึ่งกลางช่วงใหม่
        assertTrue(loaded.getCollection().hasDiscovered("Golden Mahseer"));
        assertFalse(loaded.getCollection().hasDiscovered("Golden Fish"));
        assertEquals(2, loaded.getCollection().getCaughtCount("Golden Mahseer"));
        assertEquals(22.5, loaded.getCollection().getBestWeight("Golden Mahseer"), 0.001);
        assertTrue(loaded.getCollection().hasShiny("Golden Mahseer"));

        // ตู้ปลา และปลาที่ไม่ได้เปลี่ยนชื่อยังเหมือนเดิม
        assertEquals("Golden Mahseer", loaded.getTank().getSlot(0));
        assertEquals(2.0, loaded.getInventory().getFishes().get(1).getWeight(), 0.001);
        assertEquals(null, FishData.createFish("Golden Fish"));
    }
}
