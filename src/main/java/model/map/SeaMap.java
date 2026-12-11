package model.map;

import data.FishData;
import model.catchitem.Kraken;

/**
 * แผนที่ทะเล (ไปได้ด้วยเรือที่ปลายท่าเรือแม่น้ำ ครั้งแรกต้องซื้อตั๋ว)
 *
 *   y = 0      ┌────────────────────────────┐
 *              │  หญ้า + ต้นมะพร้าว          │
 *   y = 420    │ ~~~~~~~ หาดทรายกว้าง ~~~~~~~ │  ร้านค้า กองไฟ
 *   y = 760    │ ====== ผิวทะเล ==║สะพาน     │  น้ำริมฝั่ง
 *   y = 960    │ ...... น้ำลึก .....║        │
 *   y = 1180   │                  ปลายสะพาน   │
 *   y = 1500   └────────────────────────────┘
 *
 * หาดกว้างกว่าแม่น้ำ และสะพานยาวกว่า (420) จึงเหวี่ยงลงน้ำลึกได้ไกลขึ้น
 * ตอนนี้ทะเลยังไม่มีบอส (Kraken ทำภายหลัง)
 */
public class SeaMap extends GameMap {

    public static final String ID = "SEA";

    /** ราคาตั๋วเรือ (จ่ายครั้งเดียว หลังจากนั้นไปกลับฟรี) — ปรับสมดุลเงิน เดิม 3000 */
    public static final int TICKET_PRICE = 5000;

    /** ต้องค้นพบปลากี่ชนิดก่อนซื้อตั๋วได้ (บังคับให้เล่นแม่น้ำให้ทั่วก่อน — ตรงกับขั้นรางวัลสมุด 15 ชนิด) */
    public static final int REQUIRED_SPECIES = 15;

    public SeaMap() {
        // ผิวน้ำ 760, น้ำริมฝั่ง 200, สะพาน x 1160 กว้าง 64 ยาว 420
        super(760, 200, 1160, 64, 420);
    }

    @Override
    public String getId() {
        return ID;
    }

    @Override
    public String getDisplayName() {
        return "Sea";
    }

    @Override
    public boolean canCatch(String fishName) {
        return FishData.isSeaFish(fishName);
    }

    /** บอสทะเล: Kraken */
    @Override
    public String getBossName() {
        return Kraken.NAME;
    }

    /** ทะเลมีพายุ (Kraken โผล่ตอนกลางคืนที่มีพายุ) */
    @Override
    public boolean hasStorms() {
        return true;
    }
}
