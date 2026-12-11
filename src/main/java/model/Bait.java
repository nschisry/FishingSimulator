
package model;

import exception.OutOfBaitException;

/**
 * เหยื่อตกปลา 1 ชนิด เก็บชื่อ ราคา ระดับคุณภาพ และจำนวนที่มี
 * ยิ่งคุณภาพสูง ยิ่งมีโอกาสได้ปลาหายาก (Bare Hook ใช้ได้ไม่จำกัด)
 */
public class Bait {

    private String name;
    private int price;
    private int quality;
    private int quantity;

    public Bait(String name, int price, int quality) {
        this.name = name;
        this.price = price;
        this.quality = quality;
        this.quantity = 0;
    }

    public String getName() {
        return name;
    }

    public int getPrice() {
        return price;
    }

    public int getQuality() {
        return quality;
    }

    public int getQuantity() {
        return quantity;
    }

    public void addQuantity(int amount) {
        quantity += amount;
    }

    /** ใช้ตอนโหลดเซฟ */
    public void setQuantity(int quantity) {
        this.quantity = Math.max(0, quantity);
    }

    /** Bare Hook ใช้ได้ไม่จำกัด */
    public boolean isUnlimited() {
        return name.equals("Bare Hook");
    }

    /**
     * ตรวจว่ายังมีเหยื่อเหลือไหม (ไม่ได้ใช้เหยื่อ แค่ตรวจ)
     *
     * @throws OutOfBaitException ถ้าเหยื่อหมด
     */
    public void checkAvailable() throws OutOfBaitException {
        if (!isUnlimited() && quantity <= 0) {
            throw new OutOfBaitException(name);
        }
    }

    /**
     * ใช้เหยื่อ 1 ชิ้น (Bare Hook ใช้ได้ไม่จำกัด ไม่ลดจำนวน)
     *
     * @throws OutOfBaitException ถ้าเหยื่อหมด
     */
    public void useBait() throws OutOfBaitException {
        checkAvailable();

        if (!isUnlimited()) {
            quantity--;
        }
    }
    @Override
    public String toString() {
        if (isUnlimited()) {
            return name + " (Unlimited)";
        }

        return name + " (" + quantity + ")";
    }
}
