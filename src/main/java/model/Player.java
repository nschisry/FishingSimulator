package model;

import exception.NotEnoughCoinsException;

import model.equipment.Equipment;
import model.equipment.FishingLine;
import model.equipment.FishingRod;
import model.equipment.Reel;
import model.buff.Buff;
import model.map.RiverMap;
import data.RecipeData;
import system.GameClock;
import system.QuestSystem;
import system.ReelStats;

import java.util.ArrayList;
import model.catchitem.BossFish;
import model.catchitem.Fish;
import model.catchitem.JunkItem;
import model.catchitem.TreasureChest;

/**
 * ข้อมูลทั้งหมดของผู้เล่น: เงิน กระเป๋า เหยื่อ อุปกรณ์ สมุดสะสม ตู้ปลา เวลา เควส เครื่องปรุง และบัฟ
 * Player เก็บ object ของคลาสอื่นไว้ในตัว แล้วเรียกใช้ แต่ละคลาสดูแลข้อมูลของตัวเอง
 */
public class Player {

    private int coins;
    private Inventory inventory;
    private ArrayList<Bait> baits;

    // อุปกรณ์ตกปลา
    private FishingRod rod;
    private Reel reel;
    private FishingLine line;
    private ArrayList<Equipment> equipmentList;

    // สมุดสะสมปลา
    private FishCollection collection;

    // ปลาที่เลือกไว้โชว์ในตู้ปลา
    private AquariumTank tank;

    // เวลาในเกม (วันที่ และ ชั่วโมง)
    private GameClock clock;

    // บอร์ดเควส 3 ข้อ
    private QuestSystem quests;

    // เครื่องปรุงสำหรับทำอาหาร (ซื้อจากร้าน)
    private ArrayList<Seasoning> seasonings;

    // บัฟจากอาหารที่กินอยู่ (ต่างชนิดกันซ้อนได้, ชนิดเดียวกันมีได้ 1 ตัว)
    private ArrayList<Buff> buffs;

    // แผนที่ทะเล: ซื้อตั๋วเรือแล้วหรือยัง และตอนนี้อยู่แผนที่ไหน ("RIVER" / "SEA")
    private boolean seaUnlocked;
    private String mapId;

    public Player() {
        coins = 500;
        inventory = new Inventory();

        baits = new ArrayList<>();

        // ราคาเหยื่อ (ปรับสมดุลเงิน: เดิม 5 / 20 / 45 / 100)
        Bait basicBait = new Bait("Basic Bait", 8, 1);
        basicBait.addQuantity(10);

        baits.add(new Bait("Bare Hook", 0, 0));
        baits.add(basicBait);
        baits.add(new Bait("Quality Bait", 30, 2));
        baits.add(new Bait("Premium Bait", 70, 3));
        baits.add(new Bait("Legendary Bait", 150, 4));

        rod = new FishingRod();
        reel = new Reel();
        line = new FishingLine();

        equipmentList = new ArrayList<>();
        equipmentList.add(rod);
        equipmentList.add(reel);
        equipmentList.add(line);

        collection = new FishCollection();
        tank = new AquariumTank();
        clock = new GameClock();
        quests = new QuestSystem();

        // เครื่องปรุง 3 ชนิด เริ่มที่ 0 ชิ้น
        seasonings = new ArrayList<>();
        for (int i = 0; i < RecipeData.SEASONING_NAMES.length; i++) {
            seasonings.add(new Seasoning(RecipeData.SEASONING_NAMES[i], RecipeData.SEASONING_PRICES[i]));
        }
        buffs = new ArrayList<>();

        seaUnlocked = false;
        mapId = RiverMap.ID;
    }

    public int getCoins() {
        return coins;
    }

    public Inventory getInventory() {
        return inventory;
    }

    public ArrayList<Bait> getBaits() {
        return baits;
    }

    public void addCoins(int amount) {
        coins += amount;
    }

