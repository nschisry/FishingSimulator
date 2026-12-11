import data.FishData;
import exception.QuestNotCompleteException;
import model.catchitem.Fish;
import model.catchitem.JunkItem;
import model.Player;
import model.catchitem.TreasureChest;
import model.quest.CatchRarityQuest;
import model.quest.CatchSpeciesQuest;
import model.quest.DeepWaterQuest;
import model.quest.JunkQuest;
import model.quest.NightCatchQuest;
import model.quest.Quest;
import org.junit.jupiter.api.Test;
import system.QuestSystem;
import system.SaveManager;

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
 * ทดสอบบอร์ดเควส (Quest + คลาสลูก และ QuestSystem)
 */
public class QuestTest {

    /** บอร์ดที่ใส่เควสเองได้ (โหลดจากข้อความแบบเดียวกับไฟล์เซฟ) */
    private QuestSystem boardWith(String saveText) {
        QuestSystem system = new QuestSystem(new Random(1));
        system.loadSaveText(saveText);
        return system;
    }

    /** เควสจับปลาชนิดที่กำหนด: นับเฉพาะชื่อตรงกัน ขยะไม่นับ */
    @Test
    void speciesQuestCountsOnlyThatFish() {
        Quest quest = new CatchSpeciesQuest("Salmon", 2);

        assertFalse(quest.onCatch(FishData.createFish("Bass"), false, false));
        assertFalse(quest.onCatch(new JunkItem(JunkItem.OLD_BOOT), false, false));
        assertTrue(quest.onCatch(FishData.createFish("Salmon"), false, false));
        assertEquals("1/2", quest.getProgressText());
        assertFalse(quest.isComplete());

        quest.onCatch(FishData.createFish("Salmon"), true, true);
        assertTrue(quest.isComplete());

        // ทำเสร็จแล้วไม่นับเกินเป้า
        assertFalse(quest.onCatch(FishData.createFish("Salmon"), false, false));
        assertEquals(2, quest.getProgress());
    }

    /** เควสระดับความหายาก: ระดับที่สูงกว่าก็นับ ระดับต่ำกว่าไม่นับ */
    @Test
    void rarityQuestCountsThatRarityOrBetter() {
        Quest quest = new CatchRarityQuest("Rare", 3);

        assertFalse(quest.matches(FishData.createFish("Salmon"), false, false));     // Uncommon
        assertTrue(quest.matches(FishData.createFish("Tuna"), false, false));        // Rare
        assertTrue(quest.matches(FishData.createFish("Sturgeon"), false, false));    // Epic
        assertTrue(quest.matches(FishData.createFish("Golden Koi"), false, false));  // Legendary
        assertFalse(quest.matches(new TreasureChest("Premium Bait", 2), false, false));
    }

    /** เควสกลางคืน / น้ำลึก / ขยะ: แต่ละแบบตรวจเงื่อนไขของตัวเอง (Polymorphism) */
    @Test
    void eachQuestTypeChecksItsOwnCondition() {
        Fish bass = FishData.createFish("Bass");
        JunkItem can = new JunkItem(JunkItem.TIN_CAN);

        Quest night = new NightCatchQuest(3);
        assertFalse(night.matches(bass, false, true));
        assertTrue(night.matches(bass, true, false));
        assertFalse(night.matches(can, true, false));     // ขยะตอนกลางคืนไม่นับ

        Quest deep = new DeepWaterQuest(2);
        assertFalse(deep.matches(bass, true, false));
        assertTrue(deep.matches(bass, false, true));

        Quest junk = new JunkQuest(2);
        assertTrue(junk.matches(can, false, false));
        assertFalse(junk.matches(bass, false, false));
    }

    /** onCatch ของระบบนับทุกข้อพร้อมกัน และคืนเฉพาะข้อที่ความคืบหน้าเพิ่ม */
    @Test
    void systemUpdatesAllMatchingQuests() {
        QuestSystem system = boardWith("Species:Bass:2:0;Night::3:0;Junk::1:0");

        ArrayList<Quest> progressed = system.onCatch(FishData.createFish("Bass"), true, false);

        assertEquals(2, progressed.size());   // จับ Bass ตอนกลางคืน = นับทั้งเควส Bass และเควสกลางคืน
        assertEquals(1, system.getQuest(0).getProgress());
        assertEquals(1, system.getQuest(1).getProgress());
        assertEquals(0, system.getQuest(2).getProgress());
        assertFalse(system.hasCompletedQuest());

        system.onCatch(new JunkItem(JunkItem.SEAWEED), false, false);
        assertTrue(system.hasCompletedQuest());
    }

    /** รับรางวัล: ได้เหยื่อ เงินไม่เพิ่ม และมีเควสใหม่ (ไม่ซ้ำแบบ) มาแทน */
    @Test
    void claimGivesBaitNotCoinsAndReplacesQuest() throws QuestNotCompleteException {
        Player player = new Player();
        QuestSystem system = boardWith("Rarity:Epic:1:1;Night::3:0;Junk::1:0");

        int coinsBefore = player.getCoins();
        int baitBefore = player.findBait("Legendary Bait").getQuantity();

        Quest claimed = system.claim(0, player);

        assertEquals("Rarity", claimed.getType());
        assertEquals(baitBefore + 1, player.findBait("Legendary Bait").getQuantity());
        assertEquals(coinsBefore, player.getCoins());
        assertEquals(1, system.getCompletedCount());

        // ข้อใหม่: ยังไม่เริ่ม และแบบไม่ซ้ำกับข้อเดิมหรือข้ออื่นบนบอร์ด
        Quest newQuest = system.getQuest(0);
        assertEquals(0, newQuest.getProgress());
        assertFalse(newQuest.getType().equals("Rarity"));
        assertFalse(newQuest.getType().equals("Night"));
        assertFalse(newQuest.getType().equals("Junk"));
    }

