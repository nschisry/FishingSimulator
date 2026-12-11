package model;

import data.BossData;
import data.FishData;
import exception.FishNotDiscoveredException;

import java.util.ArrayList;
import model.catchitem.BossFish;
import model.catchitem.Fish;

/**
 * ปลาที่ผู้เล่นเลือกไว้โชว์ในตู้ปลา 3 ช่อง
 *
 * - ช่องที่ผู้เล่นเลือก = โชว์ปลาชนิดนั้น
 * - ช่องที่ว่าง (null) = เลือกอัตโนมัติ: ปลาที่หายากที่สุดที่ค้นพบแล้ว (บอสก่อน) และยังไม่อยู่ในตู้
 *
 * คลาสนี้ไม่มีโค้ดหน้าจอ จึงเขียน JUnit ทดสอบได้ (ส่วนวาดอยู่ใน world/Aquarium)
 */
public class AquariumTank {

    /** จำนวนช่องในตู้ปลา */
    public static final int SLOT_COUNT = 3;

    // ชื่อปลาในแต่ละช่อง (null = อัตโนมัติ)
    private String[] slots;

    public AquariumTank() {
        slots = new String[SLOT_COUNT];
    }

    // =================================
    // เลือกปลา
    // =================================

    /**
     * ใส่ปลาลงช่องที่กำหนด
     * ถ้าปลาชนิดนี้อยู่ในช่องอื่นแล้ว จะย้ายมาช่องใหม่ (ช่องเก่ากลับเป็นอัตโนมัติ) ปลาจึงไม่ซ้ำกัน
     *
     * @param index      ช่องที่ 0, 1 หรือ 2
     * @param fishName   ชื่อปลา
     * @param collection สมุดสะสมปลา (ใช้ตรวจว่าค้นพบแล้วหรือยัง)
     * @throws FishNotDiscoveredException ถ้ายังไม่เคยจับปลาชนิดนี้ได้ (ตู้จะไม่เปลี่ยน)
     */
    public void setSlot(int index, String fishName, FishCollection collection)
            throws FishNotDiscoveredException {

        if (!collection.hasDiscovered(fishName)) {
            throw new FishNotDiscoveredException(fishName);
        }

        // ถ้าอยู่ช่องอื่นอยู่แล้ว ให้ล้างช่องนั้นออกก่อน
        for (int i = 0; i < SLOT_COUNT; i++) {
            if (fishName.equals(slots[i])) {
                slots[i] = null;
            }
        }

        slots[index] = fishName;
    }

    /** ล้างช่องที่กำหนด ให้กลับเป็นอัตโนมัติ */
    public void clearSlot(int index) {
        slots[index] = null;
    }

    /** ปุ่ม Auto: ทุกช่องกลับเป็นอัตโนมัติ */
    public void resetAuto() {
        for (int i = 0; i < SLOT_COUNT; i++) {
            slots[i] = null;
        }
    }

    /** ชื่อปลาที่ผู้เล่นเลือกไว้ในช่องนั้น (null = อัตโนมัติ) */
    public String getSlot(int index) {
        return slots[index];
    }

    /** ช่องนี้เป็นแบบอัตโนมัติหรือไม่ */
    public boolean isAuto(int index) {
        return slots[index] == null;
    }

    // =================================
    // ปลาที่โชว์จริง
    // =================================

    /**
     * ปลาที่จะโชว์ในแต่ละช่อง (ยาว 3 ช่องเสมอ)
     * ช่องที่ไม่มีปลาให้โชว์ (ค้นพบไม่ถึง 3 ชนิด) จะเป็น null
     */
    public String[] getSlotFish(FishCollection collection) {
        String[] result = new String[SLOT_COUNT];

        // 1. ช่องที่ผู้เล่นเลือกเอง
        for (int i = 0; i < SLOT_COUNT; i++) {
            result[i] = slots[i];
        }

        // 2. ช่องว่าง: ไล่จากตัวหายากสุด (บอสก่อน แล้ว FishData จากท้าย)
        //    เอาตัวที่ค้นพบแล้วและยังไม่อยู่ในตู้
        ArrayList<String> autoOrder = getAutoOrder();
        int orderIndex = 0;

        for (int i = 0; i < SLOT_COUNT; i++) {
            if (result[i] != null) {
                continue;
            }

            while (orderIndex < autoOrder.size()) {
                String name = autoOrder.get(orderIndex);
                orderIndex++;

                if (collection.hasDiscovered(name) && !contains(result, name)) {
                    result[i] = name;
                    break;
                }
            }
        }

        return result;
    }

    /**
     * ลำดับที่โหมดอัตโนมัติเลือก: บอสทุกตัวก่อน (หายากที่สุด)
     * แล้วตามด้วยปลาปกติ ระดับสูงก่อน (Legendary → Common)
     * ในระดับเดียวกันเลือกตัวราคาแพงก่อน (รวมปลาแม่น้ำและปลาทะเล)
     */
    private ArrayList<String> getAutoOrder() {
        ArrayList<String> order = new ArrayList<>();

        for (BossFish boss : BossData.getAllBosses()) {
            order.add(boss.getName());
        }

        String[] rarities = {"Legendary", "Epic", "Rare", "Uncommon", "Common"};

        for (String rarity : rarities) {
            // ปลาทุกตัวในระดับนี้
            ArrayList<Fish> group = new ArrayList<>();
            for (Fish fish : FishData.getAllFish()) {
                if (fish.getRarity().equals(rarity)) {
                    group.add(fish);
                }
            }

            // หยิบตัวที่แพงที่สุดออกมาทีละตัว จนหมดกลุ่ม
            while (!group.isEmpty()) {
                int best = 0;
                for (int i = 1; i < group.size(); i++) {
                    if (group.get(i).getBasePrice() > group.get(best).getBasePrice()) {
                        best = i;
                    }
                }
                order.add(group.get(best).getName());
                group.remove(best);
            }
        }
        return order;
    }

    /**
     * รายชื่อปลาที่โชว์ (ไม่รวมช่องว่าง) ใช้ตอนวาดตู้ปลา
     */
    public ArrayList<String> getShownFish(FishCollection collection) {
        ArrayList<String> shown = new ArrayList<>();

        for (String name : getSlotFish(collection)) {
            if (name != null) {
                shown.add(name);
            }
        }
        return shown;
    }

    /** มีชื่อนี้อยู่ใน array แล้วหรือยัง */
    private boolean contains(String[] names, String name) {
        for (String existing : names) {
            if (name.equals(existing)) {
                return true;
            }
        }
        return false;
    }
}
