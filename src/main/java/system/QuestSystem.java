package system;

import data.FishData;
import exception.QuestNotCompleteException;
import model.Bait;
import model.CatchItem;
import model.Fish;
import model.Player;
import model.quest.CatchRarityQuest;
import model.quest.CatchSpeciesQuest;
import model.quest.DeepWaterQuest;
import model.quest.JunkQuest;
import model.quest.NightCatchQuest;
import model.quest.Quest;

import java.util.ArrayList;
import java.util.Random;

/**
 * ระบบบอร์ดเควส
 *
 * - บนบอร์ดมีเควส 3 ข้อเสมอ และไม่มีเควสแบบเดียวกันซ้ำ
 * - ทุกครั้งที่ดึงของขึ้นมาได้ ให้เรียก onCatch() เพื่อนับความคืบหน้าทุกข้อ
 * - ทำเสร็จแล้วกด CLAIM ที่บอร์ด → ได้เหยื่อเป็นรางวัล แล้วสุ่มเควสใหม่มาแทนข้อนั้น
 *
 * ไม่มีโค้ดหน้าจอ จึงเขียน JUnit ทดสอบได้ (หน้าจออยู่ใน screen/QuestPanel)
 */
public class QuestSystem {

    /** จำนวนเควสบนบอร์ด */
    public static final int QUEST_COUNT = 3;

    /** จำนวนแบบของเควส (Species, Rarity, Night, Junk, Deep) */
    private static final int TYPE_COUNT = 5;

    private final Random random;
    private ArrayList<Quest> quests;

    // ทำเควสเสร็จและรับรางวัลไปแล้วกี่ข้อ (โชว์บนบอร์ด)
    private int completedCount = 0;

    // ซื้อตั๋วเรือไปทะเลแล้วหรือยัง (ยังไม่มี = เควสจับปลาชนิดที่กำหนด เลือกเฉพาะปลาแม่น้ำ)
    private boolean seaUnlocked = false;

    public QuestSystem() {
        this(new Random());
    }

    /** ใช้ Random ที่กำหนดเอง (ใช้ตอนทดสอบ) */
    public QuestSystem(Random random) {
        this.random = random;
        this.quests = new ArrayList<>();
        fillBoard();
    }

    // =================================
    // ข้อมูลบนบอร์ด
    // =================================

    public ArrayList<Quest> getQuests() {
        return quests;
    }

    public Quest getQuest(int index) {
        return quests.get(index);
    }

    public int getCompletedCount() {
        return completedCount;
    }

    /** ใช้ตอนโหลดเซฟ */
    public void setCompletedCount(int completedCount) {
        this.completedCount = Math.max(0, completedCount);
    }

    /** ซื้อตั๋วเรือแล้ว: เควสใหม่สุ่มปลาทะเลได้ด้วย (Player.setSeaUnlocked เรียกให้) */
    public void setSeaUnlocked(boolean seaUnlocked) {
        this.seaUnlocked = seaUnlocked;
    }

    /** มีเควสที่ทำเสร็จแล้วรอรับรางวัลไหม (ใช้โชว์เครื่องหมาย ! บนบอร์ด) */
    public boolean hasCompletedQuest() {
        for (Quest quest : quests) {
            if (quest.isComplete()) {
                return true;
            }
        }
        return false;
    }

    // =================================
    // นับความคืบหน้า
    // =================================

    /**
     * เรียกทุกครั้งที่ดึงของขึ้นมาได้สำเร็จ
     * แต่ละเควสตัดสินเองว่าของชิ้นนี้นับไหม (Polymorphism ผ่าน matches())
     *
     * @return เควสที่ความคืบหน้าเพิ่มขึ้นในครั้งนี้ (ไว้แสดงข้อความ)
     */
    public ArrayList<Quest> onCatch(CatchItem item, boolean night, boolean deepWater) {
        ArrayList<Quest> progressed = new ArrayList<>();

        for (Quest quest : quests) {
            if (quest.onCatch(item, night, deepWater)) {
                progressed.add(quest);
            }
        }
        return progressed;
    }

    // =================================
    // รับรางวัล
    // =================================

