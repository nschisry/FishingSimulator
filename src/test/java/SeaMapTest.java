import data.FishData;
import exception.NotEnoughCoinsException;
import exception.SeaLockedException;
import model.Bait;
import model.catchitem.Fish;
import model.FishCollection;
import model.Player;
import model.quest.Quest;
import model.map.GameMap;
import model.map.RiverMap;
import model.map.SeaMap;
import org.junit.jupiter.api.Test;
import system.FishingSystem;
import system.HotspotPlanner;
import system.QuestSystem;
import system.SaveManager;
import system.ShopSystem;
import system.WorldLayout;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * ทดสอบแผนที่ 2 แผนที่ (แม่น้ำ / ทะเล)
 * - ค่าตำแหน่งของแต่ละแผนที่ และการสร้างแผนที่จากรหัสในไฟล์เซฟ
 * - ตกปลาได้เฉพาะปลาของแผนที่ที่อยู่
 * - ซื้อตั๋วเรือ (เงินไม่พอ = NotEnoughCoinsException, ซื้อซ้ำไม่เสียเงิน)
 * - เซฟ / โหลดแผนที่
 * - จุดฟองน้ำในทะเลเหวี่ยงถึงทุกจุด
 * - ฐานข้อมูลปลา 40 ชนิด (แผนที่ละ 20, ระดับละ 4, เรียงราคา, ปลากลางคืน)
 * - รางวัลสมุดสะสมถึง 40 ชนิด และเควสจับปลาทะเลเฉพาะคนที่มีตั๋ว
 */
public class SeaMapTest {

    // =================================
    // ค่าของแผนที่
    // =================================

    @Test
    void riverMapUsesTheOldLayout() {
        GameMap river = new RiverMap();

        assertEquals("RIVER", river.getId());
        assertEquals(WorldLayout.WATER_Y, river.getWaterY());
        assertEquals(WorldLayout.getDockEnd(), river.getDockEnd());
        assertEquals(WorldLayout.getDockCenterX(), river.getDockCenterX());
        assertEquals("Old Whiskers", river.getBossName());
    }

    @Test
    void seaMapHasWideBeachAndLongPier() {
        GameMap sea = new SeaMap();

        assertEquals("SEA", sea.getId());
        assertEquals(760.0, sea.getWaterY());
        assertEquals(1180.0, sea.getDockEnd());          // ผิวน้ำ 760 + สะพาน 420
        assertTrue(sea.getDockEnd() - sea.getWaterY() > WorldLayout.DOCK_LENGTH);

        // น้ำลึกเริ่มที่ผิวน้ำ + 200
        assertFalse(sea.isDeepWater(950));
        assertTrue(sea.isDeepWater(970));

        // เรือจอดข้างปลายสะพาน และทะเลยังไม่มีบอส
        assertTrue(sea.getBoatX() > sea.getDockRight());
        assertTrue(Math.abs(sea.getBoatY() - sea.getDockEnd()) < 30);
        assertEquals("Kraken", sea.getBossName());   // บอสทะเล (เดิม null ก่อนมี Kraken)
    }

    @Test
    void createMapFromSaveCode() {
        assertTrue(GameMap.createMap("SEA") instanceof SeaMap);
        assertTrue(GameMap.createMap("RIVER") instanceof RiverMap);

        // เซฟเก่า (ไม่มีค่า) หรือรหัสแปลก ๆ = แม่น้ำ
        assertTrue(GameMap.createMap("") instanceof RiverMap);
        assertTrue(GameMap.createMap(null) instanceof RiverMap);
        assertTrue(GameMap.createMap("MOON") instanceof RiverMap);
    }

    // =================================
    // ปลาตรงแผนที่
    // =================================

    @Test
    void everyFishBelongsToExactlyOneMap() {
        GameMap river = new RiverMap();
        GameMap sea = new SeaMap();

        for (Fish fish : FishData.getAllFish()) {
            // canCatch ของสองแผนที่ต้องตอบตรงข้ามกันเสมอ (polymorphism)
            assertTrue(river.canCatch(fish.getName()) != sea.canCatch(fish.getName()));
        }

        assertTrue(river.canCatch("Bluegill"));
        assertTrue(sea.canCatch("Tuna"));
        assertFalse(river.canCatch("Ancient Leviathan"));
    }

