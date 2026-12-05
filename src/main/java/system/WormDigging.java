package system;

import model.Bait;
import model.Player;

import java.util.Random;

/**
 * ระบบขุดไส้เดือนที่กองดิน
 *
 * ขุดแล้วได้ Basic Bait ฟรี 1-3 ชิ้น
 * จากนั้นต้องรอคูลดาวน์ก่อนจะขุดได้อีกครั้ง
 * (ไม่มีส่วนหน้าจอ จึงเขียน JUnit ทดสอบได้)
 */
public class WormDigging {

    /** เวลารอระหว่างการขุดแต่ละครั้ง (วินาที) */
    public static final double COOLDOWN = 60;

    private final Random random;
    private double cooldownLeft = 0;

    public WormDigging() {
        this(new Random());
    }

    /** ใช้ Random ที่กำหนดเอง (ใช้ตอนทดสอบ) */
    public WormDigging(Random random) {
        this.random = random;
    }

    /** นับเวลาคูลดาวน์ลดลงทุกเฟรม */
    public void update(double deltaTime) {
        if (cooldownLeft > 0) {
            cooldownLeft = Math.max(0, cooldownLeft - deltaTime);
        }
    }

    public boolean canDig() {
        return cooldownLeft <= 0;
    }

    public double getCooldownLeft() {
        return cooldownLeft;
    }

    /**
     * ขุดหาไส้เดือน
     *
     * @return จำนวนเหยื่อที่ได้ (0 ถ้ายังอยู่ในคูลดาวน์)
     */
    public int dig(Player player) {
        if (!canDig()) {
            return 0;
        }

        int amount = 1 + random.nextInt(3);   // 1 ถึง 3 ชิ้น

        Bait bait = player.findBait("Basic Bait");
        if (bait != null) {
            bait.addQuantity(amount);
        }

        cooldownLeft = COOLDOWN;
        return amount;
    }
}