    /**
     * รับรางวัลเควสข้อที่ index แล้วสุ่มเควสใหม่มาแทน
     *
     * @return เควสที่เพิ่งรับรางวัล (ไว้แสดงข้อความ)
     * @throws QuestNotCompleteException ถ้าเควสข้อนั้นยังทำไม่เสร็จ (ไม่ได้รางวัล บอร์ดไม่เปลี่ยน)
     */
    public Quest claim(int index, Player player) throws QuestNotCompleteException {
        Quest quest = quests.get(index);

        if (!quest.isComplete()) {
            throw new QuestNotCompleteException(quest.getDescription());
        }

        // รางวัลเป็นเหยื่อเท่านั้น (ไม่ให้เงิน)
        Bait bait = player.findBait(quest.getRewardBaitName());
        if (bait != null) {
            bait.addQuantity(quest.getRewardAmount());
        }

        completedCount++;

        // สุ่มข้อใหม่มาแทน (ไม่ซ้ำแบบกับ 3 ข้อที่อยู่บนบอร์ดตอนนี้ รวมข้อที่เพิ่งทำเสร็จด้วย)
        quests.set(index, createNewQuest());
        return quest;
    }

    // =================================
    // สุ่มเควส
    // =================================

    /** เติมเควสให้ครบ 3 ข้อ */
    private void fillBoard() {
        while (quests.size() < QUEST_COUNT) {
            quests.add(createNewQuest());
        }
    }

    /** สุ่มเควสที่แบบไม่ซ้ำกับเควสบนบอร์ด (มี 5 แบบ บอร์ดมี 3 ข้อ จึงสุ่มได้เสมอ) */
    private Quest createNewQuest() {
        Quest quest = createRandomQuest();

        while (isTypeOnBoard(quest.getType())) {
            quest = createRandomQuest();
        }
        return quest;
    }

    /** บอร์ดมีเควสแบบนี้อยู่แล้วไหม */
    private boolean isTypeOnBoard(String type) {
        for (Quest quest : quests) {
            if (quest.getType().equals(type)) {
                return true;
            }
        }
        return false;
    }

    /** สุ่มแบบของเควส แล้วสุ่มรายละเอียดของแบบนั้น */
    private Quest createRandomQuest() {
        int type = random.nextInt(TYPE_COUNT);

        if (type == 0) {
            return createSpeciesQuest();
        } else if (type == 1) {
            return createRarityQuest();
        } else if (type == 2) {
            return new NightCatchQuest(2 + random.nextInt(3));   // 2-4 ตัว
        } else if (type == 3) {
            return new JunkQuest(1 + random.nextInt(2));         // 1-2 ชิ้น
        } else {
            return new DeepWaterQuest(2 + random.nextInt(2));    // 2-3 ตัว
        }
    }

    /**
     * เควสจับปลาชนิดที่กำหนด
     * เลือกเฉพาะ Common ถึง Rare ที่ออกกลางวันได้ (ไม่ยากเกินไป)
     * และเฉพาะแผนที่ที่ไปได้แล้ว (ยังไม่มีตั๋ว = ปลาแม่น้ำเท่านั้น)
     */
    private Quest createSpeciesQuest() {
        ArrayList<String> names = getSpeciesQuestFish(seaUnlocked);
        String name = names.get(random.nextInt(names.size()));

        int rank = Quest.rarityRank(FishData.createFish(name).getRarity());
        int target;

        if (rank == 0) {
            target = 2 + random.nextInt(2);   // Common 2-3 ตัว
        } else if (rank == 1) {
            target = 1 + random.nextInt(2);   // Uncommon 1-2 ตัว
        } else {
            target = 1;                       // Rare 1 ตัว
        }

        return new CatchSpeciesQuest(name, target);
    }

    /** เควสจับปลาระดับ ... ขึ้นไป */
    private Quest createRarityQuest() {
        int level = random.nextInt(3);

        if (level == 0) {
            return new CatchRarityQuest("Uncommon", 2 + random.nextInt(2));   // 2-3 ตัว
        } else if (level == 1) {
            return new CatchRarityQuest("Rare", 1 + random.nextInt(2));       // 1-2 ตัว
        } else {
            return new CatchRarityQuest("Epic", 1);
        }
    }