    @Test
    void riverGivesOnlyRiverFishAndSeaGivesOnlySeaFish() {
        Bait legendary = new Bait("Legendary Bait", 100, 4);

        FishingSystem riverFishing = new FishingSystem(new Random(42));
        riverFishing.setMap(new RiverMap());

        FishingSystem seaFishing = new FishingSystem(new Random(42));
        seaFishing.setMap(new SeaMap());

        for (int i = 0; i < 5000; i++) {
            double distance = (i % 4) * 0.33;
            boolean night = (i % 2 == 0);

            Fish riverFish = riverFishing.catchFish(legendary, distance, night, false);
            assertFalse(FishData.isSeaFish(riverFish.getName()), riverFish.getName() + " ไม่ใช่ปลาแม่น้ำ");

            Fish seaFish = seaFishing.catchFish(legendary, distance, night, false);
            assertTrue(FishData.isSeaFish(seaFish.getName()), seaFish.getName() + " ไม่ใช่ปลาทะเล");
        }
    }

    @Test
    void withoutMapAllFishCanBeCaught() {
        // ไม่ตั้งแผนที่ (แบบเดิมก่อนมีทะเล) ได้ทั้งปลาแม่น้ำและปลาทะเล
        FishingSystem fishing = new FishingSystem(new Random(5));
        Bait premium = new Bait("Premium Bait", 45, 3);
        boolean gotRiver = false;
        boolean gotSea = false;

        for (int i = 0; i < 3000; i++) {
            Fish fish = fishing.catchFish(premium, 0.8, true, false);
            if (FishData.isSeaFish(fish.getName())) {
                gotSea = true;
            } else {
                gotRiver = true;
            }
        }
        assertTrue(gotRiver && gotSea);
    }

    // =================================
    // ฐานข้อมูลปลา 40 ชนิด
    // =================================

    @Test
    void twentyFishPerMapAndFourPerRarity() {
        String[] rarities = {"Common", "Uncommon", "Rare", "Epic", "Legendary"};
        boolean[] maps = {false, true};   // false = แม่น้ำ, true = ทะเล

        for (boolean sea : maps) {
            ArrayList<Fish> list = FishData.getFishOfMap(sea);
            assertEquals(20, list.size());

            for (String rarity : rarities) {
                int count = 0;
                for (Fish fish : list) {
                    if (fish.getRarity().equals(rarity)) {
                        count++;
                    }
                }
                assertEquals(4, count, rarity + (sea ? " (sea)" : " (river)"));
            }
        }
    }

    @Test
    void fishAreSortedByPriceInsideEachRarity() {
        ArrayList<Fish> all = FishData.getAllFish();

        for (int i = 1; i < all.size(); i++) {
            Fish before = all.get(i - 1);
            Fish after = all.get(i);
            boolean sameGroup = before.getRarity().equals(after.getRarity())
                    && FishData.isSeaFish(before.getName()) == FishData.isSeaFish(after.getName());

            if (sameGroup) {
                assertTrue(before.getBasePrice() <= after.getBasePrice(),
                        before.getName() + " ควรถูกกว่า " + after.getName());
            }
        }
    }

    @Test
    void chanceWeightsFollowPriceOrder() {
        // ในแต่ละระดับของแต่ละแผนที่ ตัวถูกสุด → แพงสุด = 40 / 30 / 20 / 10
        ArrayList<Fish> all = FishData.getAllFish();
        int[] expected = {40, 30, 20, 10};

        for (int i = 0; i < all.size(); i++) {
            assertEquals(expected[i % 4], FishData.getChanceWeight(all.get(i).getName()), all.get(i).getName());
        }
    }

