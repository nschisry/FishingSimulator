import data.FishData;
import model.Bait;
import model.catchitem.Fish;
import org.junit.jupiter.api.Test;
import system.FishingSystem;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * ทดสอบการสุ่มปลาและเวลารอ
 */
public class FishingSystemTest {

    private final FishingSystem fishingSystem = new FishingSystem();

    @Test
    void caughtFishWeightIsInRange() {
        Bait bait = new Bait("Basic Bait", 5, 1);

        for (int i = 0; i < 200; i++) {
            Fish fish = fishingSystem.catchFish(bait, Math.random());

            assertNotNull(fish);
            assertTrue(fish.getWeight() >= fish.getMinWeight());
            assertTrue(fish.getWeight() <= fish.getMaxWeight());
        }
    }

    @Test
    void betterBaitMeansShorterWait() {
        Bait bareHook = new Bait("Bare Hook", 0, 0);
        Bait legendary = new Bait("Legendary Bait", 100, 4);

        for (int i = 0; i < 100; i++) {
            int slow = fishingSystem.getWaitTime(bareHook);
            int fast = fishingSystem.getWaitTime(legendary);

            assertTrue(slow >= 7 && slow <= 14);
            assertTrue(fast >= 2 && fast <= 5);
        }
    }

    @Test
    void nightFishOnlyAtNight() {
        Bait bait = new Bait("Legendary Bait", 100, 4);

        for (int i = 0; i < 500; i++) {
            Fish fish = fishingSystem.catchFish(bait, 1.0, false, false);
            assertFalse(FishData.isNightOnly(fish.getName()));
        }
    }

    @Test
    void nightFishCanBeCaughtAtNight() {
        Bait bait = new Bait("Legendary Bait", 100, 4);
        boolean caughtNightFish = false;

        for (int i = 0; i < 500; i++) {
            Fish fish = fishingSystem.catchFish(bait, 1.0, true, false);
            if (FishData.isNightOnly(fish.getName())) {
                caughtNightFish = true;
            }
        }

        assertTrue(caughtNightFish);
    }

    @Test
    void hotspotGivesRarerFish() {
        Bait bait = new Bait("Basic Bait", 5, 1);
        int normalRare = 0;
        int hotspotRare = 0;

        for (int i = 0; i < 2000; i++) {
            if (isRareOrBetter(fishingSystem.catchFish(bait, 0.0, false, false))) {
                normalRare++;
            }
            if (isRareOrBetter(fishingSystem.catchFish(bait, 0.0, false, true))) {
                hotspotRare++;
            }
        }

        assertTrue(hotspotRare > normalRare * 3);
    }

    @Test
    void rainMakesFishBiteFaster() {
        Bait bareHook = new Bait("Bare Hook", 0, 0);

        for (int i = 0; i < 100; i++) {
            int rainWait = fishingSystem.getWaitTime(bareHook, true);
            assertTrue(rainWait >= 4 && rainWait <= 8);   // 60% ของ 7-14 วินาที
        }
    }

    @Test
    void chanceWeightsCheapToExpensive() {
        // ระดับเดียวกัน ตัวถูกต้องมีน้ำหนักมากกว่าตัวแพง
        assertTrue(FishData.getChanceWeight("Bluegill") > FishData.getChanceWeight("Catfish"));
        assertTrue(FishData.getChanceWeight("Golden Mahseer") > FishData.getChanceWeight("Ancient Leviathan"));

        // ปลาทุกชนิดต้องมีโอกาสออก (น้ำหนักมากกว่า 0)
        for (Fish fish : FishData.getAllFish()) {
            assertTrue(FishData.getChanceWeight(fish.getName()) > 0);
        }
    }

    @Test
    void expensiveLegendaryIsRarer() {
        // Random seed: ผลสุ่มเหมือนเดิมทุกครั้งที่รันเทสต์
        FishingSystem seeded = new FishingSystem(new Random(42));
        Bait bait = new Bait("Legendary Bait", 100, 4);

        int goldenMahseer = 0;
        int leviathan = 0;

        for (int i = 0; i < 5000; i++) {
            Fish fish = seeded.catchFish(bait, 1.0, true, false);   // กลางคืน ไกลสุด

            if (fish.getName().equals("Golden Mahseer")) {
                goldenMahseer++;
            } else if (fish.getName().equals("Ancient Leviathan")) {
                leviathan++;
            }
        }

        assertTrue(leviathan > 0);              // ยังออกได้
        assertTrue(goldenMahseer > leviathan * 2); // แต่ออกน้อยกว่ามาก (40 ต่อ 10)
    }

    @Test
    void cheapCommonFishAppearsMost() {
        FishingSystem seeded = new FishingSystem(new Random(7));
        Bait bareHook = new Bait("Bare Hook", 0, 0);

        int bluegill = 0;
        int bass = 0;
        int carp = 0;

        for (int i = 0; i < 5000; i++) {
            Fish fish = seeded.catchFish(bareHook, 0.0, false, false);   // กลางวัน ใกล้ฝั่ง

            if (fish.getName().equals("Bluegill")) {
                bluegill++;
            } else if (fish.getName().equals("Bass")) {
                bass++;
            } else if (fish.getName().equals("Carp")) {
                carp++;
            }
        }

        // น้ำหนัก 40 > 30 > 20
        assertTrue(bluegill > bass);
        assertTrue(bass > carp);
    }

    private boolean isRareOrBetter(Fish fish) {
        String rarity = fish.getRarity();
        return rarity.equals("Rare") || rarity.equals("Epic") || rarity.equals("Legendary");
    }

    @Test
    void shinyFishIsRare() {
        FishingSystem seeded = new FishingSystem(new Random(123));
        Bait bait = new Bait("Basic Bait", 5, 1);
        int shinyCount = 0;

        for (int i = 0; i < 20000; i++) {
            if (seeded.catchFish(bait, 0.5).isShiny()) {
                shinyCount++;
            }
        }

        // โอกาส 1.5% → 20,000 ตัวควรได้ราว 300 ตัว (ยอมให้อยู่ระหว่าง 1% ถึง 2%)
        assertTrue(shinyCount >= 200);
        assertTrue(shinyCount <= 400);
    }

    @Test
    void bareHookGetsFewerLegendaryThanBasicBait() {
        // เหยื่อฟรี (Bare Hook) ต้องได้ Legendary น้อยกว่า Basic Bait แม้เหวี่ยงไกลสุด (โซน 4)
        // ค่าที่คาดไว้: Bare Hook ประมาณ 2.4%, Basic Bait ประมาณ 3.7%
        FishingSystem seeded = new FishingSystem(new Random(42));
        Bait bareHook = new Bait("Bare Hook", 0, 0);
        Bait basicBait = new Bait("Basic Bait", 8, 1);

        int bareHookLegendary = 0;
        int basicLegendary = 0;

        for (int i = 0; i < 20000; i++) {
            if (seeded.catchFish(bareHook, 1.0, true, false).getRarity().equals("Legendary")) {
                bareHookLegendary++;
            }
            if (seeded.catchFish(basicBait, 1.0, true, false).getRarity().equals("Legendary")) {
                basicLegendary++;
            }
        }

        assertTrue(bareHookLegendary < basicLegendary);
    }
}
