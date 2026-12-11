package model;

import data.BossData;

import java.util.ArrayList;
import java.util.HashMap;
import model.catchitem.Fish;

/**
 * สมุดสะสมปลา
 * บันทึกว่าปลาแต่ละชนิดจับได้กี่ตัว และตัวที่หนักที่สุดหนักเท่าไร
 * และจดว่าชนิดไหนเคยได้ตัวเรืองแสง (Shiny) แล้ว
 * เมื่อค้นพบครบตามเป้า จะได้รางวัลเป็นเงิน
 *
 * ปลาบอสก็บันทึกในสมุดนี้ (ใช้ hasDiscovered กับตู้ปลา และเซฟได้เหมือนปลาปกติ)
 * แต่ไม่นับใน getDiscoveredCount → บอสไม่ทำให้ได้เงินรางวัลค้นพบ
 */
public class FishCollection {

    // ค้นพบครบกี่ชนิด -> ได้เงินเท่าไร
    // 4 ขั้นแรกเป็นปลาแม่น้ำ (เซฟเก่ารับไปแล้วก็ไม่ได้ซ้ำ) ขั้น 25 - 40 เพิ่มตอนมีปลาทะเล รวม 40 ชนิด
    // ปรับสมดุลเงิน: เดิมรวม 14,200 (200/500/1000/3000/1000/1500/2000/5000) ลดเหลือรวม 6,600
    private static final int[] MILESTONES = {5, 10, 15, 20, 25, 30, 35, 40};
    private static final int[] REWARDS = {100, 250, 500, 1000, 500, 750, 1000, 2500};

    private HashMap<String, Integer> caughtCount;
    private HashMap<String, Double> bestWeight;
    private int milestonesClaimed;

    // ชื่อปลาที่เคยได้ตัวเรืองแสง (ชนิดละครั้ง)
    private ArrayList<String> shinySpecies;

    public FishCollection() {
        caughtCount = new HashMap<>();
        bestWeight = new HashMap<>();
        milestonesClaimed = 0;
        shinySpecies = new ArrayList<>();
    }

    /**
     * บันทึกปลาที่จับได้
     *
     * @return true ถ้าเป็นปลาชนิดใหม่ที่ไม่เคยจับได้มาก่อน
     */
    public boolean record(Fish fish) {
        String name = fish.getName();
        boolean isNew = !caughtCount.containsKey(name);

        caughtCount.put(name, getCaughtCount(name) + 1);

        if (fish.getWeight() > getBestWeight(name)) {
            bestWeight.put(name, fish.getWeight());
        }

        // ได้ตัวเรืองแสง: จดชื่อชนิดไว้ในสมุด
        if (fish.isShiny()) {
            addShiny(name);
        }

        return isNew;
    }

    /** รับรางวัลที่ยังไม่ได้รับ คืนค่าเงินรวมที่ได้ */
    public int claimRewards() {
        int total = 0;

        while (milestonesClaimed < MILESTONES.length
                && getDiscoveredCount() >= MILESTONES[milestonesClaimed]) {

            total += REWARDS[milestonesClaimed];
            milestonesClaimed++;
        }

        return total;
    }

    public boolean hasDiscovered(String name) {
        return caughtCount.containsKey(name);
    }

    public int getCaughtCount(String name) {
        Integer count = caughtCount.get(name);
        return (count == null) ? 0 : count;
    }

    public double getBestWeight(String name) {
        Double weight = bestWeight.get(name);
        return (weight == null) ? 0.0 : weight;
    }

    /** เคยได้ตัวเรืองแสงของปลาชนิดนี้แล้วหรือยัง */
    public boolean hasShiny(String name) {
        return shinySpecies.contains(name);
    }

    /** จำนวนชนิดที่เคยได้ตัวเรืองแสง */
    public int getShinyCount() {
        return shinySpecies.size();
    }

    /** จำนวนชนิดปลาปกติที่ค้นพบแล้ว (ไม่นับบอส เพราะรางวัลค้นพบเป็นเงิน) */
    public int getDiscoveredCount() {
        int count = 0;

        for (String name : caughtCount.keySet()) {
            if (!BossData.isBoss(name)) {
                count++;
            }
        }
        return count;
    }

    /** จำนวนบอสที่เคยจับได้ */
    public int getBossCount() {
        int count = 0;

        for (String name : caughtCount.keySet()) {
            if (BossData.isBoss(name)) {
                count++;
            }
        }
        return count;
    }

    /** เป้าหมายถัดไป (จำนวนชนิด) คืนค่า -1 ถ้ารับครบแล้ว */
    public int getNextMilestone() {
        if (milestonesClaimed >= MILESTONES.length) {
            return -1;
        }
        return MILESTONES[milestonesClaimed];
    }

    public int getNextReward() {
        if (milestonesClaimed >= MILESTONES.length) {
            return 0;
        }
        return REWARDS[milestonesClaimed];
    }

    // --------------------------------
    // ใช้ตอนบันทึก / โหลดเกม
    // --------------------------------

    public HashMap<String, Integer> getAllCaughtCounts() {
        return caughtCount;
    }

    public int getMilestonesClaimed() {
        return milestonesClaimed;
    }

    public void setMilestonesClaimed(int milestonesClaimed) {
        this.milestonesClaimed = milestonesClaimed;
    }

    public void setRecord(String name, int count, double weight) {
        caughtCount.put(name, count);
        bestWeight.put(name, weight);
    }

    public ArrayList<String> getShinySpecies() {
        return shinySpecies;
    }

    /** จดว่าเคยได้ตัวเรืองแสงของชนิดนี้ (ไม่จดซ้ำ) */
    public void addShiny(String name) {
        if (!shinySpecies.contains(name)) {
            shinySpecies.add(name);
        }
    }
}
