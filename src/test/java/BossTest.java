import data.BossData;
import data.FishData;
import exception.FishNotDiscoveredException;
import model.catchitem.BossFish;
import model.catchitem.Fish;
import model.FishCollection;
import model.catchitem.OldWhiskers;
import model.Player;
import model.equipment.Equipment;
import model.quest.CatchRarityQuest;
import model.quest.Quest;
import org.junit.jupiter.api.Test;
import system.BossSpawner;
import system.CatchCelebration;
import system.FishingSystem;
import system.ReelState;
import system.ReelingSystem;
import system.SaveManager;

import java.io.File;
import java.io.IOException;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * ทดสอบปลาบอส Old Whiskers (BossFish, BossData, BossSpawner) และรางวัลที่ไม่ใช่เงิน
 */
public class BossTest {

    // =================================
    // ตัวช่วย
    // =================================

    /** ผู้เล่นที่อัปเกรดอุปกรณ์ทุกชิ้นถึงเลเวลที่กำหนด */
    private Player playerWithGear(int level) {
        Player player = new Player();
        for (Equipment equipment : player.getEquipmentList()) {
            equipment.setLevel(level);
        }
        return player;
    }

    /**
     * ลองดึงบอส 200 รอบแบบคนเล่นเก่ง: ปล่อยสายตอนบอสพุ่ง หรือสายตึงเกิน 85%
     * แล้วดึงต่อเมื่อสายหย่อนต่ำกว่า 35%
     *
     * @return จับได้กี่รอบ
     */
    private int skilledCatches(int gearLevel) {
        Random random = new Random(5);
        FishingSystem fishingSystem = new FishingSystem(random);
        int caught = 0;

        for (int round = 0; round < 200; round++) {
            Player player = playerWithGear(gearLevel);
            BossFish boss = fishingSystem.catchBoss(OldWhiskers.NAME);
            double castRatio = 0.3 + random.nextDouble() * 0.6;

            ReelingSystem reeling = new ReelingSystem(boss, player.getReelStats(), castRatio);
            boolean pulling = true;
            double time = 0;

            while (reeling.getState() == ReelState.REELING && time < 400) {
                double tension = reeling.getTensionPercent();

                if (reeling.isFishStruggling() || tension > 85) {
                    pulling = false;
                } else if (tension < 35) {
                    pulling = true;
                }

                reeling.update(1 / 60.0, pulling);
                time += 1 / 60.0;
            }

            if (reeling.getState() == ReelState.CAUGHT) {
                caught++;
            }
        }
        return caught;
    }

    // =================================
    // ตัวบอส
    // =================================

    /** Old Whiskers เป็นทั้ง Fish และ BossFish ระดับ Mythic ขายไม่ได้ และไม่อยู่ในปลาปกติ 20 ชนิด */
    @Test
    void oldWhiskersIsMythicBossFish() {
        BossFish boss = BossData.createBoss(OldWhiskers.NAME);

        assertTrue(boss instanceof Fish);
        assertEquals("Mythic", boss.getRarity());
        assertEquals(0, boss.getSellPrice());
        assertTrue(BossData.isBoss(OldWhiskers.NAME));
        assertFalse(BossData.isBoss("Golden Koi"));
        assertEquals(null, FishData.createFish(OldWhiskers.NAME));
        assertEquals(null, BossData.createBoss("Nemo"));
    }

    /** พุ่งหนีเป็นจังหวะ: ทุก 6 วิ พุ่ง 1.5 วิ ระหว่างพุ่งสายตึงเร็ว 2 เท่าและลากทุ่นกลับ */
    @Test
    void bossDashesOnRhythm() {
        BossFish boss = new OldWhiskers();

        assertFalse(boss.isStruggling(1.0));
        assertTrue(boss.isStruggling(5.0));
        assertFalse(boss.isStruggling(7.0));
        assertTrue(boss.isStruggling(11.0));

        assertEquals(boss.getTensionRate(1.0) * 2, boss.getTensionRate(5.0), 0.001);
        assertEquals(0, boss.getPullBackSpeed(1.0), 0.001);
        assertTrue(boss.getPullBackSpeed(5.0) > 0);

        // ปลาปกติไม่ลากทุ่นกลับ (ค่าเริ่มต้นใน CatchItem)
        assertEquals(0, FishData.createFish("Bass").getPullBackSpeed(5.0), 0.001);
    }

    /** ดึงยากกว่าปลาปกติชัดเจน: ต้านรอกมากกว่า Legendary และหนีเร็วกว่า */
    @Test
    void bossIsHarderThanLegendary() {
        BossFish boss = new OldWhiskers();
        Fish legendary = FishData.createFish("Ancient Leviathan");

        assertTrue(boss.getReelFactor() < legendary.getReelFactor());
        assertTrue(boss.getRunDistance() > legendary.getRunDistance());
    }