    /** รายชื่อปลาที่ใช้ทำเควสจับปลาชนิดที่กำหนดได้ (ทุกแผนที่) */
    public static ArrayList<String> getSpeciesQuestFish() {
        return getSpeciesQuestFish(true);
    }

    /**
     * รายชื่อปลาที่ใช้ทำเควสจับปลาชนิดที่กำหนดได้
     *
     * @param includeSea true = รวมปลาทะเลด้วย, false = ปลาแม่น้ำเท่านั้น
     */
    public static ArrayList<String> getSpeciesQuestFish(boolean includeSea) {
        ArrayList<String> names = new ArrayList<>();

        for (Fish fish : FishData.getAllFish()) {
            int rank = Quest.rarityRank(fish.getRarity());
            boolean rightMap = includeSea || !FishData.isSeaFish(fish.getName());

            if (rank <= 2 && !FishData.isNightOnly(fish.getName()) && rightMap) {
                names.add(fish.getName());
            }
        }
        return names;
    }

    // =================================
    // เซฟ / โหลด
    // =================================

    /** เควส 3 ข้อเป็นข้อความเดียว เช่น "Species:Salmon:2:1;Night::3:0;Junk::1:1" */
    public String toSaveText() {
        String text = "";

        for (Quest quest : quests) {
            if (!text.isEmpty()) {
                text += ";";
            }
            text += quest.getSaveCode();
        }
        return text;
    }

    /**
     * โหลดเควสจากข้อความที่เซฟไว้
     * ข้อที่อ่านไม่ได้ (เซฟเสีย) จะถูกข้าม แล้วสุ่มข้อใหม่เติมให้ครบ 3 ข้อ
     */
    public void loadSaveText(String text) {
        quests = new ArrayList<>();

        if (!text.isEmpty()) {
            for (String code : text.split(";")) {
                Quest quest = createFromCode(code);

                // ปลาทะเลแต่ยังไม่มีตั๋ว (เซฟก่อนมีแผนที่ทะเล เช่น "Catch 1 Tuna") = ทำไม่ได้ ข้ามไป
                if (quest != null && quest.getType().equals("Species")
                        && FishData.isSeaFish(quest.getParameter()) && !seaUnlocked) {
                    quest = null;
                }

                // ข้ามข้อที่อ่านไม่ได้ ข้อแบบซ้ำ และข้อที่เกิน 3 ข้อ
                if (quest != null && !isTypeOnBoard(quest.getType()) && quests.size() < QUEST_COUNT) {
                    quests.add(quest);
                }
            }
        }

        fillBoard();
    }

    /**
     * สร้างเควสจากข้อความ 1 ข้อ เช่น "Species:Salmon:2:1"
     *
     * @return เควสที่อ่านได้ หรือ null ถ้าข้อความผิดรูปแบบ
     */
    public static Quest createFromCode(String code) {
        // ใส่ -1 เพื่อเก็บช่องว่างไว้ด้วย เช่น "Night::3:0" ได้ 4 ส่วน
        String[] parts = code.split(":", -1);
        if (parts.length != 4) {
            return null;
        }

        String type = parts[0];
        String parameter = parts[1];
        int target;
        int progress;

        try {
            target = Integer.parseInt(parts[2]);
            progress = Integer.parseInt(parts[3]);
        } catch (NumberFormatException e) {
            return null;
        }

        Quest quest = null;

        if (type.equals("Species")) {
            if (FishData.createFish(parameter) != null) {
                quest = new CatchSpeciesQuest(parameter, target);
            }
        } else if (type.equals("Rarity")) {
            if (Quest.rarityRank(parameter) >= 1) {
                quest = new CatchRarityQuest(parameter, target);
            }
        } else if (type.equals("Night")) {
            quest = new NightCatchQuest(target);
        } else if (type.equals("Junk")) {
            quest = new JunkQuest(target);
        } else if (type.equals("Deep")) {
            quest = new DeepWaterQuest(target);
        }

        if (quest != null) {
            quest.setProgress(progress);
        }
        return quest;
    }
}