    /**
     * จ่ายเงิน
     *
     * @throws NotEnoughCoinsException ถ้าเงินไม่พอ (เงินจะไม่ถูกหัก)
     */
    public void spendCoins(int amount) throws NotEnoughCoinsException {
        if (coins < amount) {
            throw new NotEnoughCoinsException(amount, coins);
        }
        coins -= amount;
    }

    // --------------------------------
    // ปลา
    // --------------------------------

    /**
     * เก็บปลาเข้า Inventory และบันทึกลงสมุดสะสมปลา
     *
     * @return เงินรางวัลที่ได้จากการค้นพบปลาครบตามเป้า (0 ถ้าไม่ได้)
     */
    public int catchFish(Fish fish) {
        inventory.addFish(fish);
        collection.record(fish);

        int reward = collection.claimRewards();
        coins += reward;
        return reward;
    }

    /**
     * จับปลาบอสได้: บันทึกลงสมุดสะสม (ช่อง Boss) เท่านั้น
     * บอสไม่เข้ากระเป๋าจึงขายไม่ได้ และไม่นับในรางวัลค้นพบ (ไม่ได้เงิน)
     *
     * @return true ถ้าเป็นครั้งแรกที่จับบอสตัวนี้ได้
     */
    public boolean catchBoss(BossFish boss) {
        return collection.record(boss);
    }

    // --------------------------------
    // ของแปลกที่ตกได้
    // --------------------------------

    /** เก็บขยะเข้ากระเป๋า (ขยะไม่ถูกบันทึกลงสมุดสะสมปลา) */
    public void catchJunk(JunkItem junk) {
        inventory.addJunk(junk);
    }

    /**
     * เปิดหีบสมบัติ: เพิ่มเหยื่อที่อยู่ในหีบให้ผู้เล่น (ไม่ได้เงิน)
     *
     * @return true ถ้าเปิดได้ (มีเหยื่อชื่อนั้นในเกม)
     */
    public boolean openTreasure(TreasureChest chest) {
        Bait bait = findBait(chest.getRewardBaitName());

        if (bait == null) {
            return false;
        }

        bait.addQuantity(chest.getRewardAmount());
        return true;
    }

    public boolean hasDiscovered(String fishName) {
        return collection.hasDiscovered(fishName);
    }

    public int getDiscoveredCount() {
        return collection.getDiscoveredCount();
    }

    public FishCollection getCollection() {
        return collection;
    }

    public AquariumTank getTank() {
        return tank;
    }

    public GameClock getClock() {
        return clock;
    }

    public QuestSystem getQuests() {
        return quests;
    }

    /** หาเหยื่อจากชื่อ (ใช้ตอนโหลดเซฟ) */
    public Bait findBait(String name) {
        for (Bait bait : baits) {
            if (bait.getName().equals(name)) {
                return bait;
            }
        }
        return null;
    }

    // --------------------------------
    // เครื่องปรุง และบัฟจากอาหาร
    // --------------------------------

    public ArrayList<Seasoning> getSeasonings() {
        return seasonings;
    }

    /** หาเครื่องปรุงจากชื่อ คืนค่า null ถ้าไม่มี */
    public Seasoning findSeasoning(String name) {
        for (Seasoning seasoning : seasonings) {
            if (seasoning.getName().equals(name)) {
                return seasoning;
            }
        }
        return null;
    }

    /** บัฟทุกตัวที่มีผลอยู่ตอนนี้ (ว่าง = ไม่มีบัฟ) */
    public ArrayList<Buff> getBuffs() {
        return buffs;
    }

    /** บัฟตัวล่าสุดที่กิน (null = ไม่มีบัฟ) */
    public Buff getBuff() {
        if (buffs.isEmpty()) {
            return null;
        }
        return buffs.get(buffs.size() - 1);
    }

    /** ล้างบัฟทั้งหมดแล้วตั้งเป็นบัฟนี้ตัวเดียว (null = ไม่มีบัฟ) */
    public void setBuff(Buff buff) {
        buffs.clear();
        addBuff(buff);
    }

