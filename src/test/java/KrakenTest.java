import data.BossData;
import exception.FishNotDiscoveredException;
import model.catchitem.BossFish;
import model.catchitem.Fish;
import model.catchitem.Kraken;
import model.catchitem.OldWhiskers;
import model.Player;
import model.map.RiverMap;
import model.map.SeaMap;
import model.quest.CatchRarityQuest;
import org.junit.jupiter.api.Test;
import system.BossSpawner;
import system.FishingSystem;
import system.ReelState;
import system.ReelingSystem;
import system.SaveManager;
import system.Weather;

import java.io.File;
import java.io.IOException;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * ทดสอบบอสทะเล Kraken
 */
public class KrakenTest {

    // =================================
    // ตัวช่วย
    // =================================

    /**
     * ลองดึงบอส 200 รอบแบบคนเล่นเก่ง (ปล่อยสายตอนบอสพุ่ง หรือตึงเกิน 85% ดึงต่อเมื่อต่ำกว่า 35%)
     * อุปกรณ์แยกเลเวลได้ทีละชิ้น
     *
     * @return จับได้กี่รอบ
     */
    private int skilledCatches(String bossName, int rodLevel, int reelLevel, int lineLevel) {
        Random random = new Random(5);
        FishingSystem fishingSystem = new FishingSystem(random);
        int caught = 0;

        for (int round = 0; round < 200; round++) {
            Player player = new Player();
            player.getEquipmentList().get(0).setLevel(rodLevel);    // คันเบ็ด
            player.getEquipmentList().get(1).setLevel(reelLevel);   // รอก
            player.getEquipmentList().get(2).setLevel(lineLevel);   // สาย

            BossFish boss = fishingSystem.catchBoss(bossName);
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

    /** Kraken เป็นบอสของแผนที่ทะเล (แม่น้ำยังเป็น Old Whiskers) ระดับ Mythic ขายไม่ได้ */
    @Test
    void krakenIsTheSeaBoss() {
        BossFish kraken = BossData.createBoss(Kraken.NAME);

        assertTrue(kraken instanceof Fish);
        assertEquals("Mythic", kraken.getRarity());
        assertEquals(0, kraken.getSellPrice());

        assertEquals(Kraken.NAME, new SeaMap().getBossName());
        assertEquals(OldWhiskers.NAME, new RiverMap().getBossName());
        assertEquals(2, BossData.getAllBosses().size());
    }

    /**
     * Kraken โผล่ตอนกลางคืนที่มีพายุ หรือตอนหมอก (กลางวันก็ได้)
     * Old Whiskers โผล่ตอนกลางคืนที่ฝนตก (พายุนับเป็นฝน) — Polymorphism ของ canAppear
     */
    @Test
    void appearsInStormyNightOrFog() {
        BossFish kraken = new Kraken();
        BossFish oldWhiskers = new OldWhiskers();

        assertTrue(kraken.canAppear(true, Weather.STORM));
        assertTrue(kraken.canAppear(false, Weather.FOG));
        assertTrue(kraken.canAppear(true, Weather.FOG));
        assertFalse(kraken.canAppear(true, Weather.CLEAR));    // คืนฟ้าใส (เดิมโผล่ได้)
        assertFalse(kraken.canAppear(true, Weather.RAIN));     // ฝนธรรมดา
        assertFalse(kraken.canAppear(false, Weather.STORM));   // พายุกลางวัน

        assertTrue(oldWhiskers.canAppear(true, Weather.RAIN));
        assertTrue(oldWhiskers.canAppear(true, Weather.STORM));
        assertFalse(oldWhiskers.canAppear(true, Weather.FOG));
        assertFalse(oldWhiskers.canAppear(true, Weather.CLEAR));
    }

    /** คำใบ้ในสมุดสะสมต้องตรงกับเงื่อนไขโผล่ (พายุกลางคืน / หมอกยามเช้า) */
    @Test
    void hintMatchesWeatherConditions() {
        String hint = new Kraken().getAppearHint();

        assertTrue(hint.contains("Stormy nights"));
        assertTrue(hint.contains("fog"));
        assertTrue(hint.contains("pier"));
    }

    /** เงื่อนไขหายากแล้ว จึงใช้โอกาสเท่า Old Whiskers: 40% / เคยจับแล้ว 10% */
    @Test
    void sameChanceAsOldWhiskers() {
        BossSpawner kraken = new BossSpawner(new Kraken(), new Random(1));
        BossSpawner oldWhiskers = new BossSpawner(new OldWhiskers(), new Random(1));

        assertEquals(0.40, kraken.getAppearChance(), 0.0001);
        assertEquals(0.40, oldWhiskers.getAppearChance(), 0.0001);

        kraken.setCaughtBefore(true);
        assertEquals(0.10, kraken.getAppearChance(), 0.0001);
    }

    /** จำลอง 1,000 คืนที่มีพายุ (คืนละ 250 วิ): โผล่ ~40% ของคืน; คืนฟ้าใสไม่โผล่เลย */
    @Test
    void appearsOnAboutFortyPercentOfStormyNights() {
        BossSpawner spawner = new BossSpawner(new Kraken(), new Random(42));
        BossSpawner clearSpawner = new BossSpawner(new Kraken(), new Random(42));
        int appeared = 0;

        for (int night = 1; night <= 1000; night++) {
            for (int i = 0; i < 2500; i++) {
                if (spawner.update(0.1, true, Weather.STORM, night)) {
                    appeared++;
                }
                assertFalse(clearSpawner.update(0.1, true, Weather.CLEAR, night));
            }
        }
        assertTrue(appeared > 350 && appeared < 450, "appeared " + appeared);
    }

    // =================================
    // ความยาก
    // =================================

    /** ต้องมีรอกและสาย Lv4: รอก 3 + สาย 3 จับไม่ได้ (Old Whiskers จับได้), รอก 5 + สาย 4 จับได้ทุกครั้ง */
    @Test
    void needsReelAndLineLevelFour() {
        assertEquals(0, skilledCatches(Kraken.NAME, 1, 3, 3));
        assertTrue(skilledCatches(OldWhiskers.NAME, 1, 3, 3) > 100);   // ยากกว่าบอสแม่น้ำ

        int reel4Line4 = skilledCatches(Kraken.NAME, 1, 4, 4);
        assertTrue(reel4Line4 > 0 && reel4Line4 < 200, "Lv4/Lv4 should be possible but not certain: " + reel4Line4);

        assertEquals(200, skilledCatches(Kraken.NAME, 1, 5, 4));
        assertEquals(200, skilledCatches(Kraken.NAME, 5, 5, 5));
    }

    /** น้ำหนักสุ่มอยู่ในช่วง 200-600 kg */
    @Test
    void krakenWeightInRange() {
        FishingSystem fishingSystem = new FishingSystem(new Random(3));

        for (int i = 0; i < 100; i++) {
            BossFish kraken = fishingSystem.catchBoss(Kraken.NAME);
            assertTrue(kraken.getWeight() >= 200 && kraken.getWeight() <= 600);
        }
    }

    // =================================
    // รางวัล (ไม่ใช่เงิน)
    // =================================

    /** จับบอสครบ 2 ตัว: นับบอส 2 ตัว ไม่นับในรางวัลค้นพบ ไม่ได้เงิน ใส่ตู้ได้ และเซฟ/โหลดแล้วยังอยู่ */
    @Test
    void bothBossesInCollectionTankAndSave() throws FishNotDiscoveredException, IOException {
        Player player = new Player();
        int coins = player.getCoins();

        assertTrue(player.catchBoss(new OldWhiskers()));
        assertTrue(player.catchBoss(new Kraken()));

        assertEquals(2, player.getCollection().getBossCount());
        assertEquals(0, player.getCollection().getDiscoveredCount());
        assertEquals(0, player.getInventory().getFishes().size());
        assertEquals(coins, player.getCoins());

        player.getTank().setSlot(0, Kraken.NAME, player.getCollection());

        File file = File.createTempFile("kraken_test", ".properties");
        file.deleteOnExit();
        SaveManager saveManager = new SaveManager(file);
        saveManager.save(player);
        Player loaded = saveManager.load();

        assertEquals(2, loaded.getCollection().getBossCount());
        assertEquals(Kraken.NAME, loaded.getTank().getSlot(0));
    }

    /** เควส "Epic+" นับ Kraken ด้วย */
    @Test
    void krakenCountsForEpicQuest() {
        assertTrue(new CatchRarityQuest("Epic", 1).matches(new Kraken(), true, true));
    }
}