    /** ต้องอัปเกรดอุปกรณ์: Lv1-2 จับไม่ได้เลย, Lv3 ได้บ้าง, Lv5 ได้ทุกครั้ง (คนเล่นเก่ง) */
    @Test
    void needUpgradedGearToWin() {
        assertEquals(0, skilledCatches(1));
        assertEquals(0, skilledCatches(2));

        int level3 = skilledCatches(3);
        assertTrue(level3 > 0 && level3 < 200, "Lv3 should be possible but not certain: " + level3);

        assertEquals(200, skilledCatches(5));
    }

    /** น้ำหนักสุ่มอยู่ในช่วง 60-180 kg */
    @Test
    void bossWeightInRange() {
        FishingSystem fishingSystem = new FishingSystem(new Random(3));

        for (int i = 0; i < 100; i++) {
            BossFish boss = fishingSystem.catchBoss(OldWhiskers.NAME);
            assertTrue(boss.getWeight() >= 60 && boss.getWeight() <= 180);
        }
    }

    // =================================
    // การโผล่ของเงาบอส
    // =================================

    /** ไม่โผล่ตอนกลางวัน หรือกลางคืนที่ไม่มีฝน (Demo บังคับแล้วก็ยังต้องเข้าเงื่อนไข) */
    @Test
    void shadowOnlyOnRainyNights() {
        BossSpawner spawner = new BossSpawner(new OldWhiskers(), new Random(1));
        spawner.setGuaranteed(true);

        for (int i = 0; i < 600; i++) {
            assertFalse(spawner.update(0.1, false, true, 1));   // กลางวันฝนตก
            assertFalse(spawner.update(0.1, true, false, 1));   // กลางคืนไม่มีฝน
        }

        // กลางคืนฝนตก: ต้องตกต่อเนื่อง 8 วิก่อน แล้วโผล่ (Demo = แน่นอน)
        boolean appeared = false;
        double waited = 0;
        while (!appeared && waited < 20) {
            appeared = spawner.update(0.1, true, true, 1);
            waited += 0.1;
        }
        assertTrue(appeared);
        assertTrue(waited >= BossSpawner.CONDITION_DELAY - 0.01);
    }

    /** คืนละไม่เกิน 1 ครั้ง คืนใหม่สุ่มได้อีก */
    @Test
    void shadowAtMostOncePerNight() {
        BossSpawner spawner = new BossSpawner(new OldWhiskers(), new Random(1));
        spawner.setGuaranteed(true);

        int appearTonight = 0;
        for (int i = 0; i < 2000; i++) {
            if (spawner.update(0.1, true, true, 5)) {
                appearTonight++;
            }
        }
        assertEquals(1, appearTonight);

        // คืนต่อไป (ไม่มี Demo แล้ว) สุ่มได้อีก 1 ครั้งเท่านั้น
        int nextNight = 0;
        for (int i = 0; i < 2000; i++) {
            if (spawner.update(0.1, true, true, 6)) {
                nextNight++;
            }
        }
        assertTrue(nextNight <= 1);
    }

    /**
     * จำลองหลายคืน แต่ละคืนเล่นจริงนานพอ (ฝนตกทั้งคืน) แล้วนับว่าเงาโผล่กี่คืน
     */
    private int nightsWithShadow(BossSpawner spawner, int nights) {
        int appeared = 0;

        for (int night = 1; night <= nights; night++) {
            // 1 คืน = 250 วินาทีจริง (นานกว่า ROLL_COOLDOWN จึงสุ่มได้ทุกคืน)
            for (int i = 0; i < 2500; i++) {
                if (spawner.update(0.1, true, true, night)) {
                    appeared++;
                }
            }
        }
        return appeared;
    }

    /** โอกาสต่อคืน: ยังไม่เคยจับ ~40%, เคยจับแล้ว ~10% และเลขคืนนับข้ามเที่ยงคืนเป็นคืนเดียวกัน */
    @Test
    void appearChanceFirstAndRepeat() {
        BossSpawner firstTime = new BossSpawner(new OldWhiskers(), new Random(42));
        int first = nightsWithShadow(firstTime, 1000);
        assertTrue(first > 350 && first < 450, "first " + first);

        BossSpawner caught = new BossSpawner(new OldWhiskers(), new Random(42));
        caught.setCaughtBefore(true);
        int repeat = nightsWithShadow(caught, 1000);
        assertTrue(repeat > 70 && repeat < 130, "repeat " + repeat);

        assertEquals(3, BossSpawner.getNightNumber(3, 21.0));
        assertEquals(3, BossSpawner.getNightNumber(4, 2.5));
    }