    /** กดรับรางวัลก่อนทำเสร็จ = exception, ไม่ได้เหยื่อ และบอร์ดไม่เปลี่ยน */
    @Test
    void claimBeforeCompleteThrows() {
        Player player = new Player();
        QuestSystem system = boardWith("Species:Salmon:2:1;Night::3:0;Junk::1:0");
        int baitBefore = player.findBait("Premium Bait").getQuantity();

        QuestNotCompleteException e = assertThrows(QuestNotCompleteException.class,
                () -> system.claim(0, player));

        assertEquals("Catch 2 Salmon", e.getQuestDescription());
        assertEquals(baitBefore, player.findBait("Premium Bait").getQuantity());
        assertEquals("Species:Salmon:2:1", system.getQuest(0).getSaveCode());
        assertEquals(0, system.getCompletedCount());
    }

    /** รางวัลขึ้นกับความยาก และเป็นเหยื่อทุกข้อ */
    @Test
    void rewardsDependOnDifficulty() {
        assertEquals("3x Quality Bait", new CatchSpeciesQuest("Bass", 2).getRewardText());
        assertEquals("2x Premium Bait", new CatchSpeciesQuest("Trout", 1).getRewardText());
        assertEquals("1x Legendary Bait", new CatchSpeciesQuest("Tuna", 1).getRewardText());
        assertEquals("3x Quality Bait", new CatchRarityQuest("Uncommon", 2).getRewardText());
        assertEquals("1x Legendary Bait", new CatchRarityQuest("Epic", 1).getRewardText());
        assertEquals("3x Quality Bait", new JunkQuest(1).getRewardText());
    }

    /** สุ่มบอร์ดหลายครั้ง (seed): มี 3 ข้อเสมอ ไม่ซ้ำแบบ และเควสปลาไม่ใช่ปลากลางคืน/ปลาหายากเกินไป */
    @Test
    void randomBoardsAreValid() throws QuestNotCompleteException {
        Player player = new Player();
        QuestSystem system = new QuestSystem(new Random(42));
        ArrayList<String> typesSeen = new ArrayList<>();

        for (int round = 0; round < 300; round++) {
            assertEquals(QuestSystem.QUEST_COUNT, system.getQuests().size());

            for (int i = 0; i < QuestSystem.QUEST_COUNT; i++) {
                Quest quest = system.getQuest(i);

                for (int j = i + 1; j < QuestSystem.QUEST_COUNT; j++) {
                    assertFalse(quest.getType().equals(system.getQuest(j).getType()));
                }

                if (quest instanceof CatchSpeciesQuest) {
                    CatchSpeciesQuest speciesQuest = (CatchSpeciesQuest) quest;
                    String name = speciesQuest.getFishName();
                    assertFalse(FishData.isNightOnly(name));
                    assertTrue(Quest.rarityRank(FishData.createFish(name).getRarity()) <= 2);
                }

                if (!typesSeen.contains(quest.getType())) {
                    typesSeen.add(quest.getType());
                }
            }

            // ทำข้อแรกให้เสร็จแล้วรับรางวัล เพื่อสุ่มข้อใหม่
            system.getQuest(0).setProgress(system.getQuest(0).getTarget());
            system.claim(0, player);
        }

        assertEquals(5, typesSeen.size());   // สุ่มได้ครบทั้ง 5 แบบ
    }

    /** เซฟแล้วโหลด: เควส ความคืบหน้า และจำนวนที่ทำเสร็จกลับมาเหมือนเดิม */
    @Test
    void saveAndLoadQuests() throws IOException {
        File file = File.createTempFile("quest_test", ".properties");
        file.deleteOnExit();

        Player player = new Player();
        player.getQuests().loadSaveText("Species:Carp:3:2;Deep::2:1;Junk::1:0");
        player.getQuests().setCompletedCount(7);

        SaveManager saveManager = new SaveManager(file);
        saveManager.save(player);
        Player loaded = saveManager.load();

        assertEquals("Species:Carp:3:2;Deep::2:1;Junk::1:0", loaded.getQuests().toSaveText());
        assertEquals(7, loaded.getQuests().getCompletedCount());
        assertEquals("Catch 2 fish in deep water", loaded.getQuests().getQuest(1).getDescription());
    }

    /** เซฟเก่า (ไม่มีบรรทัด quests) และเซฟเสีย: ได้เควสใหม่ครบ 3 ข้อ ไม่ error */
    @Test
    void oldOrBrokenSaveGetsNewQuests() throws IOException {
        File file = File.createTempFile("quest_old", ".properties");
        file.deleteOnExit();

        FileWriter writer = new FileWriter(file);
        try {
            writer.write("coins=300\n");
        } finally {
            writer.close();
        }

        Player oldPlayer = new SaveManager(file).load();
        assertEquals(3, oldPlayer.getQuests().getQuests().size());
        assertEquals(0, oldPlayer.getQuests().getCompletedCount());

        // ข้อแรกอ่านได้ ข้อที่เหลือเสีย (ชื่อปลาไม่มีจริง / ตัวเลขผิด / แบบไม่รู้จัก) → สุ่มเติม
        QuestSystem broken = boardWith("Night::3:9;Species:Nemo:1:0;Junk::x:0;Boss::1:0");
        assertEquals(3, broken.getQuests().size());
        assertEquals("Night", broken.getQuest(0).getType());
        assertEquals(3, broken.getQuest(0).getProgress());   // ความคืบหน้าไม่เกินเป้า
    }
}