    @Test
    void nightOnlyFishPerMap() {
        int riverNight = 0;
        int seaNight = 0;

        for (Fish fish : FishData.getAllFish()) {
            if (FishData.isNightOnly(fish.getName())) {
                if (FishData.isSeaFish(fish.getName())) {
                    seaNight++;
                } else {
                    riverNight++;
                }
            }
        }
        assertEquals(4, riverNight);
        assertEquals(5, seaNight);

        // ปลาไหลไฟฟ้า: Legendary แม่น้ำ กลางคืนเท่านั้น
        Fish eel = FishData.createFish("Electric Eel");
        assertEquals("Legendary", eel.getRarity());
        assertFalse(FishData.isSeaFish("Electric Eel"));
        assertTrue(FishData.isNightOnly("Electric Eel"));
    }

    @Test
    void seaNightFishNeverAppearInDaytime() {
        FishingSystem fishing = new FishingSystem(new Random(11));
        fishing.setMap(new SeaMap());
        Bait legendary = new Bait("Legendary Bait", 100, 4);
        boolean gotCoelacanthAtNight = false;

        for (int i = 0; i < 4000; i++) {
            Fish dayFish = fishing.catchFish(legendary, 1.0, false, false);
            assertFalse(FishData.isNightOnly(dayFish.getName()), dayFish.getName() + " ออกกลางวัน");

            Fish nightFish = fishing.catchFish(legendary, 1.0, true, false);
            if (nightFish.getName().equals("Coelacanth")) {
                gotCoelacanthAtNight = true;
            }
        }
        assertTrue(gotCoelacanthAtNight);
    }

    // =================================
    // ตั๋วเรือ
    // =================================

    /** ให้ผู้เล่นค้นพบปลาแม่น้ำ n ชนิด (บันทึกลงสมุดตรง ๆ ไม่รับเงินรางวัล เงินจึงไม่เปลี่ยน) */
    private void discoverRiverFish(Player player, int n) {
        ArrayList<Fish> riverFish = FishData.getFishOfMap(false);

        for (int i = 0; i < n; i++) {
            Fish fish = riverFish.get(i).copy();
            fish.setWeight(fish.getMinWeight());
            player.getCollection().record(fish);
        }
    }

    @Test
    void cannotBuyTicketWithoutEnoughCoins() {
        Player player = new Player();          // เริ่มเกม 500 coins
        discoverRiverFish(player, SeaMap.REQUIRED_SPECIES);   // ปลาครบแล้ว ขาดแค่เงิน
        ShopSystem shop = new ShopSystem();

        assertThrows(NotEnoughCoinsException.class, () -> shop.buySeaTicket(player));

        // เงินไม่ถูกหัก และยังไปทะเลไม่ได้
        assertEquals(500, player.getCoins());
        assertFalse(player.isSeaUnlocked());
    }

    @Test
    void ticketIsPaidOnlyOnce() throws SeaLockedException, NotEnoughCoinsException {
        Player player = new Player();
        player.addCoins(4500);                 // รวม 5,000 (ตั๋วราคา 5,000 พอดี)
        discoverRiverFish(player, SeaMap.REQUIRED_SPECIES);
        ShopSystem shop = new ShopSystem();

        assertTrue(shop.buySeaTicket(player));
        assertEquals(5000 - SeaMap.TICKET_PRICE, player.getCoins());
        assertTrue(player.isSeaUnlocked());

        // ซื้อซ้ำ = ไม่หักเงิน
        assertFalse(shop.buySeaTicket(player));
        assertEquals(5000 - SeaMap.TICKET_PRICE, player.getCoins());
    }

    // =================================
    // เซฟ / โหลด
    // =================================

    @Test
    void saveAndLoadMap() throws IOException {
        File file = File.createTempFile("fishing_sea", ".properties");
        file.deleteOnExit();

        Player player = new Player();
        player.setSeaUnlocked(true);
        player.setMapId(SeaMap.ID);

        SaveManager saveManager = new SaveManager(file);
        saveManager.save(player);
        Player loaded = saveManager.load();

        assertTrue(loaded.isSeaUnlocked());
        assertEquals("SEA", loaded.getMapId());
    }

