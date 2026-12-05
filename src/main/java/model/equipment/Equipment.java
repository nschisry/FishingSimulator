package model.equipment;

import interfaces.Upgradeable;
import system.ReelStats;

/**
 * คลาสแม่ของอุปกรณ์ตกปลาทุกชิ้น (คันเบ็ด รอก สายเบ็ด)
 *
 * ทุกชิ้นมีชื่อและเลเวล 1-5 และอัปเกรดด้วยกติกาเดียวกัน
 * แต่ละคลาสลูกจะปรับค่าคนละตัวใน applyTo()
 */
public abstract class Equipment implements Upgradeable {

    protected static final int MAX_LEVEL = 5;

    // ราคาอัปเกรดจากเลเวล i ไป i+1 (ช่อง 0 ไม่ใช้)
    // ปรับสมดุลเงิน: เดิม {0, 100, 250, 500, 1000} อัปเกรดครบได้ใน ~20-30 นาที
    // ตอนนี้รวมชิ้นละ 6,050 (3 ชิ้น = 18,150) ผู้เล่นทั่วไปใช้ราว 1 ชั่วโมง
    private static final int[] UPGRADE_COST = {0, 250, 700, 1600, 3500};

    // ต้องค้นพบปลากี่ชนิด จึงอัปเกรดจากเลเวล i ไป i+1 ได้
    private static final int[] REQUIRED_SPECIES = {0, 0, 0, 8, 14};

    private final String name;
    private int level;

    public Equipment(String name) {
        this.name = name;
        this.level = 1;
    }

    public String getName() {
        return name;
    }

    @Override
    public int getLevel() {
        return level;
    }

    @Override
    public int getMaxLevel() {
        return MAX_LEVEL;
    }

    @Override
    public int getUpgradeCost() {
        if (level >= MAX_LEVEL) {
            return -1;
        }
        return UPGRADE_COST[level];
    }

    @Override
    public int getRequiredSpecies() {
        if (level >= MAX_LEVEL) {
            return 0;
        }
        return REQUIRED_SPECIES[level];
    }

    @Override
    public boolean canUpgrade(int coins, int discoveredSpecies) {
        return level < MAX_LEVEL
                && coins >= getUpgradeCost()
                && discoveredSpecies >= getRequiredSpecies();
    }

    @Override
    public void upgrade() {
        if (level < MAX_LEVEL) {
            level++;
        }
    }

    /** ใช้ตอนโหลดเซฟ (บังคับให้อยู่ในช่วง 1-5) */
    public void setLevel(int level) {
        this.level = Math.max(1, Math.min(MAX_LEVEL, level));
    }

    /** ใช้หยิบค่าจากตารางตามเลเวลปัจจุบัน */
    protected double valueForLevel(double[] values) {
        return values[level - 1];
    }

    /** ปรับค่าสถานะการดึงปลาตามอุปกรณ์ชิ้นนี้ (แต่ละคลาสลูกทำต่างกัน) */
    public abstract void applyTo(ReelStats stats);

    /** ข้อความบอกผลของอุปกรณ์ เช่น "Reel Speed: 20" */
    public abstract String getEffectText();

    @Override
    public String toString() {
        return name + " Lv." + level;
    }
}
