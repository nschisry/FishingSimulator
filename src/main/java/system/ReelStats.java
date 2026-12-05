package system;

/**
 * ค่าสถานะที่ใช้ตอนดึงปลา
 * เริ่มจากค่าพื้นฐาน แล้วให้อุปกรณ์แต่ละชิ้นมาปรับค่า (ผ่าน applyTo)
 */
public class ReelStats {

    private double reelSpeed = 18;      // ดึงปลาเข้าเร็วแค่ไหน (% ต่อวินาที)
    private double recoveryRate = 20;   // ความตึงลดลงเร็วแค่ไหนตอนปล่อย (ต่อวินาที)
    private double maxTension = 100;    // ความตึงสูงสุดก่อนสายขาด
    private double castBonus = 0;       // ระยะเหวี่ยงเพิ่ม (พิกเซล)

    public double getReelSpeed() {
        return reelSpeed;
    }

    public void setReelSpeed(double reelSpeed) {
        this.reelSpeed = reelSpeed;
    }

    public double getRecoveryRate() {
        return recoveryRate;
    }

    public void setRecoveryRate(double recoveryRate) {
        this.recoveryRate = recoveryRate;
    }

    public double getMaxTension() {
        return maxTension;
    }

    public void setMaxTension(double maxTension) {
        this.maxTension = maxTension;
    }

    public double getCastBonus() {
        return castBonus;
    }

    public void setCastBonus(double castBonus) {
        this.castBonus = castBonus;
    }
}