    @Test
    void oldSaveStartsAtRiverWithoutTicket() throws IOException {
        File file = File.createTempFile("fishing_old", ".properties");
        file.deleteOnExit();

        // เซฟรุ่นก่อนมีทะเล ไม่มีบรรทัด seaTicket / map
        FileWriter writer = new FileWriter(file);
        try {
            writer.write("coins=900\n");
        } finally {
            writer.close();
        }

        Player loaded = new SaveManager(file).load();
        assertFalse(loaded.isSeaUnlocked());
        assertEquals("RIVER", loaded.getMapId());
        assertEquals(900, loaded.getCoins());
    }

    @Test
    void cannotBeAtSeaWithoutTicket() throws IOException {
        File file = File.createTempFile("fishing_cheat", ".properties");
        file.deleteOnExit();

        // แก้ไฟล์เซฟเองให้อยู่ทะเลแต่ไม่มีตั๋ว = กลับแม่น้ำ
        FileWriter writer = new FileWriter(file);
        try {
            writer.write("map=SEA\nseaTicket=false\n");
        } finally {
            writer.close();
        }

        Player loaded = new SaveManager(file).load();
        assertEquals("RIVER", loaded.getMapId());
    }

    // =================================
    // รางวัลสมุดสะสม / เควส
    // =================================

    @Test
    void collectionRewardsGoUpToFortySpecies() {
        FishCollection collection = new FishCollection();
        int total = 0;

        for (Fish template : FishData.getAllFish()) {
            Fish fish = template.copy();
            fish.setWeight(template.getMinWeight());
            collection.record(fish);
            total += collection.claimRewards();

            // ครบ 20 ชนิด (แม่น้ำครบ) รางวัลถัดไปคือ 25 ชนิด 500 coins
            if (collection.getDiscoveredCount() == 20) {
                assertEquals(25, collection.getNextMilestone());
                assertEquals(500, collection.getNextReward());
            }
        }

        // 100 + 250 + 500 + 1000 + 500 + 750 + 1000 + 2500 (ปรับสมดุลเงิน เดิมรวม 14,200)
        assertEquals(6600, total);
        assertEquals(40, collection.getDiscoveredCount());
        assertEquals(-1, collection.getNextMilestone());
    }

    @Test
    void speciesQuestsUseSeaFishOnlyAfterTicket() {
        // ยังไม่มีตั๋ว: รายชื่อปลาเควสมีแต่ปลาแม่น้ำ
        for (String name : QuestSystem.getSpeciesQuestFish(false)) {
            assertFalse(FishData.isSeaFish(name), name);
        }
        assertTrue(QuestSystem.getSpeciesQuestFish(true).contains("Tuna"));

        // สุ่มบอร์ดใหม่หลายรอบ ไม่มีเควสปลาทะเลเลย
        QuestSystem quests = new QuestSystem(new Random(3));
        for (int i = 0; i < 200; i++) {
            quests.loadSaveText("");
            for (Quest quest : quests.getQuests()) {
                if (quest.getType().equals("Species")) {
                    assertFalse(FishData.isSeaFish(quest.getParameter()), quest.getDescription());
                }
            }
        }
    }

    @Test
    void oldSeaFishQuestIsReplacedWithoutTicket() {
        // เซฟเก่ามีเควส "Catch 1 Tuna" (ตอนนั้น Tuna ยังอยู่แม่น้ำ) แต่ตอนนี้ Tuna เป็นปลาทะเล
        Player player = new Player();
        player.getQuests().loadSaveText("Species:Tuna:1:0;Night::3:0");
        for (Quest quest : player.getQuests().getQuests()) {
            assertFalse(quest.getParameter().equals("Tuna"));
        }

        // มีตั๋วแล้วโหลดได้ และบอกว่าเป็นปลาทะเล
        Player sailor = new Player();
        sailor.setSeaUnlocked(true);
        sailor.getQuests().loadSaveText("Species:Tuna:1:0;Night::3:0");
        assertEquals("Catch 1 Tuna (Sea)", sailor.getQuests().getQuest(0).getDescription());
    }