    /**
     * เพิ่มบัฟ: บัฟต่างชนิดซ้อนกันได้
     * ถ้ามีบัฟชนิดเดียวกันอยู่แล้ว ตัวเก่าจะถูกแทนด้วยตัวใหม่ (เหมือนเริ่มนับเวลาใหม่ ไม่คูณซ้ำ)
     */
    public void addBuff(Buff buff) {
        if (buff == null) {
            return;
        }

        for (int i = 0; i < buffs.size(); i++) {
            if (buffs.get(i).getType().equals(buff.getType())) {
                buffs.remove(i);
                break;
            }
        }
        buffs.add(buff);
    }

    /**
     * กินอาหาร 1 จาน: ได้บัฟตามอาหาร (ซ้อนกับบัฟชนิดอื่นที่มีอยู่)
     * ถ้าจานนี้อยู่ในกระเป๋า จะเอาออกจากกระเป๋าด้วย (จานที่เพิ่งย่างเสร็จแล้วกินเลยจะไม่อยู่ในกระเป๋า)
     *
     * @return บัฟที่ได้
     */
    public Buff eatFood(Food food) {
        inventory.removeFood(food);
        Buff buff = food.createBuff();
        addBuff(buff);
        return buff;
    }

    /**
     * นับเวลาบัฟทุกตัว (เรียกทุกเฟรม) ตัวที่หมดเวลาจะหายไป
     *
     * @return true ถ้ามีบัฟเพิ่งหมดในเฟรมนี้ (หน้าจอใช้แสดงข้อความ)
     */
    public boolean updateBuff(double deltaTime) {
        boolean wornOff = false;

        // วนจากท้ายไปหน้า เพราะลบออกจาก ArrayList ระหว่างวนได้โดยไม่ข้ามตัว
        for (int i = buffs.size() - 1; i >= 0; i--) {
            Buff buff = buffs.get(i);
            buff.update(deltaTime);

            if (!buff.isActive()) {
                buffs.remove(i);
                wornOff = true;
            }
        }
        return wornOff;
    }

    // --------------------------------
    // แผนที่
    // --------------------------------

    /** ซื้อตั๋วเรือไปทะเลแล้วหรือยัง */
    public boolean isSeaUnlocked() {
        return seaUnlocked;
    }

    public void setSeaUnlocked(boolean seaUnlocked) {
        this.seaUnlocked = seaUnlocked;

        // บอร์ดเควสสุ่มปลาทะเลได้เมื่อมีตั๋วแล้ว
        quests.setSeaUnlocked(seaUnlocked);
    }

    /** รหัสแผนที่ที่อยู่ตอนนี้ ("RIVER" / "SEA") */
    public String getMapId() {
        return mapId;
    }

    public void setMapId(String mapId) {
        this.mapId = mapId;
    }

    /** ใช้ตอนโหลดเซฟเท่านั้น */
    public void setCoins(int coins) {
        this.coins = Math.max(0, coins);
    }

    // --------------------------------
    // อุปกรณ์
    // --------------------------------

    public FishingRod getRod() {
        return rod;
    }

    public Reel getReel() {
        return reel;
    }

    public ArrayList<Equipment> getEquipmentList() {
        return equipmentList;
    }

    /**
     * รวมค่าสถานะจากอุปกรณ์ทุกชิ้น
     * แต่ละชิ้นปรับค่าของตัวเองผ่าน applyTo() (Polymorphism) แล้วต่อด้วยบัฟจากอาหาร (ถ้ามี)
     */
    public ReelStats getReelStats() {
        ReelStats stats = new ReelStats();

        for (Equipment equipment : equipmentList) {
            equipment.applyTo(stats);
        }

        // บัฟจากอาหารปรับค่าต่อจากอุปกรณ์ (เช่น Fish Soup เหวี่ยงไกลขึ้น, Fish Steak สายทนขึ้น)
        for (Buff buff : buffs) {
            buff.applyTo(stats);
        }

        return stats;
    }
}
