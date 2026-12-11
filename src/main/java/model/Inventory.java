package model;

import java.util.ArrayList;
import model.catchitem.Fish;
import model.catchitem.JunkItem;

/**
 * กระเป๋าของผู้เล่น
 *
 * เก็บของ 2 รายการแยกกัน:
 * - fishes     ปลา (มีน้ำหนัก ความหายาก ตัวเรืองแสง)
 * - junkItems  ขยะที่ตกได้ เช่น รองเท้าบู๊ต กระป๋อง สาหร่าย
 * - foods      อาหารที่ย่างแล้วเก็บไว้กินทีหลัง (ไม่เกิน 5 จาน)
 * แยกกันเพราะหน้าปลา/ร้านขายปลา/สมุดสะสมใช้ข้อมูลที่มีเฉพาะปลา
 */
public class Inventory {

    private ArrayList<Fish> fishes;
    private ArrayList<JunkItem> junkItems;

    // อาหารที่ย่างแล้วเก็บไว้กินทีหลัง (เก็บได้ไม่เกิน MAX_FOOD จาน)
    public static final int MAX_FOOD = 5;
    private ArrayList<Food> foods;

    public Inventory() {
        fishes = new ArrayList<>();
        junkItems = new ArrayList<>();
        foods = new ArrayList<>();
    }

    // Add Fish
    public void addFish(Fish fish) {
        fishes.add(fish);
    }

    // Get Fish List
    public ArrayList<Fish> getFishes() {
        return fishes;
    }

    // Get Number of Fish
    public int getFishCount() {
        return fishes.size();
    }

    // Sell One Fish
    public int sellFish(Fish fish) {
        if (!fishes.remove(fish)) {
            return 0;
        }
        return fish.getSellPrice();
    }

    /**
     * เอาปลาออกจากกระเป๋าโดยไม่ได้เงิน (ใช้ตอนเอาปลาไปทำอาหาร)
     *
     * @return true ถ้ามีปลาตัวนี้และเอาออกแล้ว
     */
    public boolean removeFish(Fish fish) {
        return fishes.remove(fish);
    }

    // Total value of all fish
    public int getTotalValue() {
        int total = 0;

        for (Fish fish : fishes) {
            total += fish.getSellPrice();
        }

        return total;
    }

    /**
     * ราคารวมของปลาที่ปุ่ม SELL ALL จะขาย (ไม่นับตัวเรืองแสง)
     */
    public int getSellAllValue() {
        int total = 0;

        for (Fish fish : fishes) {
            if (!fish.isShiny()) {
                total += fish.getSellPrice();
            }
        }

        return total;
    }

    /** จำนวนปลาตัวเรืองแสงในกระเป๋า */
    public int getShinyCount() {
        int count = 0;

        for (Fish fish : fishes) {
            if (fish.isShiny()) {
                count++;
            }
        }

        return count;
    }

    /**
     * ขายปลาทั้งหมด ยกเว้นตัวเรืองแสง (กันเผลอขายของหายาก — ขายทีละตัวได้)
     *
     * @return เงินรวมที่ได้
     */
    public int sellAllFish() {

        int totalCoins = 0;

        // วนจากท้ายไปหน้า เพราะลบระหว่างวน
        for (int i = fishes.size() - 1; i >= 0; i--) {
            Fish fish = fishes.get(i);

            if (!fish.isShiny()) {
                totalCoins += fish.getSellPrice();
                fishes.remove(i);
            }
        }

        return totalCoins;
    }

    // =================================
    // ขยะ (ของแปลกที่ตกได้)
    // =================================

    /** เก็บขยะเข้ากระเป๋า */
    public void addJunk(JunkItem junk) {
        junkItems.add(junk);
    }

    // --------------------------------
    // อาหารที่เก็บไว้
    // --------------------------------

    public ArrayList<Food> getFoods() {
        return foods;
    }

    /** ถุงอาหารเต็มหรือยัง */
    public boolean isFoodFull() {
        return foods.size() >= MAX_FOOD;
    }

    /**
     * เก็บอาหารเข้ากระเป๋า
     *
     * @return true ถ้าเก็บได้, false ถ้าถุงอาหารเต็มแล้ว (ไม่เก็บ)
     */
    public boolean addFood(Food food) {
        if (isFoodFull()) {
            return false;
        }
        foods.add(food);
        return true;
    }

    /** เอาอาหารออกจากกระเป๋า (ตอนกิน) */
    public boolean removeFood(Food food) {
        return foods.remove(food);
    }

    public ArrayList<JunkItem> getJunkItems() {
        return junkItems;
    }

    /** นับจำนวนขยะชนิดที่ระบุ เช่น getJunkCount("Seaweed") */
    public int getJunkCount(String name) {
        int count = 0;

        for (JunkItem junk : junkItems) {
            if (junk.getName().equals(name)) {
                count++;
            }
        }
        return count;
    }

    /**
     * เอาขยะออกจากกระเป๋า (เตรียมไว้ใช้ตอนทำอาหาร เช่น ใช้สาหร่าย 2 ชิ้น)
     *
     * @return true ถ้ามีพอและเอาออกแล้ว, false ถ้ามีไม่พอ (จะไม่เอาออกเลย)
     */
    public boolean removeJunk(String name, int amount) {
        if (getJunkCount(name) < amount) {
            return false;
        }

        // ลบระหว่างวน ต้องวนจากท้ายไปหน้า
        int removed = 0;
        for (int i = junkItems.size() - 1; i >= 0 && removed < amount; i--) {
            if (junkItems.get(i).getName().equals(name)) {
                junkItems.remove(i);
                removed++;
            }
        }
        return true;
    }

    /** ราคารวมของขยะที่ขายได้ (ไม่นับสาหร่าย) */
    public int getJunkSellValue() {
        int total = 0;

        for (JunkItem junk : junkItems) {
            if (!junk.isSeaweed()) {
                total += junk.getSellPrice();
            }
        }
        return total;
    }

    /** ขายขยะทั้งหมด ยกเว้นสาหร่ายที่เก็บไว้ทำอาหาร */
    public int sellJunk() {
        int total = 0;

        for (int i = junkItems.size() - 1; i >= 0; i--) {
            JunkItem junk = junkItems.get(i);

            if (!junk.isSeaweed()) {
                total += junk.getSellPrice();
                junkItems.remove(i);
            }
        }
        return total;
    }
}