    @Test
    void autoTankShowsRarestThenMostExpensive() {
        // ปลาไหลไฟฟ้า (Legendary แม่น้ำ) ต้องมาก่อน Blue Marlin (Epic ทะเล) แม้อยู่คนละแผนที่
        Player player = new Player();
        String[] names = {"Sardine", "Blue Marlin", "Electric Eel", "Hammerhead Shark"};
        for (String name : names) {
            Fish fish = FishData.createFish(name);
            fish.setWeight(fish.getMinWeight());
            player.catchFish(fish);
        }

        ArrayList<String> shown = player.getTank().getShownFish(player.getCollection());
        assertEquals("Electric Eel", shown.get(0));
        assertEquals("Blue Marlin", shown.get(1));          // 435 แพงกว่า Hammerhead 400
        assertEquals("Hammerhead Shark", shown.get(2));
    }

    // =================================
    // จุดฟองน้ำในทะเล
    // =================================

    @Test
    void seaHotspotsAreInWaterAndReachable() {
        GameMap sea = new SeaMap();
        HotspotPlanner planner = new HotspotPlanner(new Random(42), sea);
        double radius = 40;
        int deepCount = 0;

        for (int i = 0; i < 1000; i++) {
            double[] spot = planner.randomSpot();
            double x = spot[0];
            double y = spot[1];

            // อยู่ในน้ำ ไม่ติดขอบโลก ไม่ทับสะพาน
            assertTrue(y - radius > sea.getWaterY());
            assertTrue(y + radius < sea.getWorldHeight());
            boolean besideDock = x + radius < sea.getDockLeft() || x - radius > sea.getDockRight();
            boolean belowDock = y - radius > sea.getDockEnd();
            assertTrue(besideDock || belowDock);

            // เหวี่ยงถึงด้วยเบ็ดที่ยังไม่อัปเกรด
            assertTrue(canCastTo(sea, x, y), "เหวี่ยงไม่ถึงจุด (" + x + ", " + y + ")");

            if (sea.isDeepWater(y)) {
                deepCount++;
            }
        }

        // ริมฝั่ง 60% น้ำลึก 40%
        assertTrue(deepCount > 330 && deepCount < 470);
    }

    // จำลองการเหวี่ยงแบบเดียวกับ HotspotPlannerTest แต่ใช้ตำแหน่งจากแผนที่
    private boolean canCastTo(GameMap map, double spotX, double spotY) {
        double waterY = map.getWaterY();

        if (castHits(map, spotX, waterY - 55, "DOWN", spotX, spotY)) {
            return true;
        }

        String[] directions = {"DOWN", "LEFT", "RIGHT"};
        for (double px = map.getDockLeft() + 14; px <= map.getDockRight() - 14; px += 4) {
            for (double py = waterY - 50; py <= map.getDockEnd() - 20; py += 5) {
                for (String direction : directions) {
                    if (castHits(map, px, py, direction, spotX, spotY)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private boolean castHits(GameMap map, double px, double py, String direction, double spotX, double spotY) {
        double waterY = map.getWaterY();

        for (int step = 0; step <= 100; step++) {
            double castDistance = 50 + (step / 100.0) * 220;
            double bobberX;
            double bobberY;

            if (direction.equals("DOWN")) {
                if (py + castDistance < waterY + 10) {
                    continue;
                }
                bobberX = px;
                bobberY = py + castDistance;
            } else {
                if (py < waterY - 70) {
                    continue;
                }
                bobberX = direction.equals("LEFT") ? px - castDistance : px + castDistance;
                bobberY = Math.max(waterY + 50, py + 20);
            }

            bobberX = Math.max(15, Math.min(map.getWorldWidth() - 15, bobberX));
            bobberY = Math.max(waterY + 20, Math.min(map.getWorldHeight() - 15, bobberY));

            double dx = bobberX - spotX;
            double dy = bobberY - spotY;
            if (Math.sqrt(dx * dx + dy * dy) <= 20) {
                return true;
            }
        }
        return false;
    }
}
