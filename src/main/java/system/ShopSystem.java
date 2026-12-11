package system;

import exception.NotEnoughCoinsException;
import exception.SeaLockedException;
import exception.UpgradeLockedException;
import interfaces.Upgradeable;
import model.Bait;
import model.catchitem.Fish;
import model.Player;
import model.Seasoning;
import model.map.SeaMap;

/**
 * กติกาการซื้อขายในร้านค้า (Java ล้วน ไม่มีโค้ดหน้าจอ จึงเขียน JUnit ทดสอบได้)
 */
public class ShopSystem {

    /** ขายปลา 1 ตัว คืนค่าเงินที่ได้ */
    public int sellFish(Player player, Fish fish) {
        int price = player.getInventory().sellFish(fish);
        player.addCoins(price);
        return price;
    }

    /** ขายปลาทั้งหมด ยกเว้นตัวเรืองแสง คืนค่าเงินรวมที่ได้ */
    public int sellAllFish(Player player) {
        int total = player.getInventory().sellAllFish();
        player.addCoins(total);
        return total;
    }

    /** ขายขยะทั้งหมด (รองเท้าบู๊ต กระป๋อง) ยกเว้นสาหร่าย คืนค่าเงินรวมที่ได้ */
    public int sellJunk(Player player) {
        int total = player.getInventory().sellJunk();
        player.addCoins(total);
        return total;
    }

    /**
     * ซื้อเหยื่อ
     *
     * @throws NotEnoughCoinsException  ถ้าเงินไม่พอ
     * @throws IllegalArgumentException ถ้าเป็นเหยื่อที่ซื้อไม่ได้ (Bare Hook) หรือจำนวนไม่ถูกต้อง
     */
    public void buyBait(Player player, Bait bait, int amount) throws NotEnoughCoinsException {
        if (bait.isUnlimited() || amount <= 0) {
            throw new IllegalArgumentException("Cannot buy " + amount + " " + bait.getName());
        }

        // ถ้าเงินไม่พอ spendCoins จะโยน exception ออกไป และบรรทัดล่างจะไม่ทำงาน
        player.spendCoins(bait.getPrice() * amount);
        bait.addQuantity(amount);
    }

    /**
     * ซื้อเครื่องปรุงสำหรับทำอาหาร (แบบเดียวกับซื้อเหยื่อ)
     *
     * @throws NotEnoughCoinsException  ถ้าเงินไม่พอ
     * @throws IllegalArgumentException ถ้าจำนวนไม่ถูกต้อง
     */
    public void buySeasoning(Player player, Seasoning seasoning, int amount) throws NotEnoughCoinsException {
        if (amount <= 0) {
            throw new IllegalArgumentException("Cannot buy " + amount + " " + seasoning.getName());
        }

        player.spendCoins(seasoning.getPrice() * amount);
        seasoning.addQuantity(amount);
    }

    /**
     * ซื้อตั๋วเรือไปทะเล (จ่ายครั้งเดียว ซื้อแล้วไปกลับได้ฟรีตลอด)
     *
     * @return true ถ้าเพิ่งซื้อ, false ถ้ามีตั๋วอยู่แล้ว (ไม่หักเงินซ้ำ)
     * @throws SeaLockedException      ถ้าค้นพบปลายังไม่ครบ SeaMap.REQUIRED_SPECIES ชนิด (เงินไม่ถูกหัก)
     * @throws NotEnoughCoinsException ถ้าเงินไม่พอ (เงินไม่ถูกหัก และยังไปทะเลไม่ได้)
     */
    public boolean buySeaTicket(Player player) throws SeaLockedException, NotEnoughCoinsException {
        if (player.isSeaUnlocked()) {
            return false;
        }

        // ตรวจจำนวนชนิดปลาก่อน (แบบเดียวกับล็อกอัปเกรด Lv4 / Lv5) ยังไม่ครบ = โยน exception ก่อนหักเงิน
        if (player.getDiscoveredCount() < SeaMap.REQUIRED_SPECIES) {
            throw new SeaLockedException(SeaMap.REQUIRED_SPECIES, player.getDiscoveredCount());
        }

        // เงินไม่พอ spendCoins จะโยน exception ออกไป บรรทัดล่างจึงไม่ทำงาน
        player.spendCoins(SeaMap.TICKET_PRICE);
        player.setSeaUnlocked(true);
        return true;
    }

    /**
     * อัปเกรดของที่อัปเกรดได้ (คันเบ็ด รอก สายเบ็ด หรือของอื่นที่ implement Upgradeable)
     * ร้านค้าไม่ต้องรู้ว่าเป็นของชนิดไหน ใช้ผ่าน interface ได้เลย
     */
    public void upgrade(Player player, Upgradeable item)
            throws NotEnoughCoinsException, UpgradeLockedException {

        if (item.getLevel() >= item.getMaxLevel()) {
            throw new UpgradeLockedException("Already at max level!");
        }

        if (player.getDiscoveredCount() < item.getRequiredSpecies()) {
            throw new UpgradeLockedException(
                    "Discover " + item.getRequiredSpecies() + " fish species to unlock this upgrade!");
        }

        player.spendCoins(item.getUpgradeCost());
        item.upgrade();
    }

    /** เหตุผลที่อัปเกรดไม่ได้ (ใช้แสดงบนปุ่ม) */
    public String getUpgradeBlockReason(Player player, Upgradeable item) {
        if (item.getLevel() >= item.getMaxLevel()) {
            return "MAX LEVEL";
        }
        if (player.getDiscoveredCount() < item.getRequiredSpecies()) {
            return "Need " + item.getRequiredSpecies() + " species";
        }
        if (player.getCoins() < item.getUpgradeCost()) {
            return "Not enough coins";
        }
        return "";
    }
}
