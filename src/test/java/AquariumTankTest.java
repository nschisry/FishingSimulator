import data.FishData;
import exception.FishNotDiscoveredException;
import model.AquariumTank;
import model.catchitem.Fish;
import model.FishCollection;
import model.Player;
import org.junit.jupiter.api.Test;
import system.SaveManager;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * ทดสอบตู้ปลาแบบผู้เล่นเลือกปลาโชว์เอง (AquariumTank)
 */
public class AquariumTankTest {

    /** สร้างผู้เล่นที่จับปลาตามรายชื่อได้แล้ว */
    private Player playerWith(String... names) {
        Player player = new Player();
        for (String name : names) {
            player.catchFish(FishData.createFish(name));
        }
        return player;
    }

    /** ชื่อปลาที่หายากที่สุด 3 ชนิดที่ค้นพบแล้ว (ระดับสูงก่อน แล้วราคาแพงก่อน) */
    private ArrayList<String> oldAutoChoice(FishCollection collection) {
        // ระดับสูงก่อน ในระดับเดียวกันราคาแพงก่อน (ตั้งแต่มีปลาทะเล รายการ FishData แยกแม่น้ำ/ทะเล
        // จึงไล่จากท้ายรายการไม่ได้แล้ว)
        String[] rarities = {"Legendary", "Epic", "Rare", "Uncommon", "Common"};
        ArrayList<String> shown = new ArrayList<>();

        for (String rarity : rarities) {
            for (int price = 5000; price >= 0 && shown.size() < 3; price--) {
                for (Fish fish : FishData.getAllFish()) {
                    boolean match = fish.getRarity().equals(rarity) && fish.getBasePrice() == price;
                    if (match && collection.hasDiscovered(fish.getName()) && shown.size() < 3) {
                        shown.add(fish.getName());
                    }
                }
            }
        }
        return shown;
    }

    /** ยังไม่เลือกเลย = โชว์เหมือนระบบเดิมทุกอย่าง */
    @Test
    void emptyTankWorksLikeOldAutoMode() {
        Player player = playerWith("Bass", "Carp", "Salmon", "Tuna", "Golden Koi");
        FishCollection collection = player.getCollection();

        assertEquals(oldAutoChoice(collection), player.getTank().getShownFish(collection));
        assertTrue(player.getTank().isAuto(0));
    }

    /** เลือก 1 ช่อง: ช่องนั้นเป็นปลาที่เลือก ช่องอื่นเติมอัตโนมัติ และไม่ซ้ำกัน */
    @Test
    void chosenSlotStaysAndOthersAreAuto() throws FishNotDiscoveredException {
        Player player = playerWith("Bass", "Carp", "Salmon", "Tuna", "Golden Koi");
        FishCollection collection = player.getCollection();
        AquariumTank tank = player.getTank();

        String rarest = oldAutoChoice(collection).get(0);

        // เลือกปลาธรรมดาใส่ช่อง 2 และเลือกตัวหายากสุดใส่ช่อง 3
        tank.setSlot(1, "Bass", collection);
        tank.setSlot(2, rarest, collection);

        String[] shown = tank.getSlotFish(collection);

        assertEquals("Bass", shown[1]);
        assertEquals(rarest, shown[2]);
        // ช่อง 1 อัตโนมัติ: ต้องไม่ใช่ตัวที่อยู่ในตู้แล้ว
        assertFalse(shown[0].equals("Bass") || shown[0].equals(rarest));
        assertEquals(oldAutoChoice(collection).get(1), shown[0]);
    }

    /** เลือกปลาที่อยู่ช่องอื่นแล้ว = ย้ายช่อง (ช่องเก่ากลับเป็นอัตโนมัติ) */
    @Test
    void choosingSameFishMovesIt() throws FishNotDiscoveredException {
        Player player = playerWith("Bass", "Carp", "Salmon");
        AquariumTank tank = player.getTank();

        tank.setSlot(0, "Carp", player.getCollection());
        tank.setSlot(2, "Carp", player.getCollection());

        assertTrue(tank.isAuto(0));
        assertEquals("Carp", tank.getSlot(2));
    }

    /** CLEAR ช่องเดียว และปุ่ม AUTO ล้างทุกช่อง */
    @Test
    void clearSlotAndResetAuto() throws FishNotDiscoveredException {
        Player player = playerWith("Bass", "Carp", "Salmon");
        AquariumTank tank = player.getTank();

        tank.setSlot(0, "Bass", player.getCollection());
        tank.setSlot(1, "Carp", player.getCollection());

        tank.clearSlot(0);
        assertTrue(tank.isAuto(0));
        assertFalse(tank.isAuto(1));

        tank.resetAuto();
        assertTrue(tank.isAuto(0) && tank.isAuto(1) && tank.isAuto(2));
    }

    /** ค้นพบไม่ถึง 3 ชนิด: ช่องที่เหลือว่าง (null) */
    @Test
    void fewerThanThreeDiscovered() {
        Player player = playerWith("Bass");
        String[] shown = player.getTank().getSlotFish(player.getCollection());

        assertEquals("Bass", shown[0]);
        assertEquals(null, shown[1]);
        assertEquals(1, player.getTank().getShownFish(player.getCollection()).size());
    }

    /** เลือกปลาที่ยังไม่ค้นพบ = exception และตู้ไม่เปลี่ยน */
    @Test
    void undiscoveredFishThrowsException() {
        Player player = playerWith("Bass");

        FishNotDiscoveredException e = assertThrows(FishNotDiscoveredException.class,
                () -> player.getTank().setSlot(0, "Golden Koi", player.getCollection()));

        assertEquals("Golden Koi", e.getFishName());
        assertTrue(player.getTank().isAuto(0));
    }

    /** เซฟแล้วโหลด: ช่องที่เลือกกลับมาครบ ช่องอัตโนมัติยังเป็นอัตโนมัติ */
    @Test
    void tankIsSavedAndLoaded() throws IOException, FishNotDiscoveredException {
        File file = File.createTempFile("fishing_tank_test", ".properties");
        file.deleteOnExit();

        Player player = playerWith("Bass", "Carp", "Salmon");
        player.getTank().setSlot(0, "Carp", player.getCollection());
        player.getTank().setSlot(2, "Bass", player.getCollection());

        SaveManager saveManager = new SaveManager(file);
        saveManager.save(player);
        Player loaded = saveManager.load();

        assertEquals("Carp", loaded.getTank().getSlot(0));
        assertTrue(loaded.getTank().isAuto(1));
        assertEquals("Bass", loaded.getTank().getSlot(2));
    }

    /** เซฟเก่า (ไม่มีบรรทัด tank) และเซฟที่มีปลายังไม่ค้นพบ = ช่องนั้นเป็นอัตโนมัติ */
    @Test
    void oldOrBrokenSaveUsesAuto() throws IOException {
        File file = File.createTempFile("fishing_tank_old", ".properties");
        file.deleteOnExit();

        FileWriter writer = new FileWriter(file);
        try {
            writer.write("coins=100\n");
            writer.write("collection=Bass:1:1.0\n");
            writer.write("tank=Golden Koi;Bass;\n");
        } finally {
            writer.close();
        }

        Player loaded = new SaveManager(file).load();

        assertTrue(loaded.getTank().isAuto(0));      // Golden Koi ยังไม่ค้นพบ = ข้าม
        assertEquals("Bass", loaded.getTank().getSlot(1));
        assertTrue(loaded.getTank().isAuto(2));
    }
}
