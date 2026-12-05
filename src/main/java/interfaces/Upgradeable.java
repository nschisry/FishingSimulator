package interfaces;

/**
 * สิ่งที่อัปเกรดได้ เช่น คันเบ็ด รอก สายเบ็ด
 *
 * ร้านค้าไม่ต้องรู้ว่าของชิ้นนั้นเป็นอะไร
 * ขอแค่ implement Upgradeable ก็เรียก upgrade() ได้เหมือนกันหมด
 */
public interface Upgradeable {

    int getLevel();

    int getMaxLevel();

    /** ราคาอัปเกรดไปเลเวลถัดไป (ถ้าเต็มแล้วคืนค่า -1) */
    int getUpgradeCost();

    /** ต้องค้นพบปลากี่ชนิด จึงอัปเกรดไปเลเวลถัดไปได้ */
    int getRequiredSpecies();

    /** มีเงินพอ ค้นพบปลาครบ และยังไม่เต็มเลเวล */
    boolean canUpgrade(int coins, int discoveredSpecies);

    void upgrade();
}