    /**
     * กันโกง: นอนที่กองไฟวนข้ามคืนทุก 12 วินาทีตอนฝนตก (คืนใหม่ทุกรอบ)
     * เล่นจริง 1 ชั่วโมง ต้องสุ่มได้ไม่เกิน 1 ครั้งต่อ 4 นาที (ไม่เกิน 15 ครั้ง)
     */
    @Test
    void sleepingThroughNightsCannotSpamRolls() {
        BossSpawner spawner = new BossSpawner(new OldWhiskers(), new Random(7));
        int night = 1;
        double sinceSleep = 0;

        for (int i = 0; i < 36000; i++) {        // 3600 วินาที (dt 0.1)
            spawner.update(0.1, true, true, night);

            sinceSleep += 0.1;
            if (sinceSleep >= 12) {
                night++;                          // นอนแล้วพักวนกลับมาเป็นคืนใหม่
                sinceSleep = 0;
            }
        }

        assertTrue(spawner.getRollCount() <= 15, "rolls " + spawner.getRollCount());
        assertTrue(spawner.getRollCount() >= 14);  // เล่นตามปกติก็ยังได้สุ่มตามรอบ
    }

    /** หลังสุ่มแล้ว คืนใหม่ที่มาเร็วเกินไปต้องรอ cooldown ก่อน แต่ยังสุ่มได้ในคืนนั้นเมื่อครบเวลา */
    @Test
    void cooldownBetweenRolls() {
        BossSpawner spawner = new BossSpawner(new OldWhiskers(), new Random(1));

        for (int i = 0; i < 100; i++) {
            spawner.update(0.1, true, true, 1);  // คืนที่ 1: สุ่มครั้งแรกหลัง 8 วิ
        }
        assertEquals(1, spawner.getRollCount());

        // คืนที่ 2 มาถึงเร็ว (ผ่านไปแค่ ~10 วิ) → ยังไม่สุ่ม
        for (int i = 0; i < 1000; i++) {
            spawner.update(0.1, true, true, 2);
        }
        assertEquals(1, spawner.getRollCount());

        // อยู่คืนเดิมต่อจนครบ 240 วิ → สุ่มได้
        for (int i = 0; i < 2000; i++) {
            spawner.update(0.1, true, true, 2);
        }
        assertEquals(2, spawner.getRollCount());
    }

    // =================================
    // รางวัล (ไม่ใช่เงิน)
    // =================================

    /** จับบอส: ลงสมุดสะสม ไม่เข้ากระเป๋า ไม่ได้เงิน และไม่นับในรางวัลค้นพบ 5/10/15/20 ชนิด */
    @Test
    void bossGoesToCollectionNotMoney() {
        Player player = new Player();
        for (String name : new String[]{"Bluegill", "Bass", "Carp", "Salmon"}) {
            player.catchFish(FishData.createFish(name));
        }
        int coins = player.getCoins();

        assertTrue(player.catchBoss(new OldWhiskers()));     // ครั้งแรก
        assertFalse(player.catchBoss(new OldWhiskers()));    // ครั้งที่สอง

        FishCollection collection = player.getCollection();
        assertTrue(collection.hasDiscovered(OldWhiskers.NAME));
        assertEquals(2, collection.getCaughtCount(OldWhiskers.NAME));
        assertEquals(4, collection.getDiscoveredCount());    // ไม่นับบอส
        assertEquals(1, collection.getBossCount());
        assertEquals(4, player.getInventory().getFishes().size());   // บอสไม่เข้ากระเป๋า
        assertEquals(coins, player.getCoins());

        // ปลาชนิดที่ 5 ได้รางวัลค้นพบ 100 ตามปกติ (บอสไม่ได้ทำให้ได้ก่อนเวลา)
        assertEquals(100, player.catchFish(FishData.createFish("Trout")));
    }

    /** ใส่ตู้ได้ (และโหมด Auto เลือกบอสก่อน), เซฟ/โหลดแล้วบอสยังอยู่ */
    @Test
    void bossInTankAndSave() throws FishNotDiscoveredException, IOException {
        Player player = new Player();
        player.catchFish(FishData.createFish("Golden Koi"));
        player.catchBoss(new OldWhiskers());

        // Auto: บอสหายากที่สุด อยู่ช่องแรก
        assertEquals(OldWhiskers.NAME, player.getTank().getShownFish(player.getCollection()).get(0));

        player.getTank().setSlot(2, OldWhiskers.NAME, player.getCollection());

        File file = File.createTempFile("boss_test", ".properties");
        file.deleteOnExit();
        SaveManager saveManager = new SaveManager(file);
        saveManager.save(player);
        Player loaded = saveManager.load();

        assertTrue(loaded.getCollection().hasDiscovered(OldWhiskers.NAME));
        assertEquals(1, loaded.getCollection().getBossCount());
        assertEquals(OldWhiskers.NAME, loaded.getTank().getSlot(2));
        assertEquals(1, loaded.getCollection().getDiscoveredCount());
    }

    /** บอสนับในเควส "Epic+" และมีประกายมากที่สุดตอนชู */
    @Test
    void bossCountsForEpicQuestAndHasMostSparkles() {
        Quest quest = new CatchRarityQuest("Epic", 1);
        assertTrue(quest.matches(new OldWhiskers(), true, false));

        assertTrue(CatchCelebration.getSparkleCount("Mythic")
                > CatchCelebration.getSparkleCount("Legendary"));
    }
}
